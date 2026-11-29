package com.example.brillo;

import com.example.brillo.brioAPI.BrioAPI;
import com.example.brillo.brioAPI.EchelleCoteConverter;
import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.CreneauEtude;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PeriodeDisponibilite;
import com.example.brillo.domaine.Statistiques;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import com.example.brillo.algorithme.Planificateur;
import com.example.brillo.domaine.SeanceEtude;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;


import java.time.LocalDate;

import javafx.scene.control.ScrollPane;

import java.time.format.DateTimeFormatter;

import static java.time.LocalDateTime.now;

public class HelloController {

    private BrioAPI api;
    private static final String SESSION_COURANTE = "A26";
    private List<Cours> cours = new ArrayList<>();
    private WeeklyCalendarView calendrier;
    private final Planificateur planificateur = new Planificateur();
    private Map<CreneauEtude, List<SeanceEtude>> planningEtudeCourant = Map.of();

    @FXML
    private VBox assignmentsContainer;
    @FXML
    private Label assignmentCountLabel;
    @FXML
    private VBox updatesContainer;
    @FXML
    private Label updatesCountLabel;
    @FXML
    private VBox courseGoalsContainer;
    @FXML
    private VBox dashboardContent;
    @FXML
    private ScrollPane mainScrollPane;
    @FXML
    private Button statisticsButton;
    @FXML
    private Text greetingPrefix;
    @FXML
    private Text greetingName;

    private final List<AssignmentCard> assignmentCards = new ArrayList<>();

    public void init_controlleur() {
        List<String> calendarWarnings = new ArrayList<>();
        cours = api.getListeCours(SESSION_COURANTE, calendarWarnings::add);
        Map<String, ResultatsCours.Element> resultsByCourse = new HashMap<>();
        populateCourseGoals(resultsByCourse);
        populateNewSinceLastVisit(resultsByCourse);
        assignmentCards.clear();

        for (Cours matiere : cours) {
            for (Evaluation evaluation : matiere.getEvaluations()) {
                if (evaluation.estTerminee() || evaluation.estEnRetard()) {
                    continue;
                }
                assignmentCards.add(new AssignmentCard(evaluation, matiere.getNom()));
            }
        }

        assignmentCards.sort(Comparator.comparing(card -> card.info.getDateEvaluation()));
        assignmentsContainer.getChildren().setAll(
                assignmentCards.stream().map(card -> card.root).toList());
        installNavigationTabs(calendarWarnings);
    }

    private void installNavigationTabs(List<String> calendarWarnings) {
        Node greetingHeader = dashboardContent.getChildren().get(0);
        List<Node> dashboardSections = new ArrayList<>(
                dashboardContent.getChildren().subList(1, dashboardContent.getChildren().size()));
        dashboardContent.getChildren().clear();
        dashboardContent.setMinHeight(Region.USE_PREF_SIZE);
        mainScrollPane.setFitToHeight(false);
        mainScrollPane.setPannable(true);

        VBox dashboardTabContent = new VBox(24.0);
        dashboardTabContent.getChildren().setAll(dashboardSections);

        Tab dashboardTab = new Tab("Tableau de bord", dashboardTabContent);
        calendrier = new WeeklyCalendarView(cours, calendarWarnings, List.of(),
                this::actualiserPlanningCalendrier, this::onExportCalendar);
        Tab calendarTab = new Tab("Calendrier", calendrier);
        dashboardTab.setClosable(false);
        calendarTab.setClosable(false);

        TabPane tabs = new TabPane(dashboardTab, calendarTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStyleClass().add("dashboard-tabs");
        tabs.getStylesheets().add(HelloController.class.getResource("espace_etudiant.css").toExternalForm());
        dashboardContent.getChildren().setAll(greetingHeader, tabs);
    }

    private void populateCourseGoals(Map<String, ResultatsCours.Element> resultsByCourse) {
        courseGoalsContainer.getChildren().clear();
        for (Cours course : cours) {
            updateCurrentCourseGrade(course, resultsByCourse);
            EchelleCote echelle = null;
            if (course.getId() != null && !course.getId().isBlank()) {
                try {
                    echelle = api.getEchelleCote(course.getId());
                } catch (RuntimeException ignored) {
                    // Les objectifs en pourcentage restent utilisables si le barème est indisponible.
                }
            }
            courseGoalsContainer.getChildren().add(createCourseGoalRow(course, echelle));
        }

        if (cours.isEmpty()) {
            courseGoalsContainer.getChildren().add(new Label(
                    "Aucun cours trouvé pour la session " + SESSION_COURANTE + "."));
        }
        ajusterLargeurMinimale();
    }

    private void updateCurrentCourseGrade(Cours course, Map<String, ResultatsCours.Element> resultsByCourse) {
        try {
            ResultatsCours results = api.getResultatsCours(course.getId());
            if (results == null || results.element() == null) {
                course.setNoteActuelle(0);
                return;
            }
            resultsByCourse.put(course.getId(), results.element());
            course.setNoteActuelle(results.element().moyenneEnPourcentage());
        } catch (RuntimeException exception) {
            course.setNoteActuelle(0);
            System.err.println("Impossible de récupérer les résultats de " + course.getNom()
                    + " : " + exception.getMessage());
        }
    }

    private void populateNewSinceLastVisit(Map<String, ResultatsCours.Element> resultsByCourse) {
        updatesContainer.getChildren().clear();
        String accountId = null;
        if (api != null && api.getUserInfo() != null) {
            accountId = api.getUserInfo().sub();
            if ((accountId == null || accountId.isBlank()) && api.getUserInfo().identite() != null) {
                accountId = api.getUserInfo().identite().idUtilisateur();
            }
        }

        try {
            Path snapshotPath = NewSinceLastVisitTracker.defaultSnapshotPath(accountId, SESSION_COURANTE);
            NewSinceLastVisitTracker.TrackingResult result = new NewSinceLastVisitTracker(snapshotPath)
                    .update(accountId, SESSION_COURANTE, cours, resultsByCourse);
            List<NewSinceLastVisitTracker.Update> updates = result.updates();
            updatesCountLabel.setText(updates.size() + (updates.size() == 1 ? " nouveauté" : " nouveautés"));

            if (result.status() == NewSinceLastVisitTracker.Status.BASELINE_CREATED) {
                addUpdateMessage("Le suivi local commence. Les nouveautés apparaîtront à votre prochaine visite.");
                return;
            }
            if (result.status() == NewSinceLastVisitTracker.Status.NO_DATA) {
                addUpdateMessage("Les données de cours sont indisponibles. L’historique local a été conservé.");
                return;
            }
            if (updates.isEmpty()) {
                addUpdateMessage("Aucune nouveauté depuis votre dernière visite.");
                return;
            }

            int visibleUpdates = Math.min(updates.size(), 8);
            for (int index = 0; index < visibleUpdates; index++) {
                updatesContainer.getChildren().add(createUpdateCard(updates.get(index)));
            }
            if (updates.size() > visibleUpdates) {
                addUpdateMessage("Et " + (updates.size() - visibleUpdates) + " autre(s) changement(s).");
            }
        } catch (IOException | RuntimeException exception) {
            updatesCountLabel.setText("Indisponible");
            addUpdateMessage("Impossible de mettre à jour le suivi local.");
            System.err.println("Impossible de mettre à jour le suivi local : " + exception.getMessage());
        }
    }

    private VBox createUpdateCard(NewSinceLastVisitTracker.Update update) {
        VBox card = new VBox(4.0);
        card.setStyle("-fx-background-color: #f8f9fc; -fx-background-radius: 10px; -fx-padding: 12px;");
        Label title = new Label(update.title());
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #29364d;");
        Label course = new Label(update.courseName());
        course.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #5363d8;");
        Label details = new Label(update.details());
        details.setWrapText(true);
        details.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        card.getChildren().setAll(title, course, details);
        return card;
    }

    private void addUpdateMessage(String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");
        updatesContainer.getChildren().add(label);
    }

    private HBox createCourseGoalRow(Cours course, EchelleCote echelle) {
        String nomCours = course.getNom();
        if (nomCours == null || nomCours.isBlank()) {
            nomCours = course.getCodeCours();
        }
        Label courseLabel = new Label(nomCours == null || nomCours.isBlank() ? "Cours sans nom" : nomCours.trim());
        courseLabel.setMinWidth(Region.USE_PREF_SIZE);
        courseLabel.setMaxWidth(Double.MAX_VALUE);
        courseLabel.setAlignment(Pos.CENTER_LEFT);
        if (course.getNom() != null && !course.getNom().isBlank()) {
            courseLabel.setTooltip(new Tooltip(course.getNom()));
        }
        courseLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #29364d;");

        int objectifInitial = 85;
        course.setNoteEsperee(objectifInitial);
        TextField percentageGoal = new TextField(Integer.toString(objectifInitial));
        percentageGoal.setPrefWidth(70.0);
        percentageGoal.setAlignment(Pos.CENTER);
        TextField letterGoal = new TextField();
        letterGoal.setPrefWidth(58.0);
        letterGoal.setAlignment(Pos.CENTER);
        String initialCote = EchelleCoteConverter.cotePourcentage(echelle, course.getCodeCours(), objectifInitial);
        if (initialCote != null) {
            letterGoal.setText(initialCote);
        }
        String coteActuelle = EchelleCoteConverter.cotePourcentage(
                echelle, course.getCodeCours(), course.getNoteActuelle());
        Label currentPercentage = new Label(formatNumber(course.getNoteActuelle()) + " %");
        currentPercentage.setPrefWidth(70.0);
        currentPercentage.setAlignment(Pos.CENTER);
        Label currentLetter = new Label(coteActuelle == null ? "—" : coteActuelle);
        currentLetter.setPrefWidth(58.0);
        currentLetter.setAlignment(Pos.CENTER);
        String currentGradeStyle = "-fx-background-color: #f1edf7; -fx-background-radius: 8px; "
                + "-fx-text-fill: #655078; -fx-font-weight: bold;";
        currentPercentage.setStyle(currentGradeStyle);
        currentLetter.setStyle(currentGradeStyle);
        String champStyle = "-fx-background-radius: 8px; -fx-border-radius: 8px; "
                + "-fx-border-color: #e5e9f1; -fx-background-color: white;";
        percentageGoal.setStyle(champStyle);
        letterGoal.setStyle(champStyle);
        linkGradeInputs(percentageGoal, letterGoal, echelle, course);

        HBox currentGrade = new HBox(8.0, currentPercentage, currentLetter);
        currentGrade.setAlignment(Pos.CENTER);
        HBox gradeInputs = new HBox(8.0, percentageGoal, letterGoal);
        gradeInputs.setAlignment(Pos.CENTER);
        currentGrade.setMinWidth(154.0);
        currentGrade.setPrefWidth(154.0);
        currentGrade.setMaxWidth(Region.USE_PREF_SIZE);
        gradeInputs.setMinWidth(154.0);
        gradeInputs.setPrefWidth(154.0);
        gradeInputs.setMaxWidth(Region.USE_PREF_SIZE);
        HBox row = new HBox(10.0, courseLabel, currentGrade, gradeInputs);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #f8f9fc; -fx-background-radius: 10px; -fx-padding: 11px;");
        HBox.setHgrow(courseLabel, Priority.ALWAYS);
        return row;
    }

    public void ajusterLargeurMinimale() {
        if (dashboardContent.getScene() != null) {
            Stage stage = (Stage) dashboardContent.getScene().getWindow();
            WindowSizing.ajusterLargeurMinimale(stage, dashboardContent);
        }
    }


    @FXML
    private void onOpenStatistics() throws IOException {
        Map<String, ResultatsCours.Element> resultatsCours = new HashMap<>();
        for (Cours c : cours) {
            try {
                ResultatsCours results = api.getResultatsCours(c.getId());
                if (results != null && results.element() != null) {
                    resultatsCours.put(c.getId(), results.element());
                }
            } catch (RuntimeException exception) {
                System.err.println("Impossible de récupérer les résultats de " + c.getNom() + " : " + exception.getMessage());
            }
        }
        FXMLLoader loader = new FXMLLoader(HelloController.class.getResource("statistiques.fxml"));
        Parent root = loader.load();
        StatisticsController controller = loader.getController();
        Statistiques statistiques = new Statistiques(cours, LocalDate.of(2026, 12, 13), resultatsCours);
        controller.setStatistiques(statistiques);
        Stage statisticsStage = new Stage();
        statisticsStage.initOwner((Stage) statisticsButton.getScene().getWindow());
        statisticsStage.setTitle("Study Flow · Mes statistiques");
        statisticsStage.setMinWidth(1240);
        Scene scene = new Scene(root, 1240, 900);
        statisticsStage.setScene(scene);
        statisticsStage.setMinHeight(820);
        statisticsStage.show();
        WindowSizing.ajusterLargeurMinimale(statisticsStage, (Region) scene.getRoot());
    }


    private void onExportCalendar() {
        if (api == null) {
            showExportError("La connexion à Brio n'est pas disponible.");
            return;
        }

        try {
            ListeSession sessionsResponse = api.getSessions();
            List<ListeSession.Element> sessions = sessionsResponse == null || sessionsResponse.elements() == null
                    ? List.of()
                    : sessionsResponse.elements().stream()
                            .filter(session -> session != null
                                    && session.nomSession() != null && !session.nomSession().isBlank()
                                    && session.codeSession() != null && !session.codeSession().isBlank())
                            .toList();
            if (sessions.isEmpty()) {
                showExportError("Aucune session Brio n'est disponible pour l'exportation.");
                return;
            }

            Optional<ListeSession.Element> selectedSession = promptForSession(sessions);
            if (selectedSession.isEmpty()) {
                return;
            }

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Enregistrer le calendrier");
            fileChooser.setInitialFileName("cours-et-evaluations.ics");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Fichier calendrier iCalendar (*.ics)", "*.ics"));
            File file = fileChooser.showSaveDialog(calendrier.getScene().getWindow());
            if (file == null) {
                return;
            }

            List<String> warnings = new ArrayList<>();
            List<Cours> cours = api.getListeCours(selectedSession.get().codeSession(), warnings::add);
            Map<CreneauEtude, List<SeanceEtude>> planningEtude;
            if (SESSION_COURANTE.equals(selectedSession.get().codeSession())) {
                planningEtude = planningEtudeCourant;
            } else {
                List<CreneauEtude> creneauxEtude = calendrier.getDisponibilites().stream()
                        .map(periode -> new CreneauEtude(periode.debut(), periode.fin()))
                        .toList();
                planningEtude = planificateur.genererPlanningParCreneaux(cours, creneauxEtude);
            }
            List<Evaluation> evaluations = cours.stream()
                    .flatMap(cour -> cour.getEvaluations().stream())
                    .toList();
            long seancesCours = cours.stream()
                    .flatMap(cour -> cour.getPlagesHoraires().stream())
                    .mapToLong(plage -> plage.occurrences().size())
                    .sum();
            long seancesEtude = planningEtude.values().stream().mapToLong(List::size).sum();
            Files.writeString(file.toPath(), IcsCalendarExporter.generate(cours, planningEtude),
                    StandardCharsets.UTF_8);
            Alert confirmation = new Alert(warnings.isEmpty() ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
            confirmation.setTitle("Export terminé");
            confirmation.setHeaderText(warnings.isEmpty()
                    ? "Calendrier enregistré"
                    : "Calendrier enregistré avec des avertissements");
            String content = seancesCours + " séance(s) de cours, " + evaluations.size()
                    + " évaluation(s) et " + seancesEtude + " séance(s) d’étude suggérée(s) exportée(s).";
            if (!warnings.isEmpty()) {
                content += "\n\nAvertissements :\n- " + String.join("\n- ", warnings);
            }
            confirmation.setContentText(content);
            confirmation.showAndWait();
        } catch (IOException | RuntimeException exception) {
            showExportError("Impossible de récupérer les données ou d'enregistrer le calendrier : "
                    + exception.getMessage());
        }
    }

    private Optional<ListeSession.Element> promptForSession(List<ListeSession.Element> sessions) {
        ComboBox<ListeSession.Element> sessionSelector = new ComboBox<>();
        sessionSelector.getItems().setAll(sessions);
        sessionSelector.setPrefWidth(320);
        sessionSelector.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ListeSession.Element session, boolean empty) {
                super.updateItem(session, empty);
                setText(empty || session == null ? null : session.nomSession());
            }
        });
        sessionSelector.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ListeSession.Element session, boolean empty) {
                super.updateItem(session, empty);
                setText(empty || session == null ? null : session.nomSession());
            }
        });
        sessionSelector.getSelectionModel().selectFirst();

        Dialog<ListeSession.Element> dialog = new Dialog<>();
        dialog.setTitle("Exporter le calendrier");
        dialog.setHeaderText("Choisissez la session Brio à exporter");
        dialog.getDialogPane().setContent(sessionSelector);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == ButtonType.OK ? sessionSelector.getValue() : null);
        return dialog.showAndWait();
    }

    private void showExportError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur d'export");
        alert.setHeaderText("Le calendrier n'a pas pu être exporté");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void linkGradeInputs(TextField percentageField, TextField letterField, EchelleCote echelle,
                                 Cours course) {
        String codeCours = course.getCodeCours();
        boolean[] syncing = {false};
        percentageField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (syncing[0]) {
                return;
            }
            Double percentage = parsePercentage(newValue);
            String cote = percentage == null ? null
                    : EchelleCoteConverter.cotePourcentage(echelle, codeCours, percentage);
            syncing[0] = true;
            letterField.setText(cote == null ? "" : cote);
            syncing[0] = false;
            if (percentage != null) {
                course.setNoteEsperee(percentage);
                actualiserPlanningCalendrier();
            }
        });
        letterField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (syncing[0]) {
                return;
            }
            Double percentage = EchelleCoteConverter.pourcentageMinimalPourCote(echelle, codeCours, newValue);
            if (percentage != null) {
                syncing[0] = true;
                percentageField.setText(formatNumber(percentage));
                String cote = EchelleCoteConverter.cotePourcentage(echelle, codeCours, percentage);
                letterField.setText(cote == null ? "" : cote);
                syncing[0] = false;
                course.setNoteEsperee(percentage);
                actualiserPlanningCalendrier();
            }
        });
    }

    private void actualiserPlanningCalendrier() {
        if (calendrier == null) {
            return;
        }
        List<PeriodeDisponibilite> disponibilites = calendrier.getDisponibilites();
        if (!disponibilites.isEmpty()) {
            actualiserPlanningCalendrier(disponibilites);
        }
    }

    private void actualiserPlanningCalendrier(List<PeriodeDisponibilite> disponibilites) {
        List<CreneauEtude> creneaux = disponibilites.stream()
                .map(periode -> new CreneauEtude(periode.debut(), periode.fin()))
                .toList();
        var planningParCreneau = planificateur.genererPlanningParCreneaux(cours, creneaux);
        planningEtudeCourant = planningParCreneau;
        calendrier.afficherLibellesPlanning(creerLibellesPlanning(planningParCreneau));
    }

    static Map<PeriodeDisponibilite, WeeklyCalendarView.LibellePlanning> creerLibellesPlanning(
            Map<CreneauEtude, List<SeanceEtude>> planningParCreneau) {
        Map<PeriodeDisponibilite, WeeklyCalendarView.LibellePlanning> libelles = new HashMap<>();
        planningParCreneau.forEach((creneau, seances) -> {
            PeriodeDisponibilite periode = new PeriodeDisponibilite(creneau.debut(), creneau.fin());
            if (seances.isEmpty()) {
                String message = "Aucune évaluation configurée";
                int minutesDisponibles = Math.toIntExact(java.time.Duration
                        .between(creneau.debut(), creneau.fin()).toMinutes());
                libelles.put(periode, new WeeklyCalendarView.LibellePlanning(
                        List.of(), message, 0, minutesDisponibles));
                return;
            }

            int minutesPlanifiees = seances.stream().mapToInt(SeanceEtude::getDuree).sum();
            int minutesDisponibles = Math.toIntExact(java.time.Duration
                    .between(creneau.debut(), creneau.fin()).toMinutes());
            String duree = formatDuration(minutesPlanifiees);
            record TravailPlanifie(Cours cours, Evaluation evaluation) {}
            Map<TravailPlanifie, Integer> minutesParTravail = new LinkedHashMap<>();
            for (SeanceEtude seance : seances) {
                TravailPlanifie travail = new TravailPlanifie(seance.getCours(), seance.getRemise());
                minutesParTravail.merge(travail, seance.getDuree(), Integer::sum);
            }
            Map<String, String> nomsCours = new LinkedHashMap<>();
            Map<String, List<WeeklyCalendarView.LibelleRemise>> remisesParCours = new LinkedHashMap<>();
            StringJoiner lignes = new StringJoiner("\n");
            minutesParTravail.forEach((travail, minutes) -> {
                String cleCours = WeeklyCalendarView.cleCours(travail.cours());
                String nomCours = WeeklyCalendarView.nomCours(travail.cours());
                String nomRemise = travail.evaluation().getNom();
                nomRemise = nomRemise == null || nomRemise.isBlank() ? "Remise sans nom" : nomRemise;
                nomsCours.putIfAbsent(cleCours, nomCours);
                remisesParCours.computeIfAbsent(cleCours, ignored -> new ArrayList<>())
                        .add(new WeeklyCalendarView.LibelleRemise(nomRemise, formatDuration(minutes)));
                lignes.add(nomRemise + " · " + nomCours + " · " + formatDuration(minutes));
            });
            List<WeeklyCalendarView.LibelleCours> coursPlanifies = remisesParCours.entrySet().stream()
                    .map(entry -> new WeeklyCalendarView.LibelleCours(
                            entry.getKey(), nomsCours.get(entry.getKey()), entry.getValue()))
                    .toList();
            libelles.put(periode, new WeeklyCalendarView.LibellePlanning(
                    coursPlanifies, duree + " à étudier\n" + lignes,
                    minutesPlanifiees, minutesDisponibles));
        });
        return libelles;
    }

    private static String formatDuration(int minutes) {

        int heures = minutes / 60;
        int reste = minutes % 60;

        if (heures == 0) {
            return reste + " min";
        }

        if (reste == 0) {
            return heures + " h";
        }

        return heures + " h " + reste + " min";
    }

    private static Double parsePercentage(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.trim().replace("%", "").replace(',', '.');
        try {
            double value = Double.parseDouble(normalized);
            return Double.isFinite(value) && value >= 0 && value <= 100 ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String formatNumber(double value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.FRENCH)).format(value);
    }

    private final class AssignmentCard {
        private final Evaluation info;
        private final VBox root = new VBox(9);
        private final VBox editor = new VBox(10);
        private final Text titleLabel;
        private final TextField estimatedTimeField = new TextField();
        private final TextField progressPercentField = new TextField("0");
        private final Label validationMessage = new Label();

        private AssignmentCard(Evaluation info, String nomCourse) {
            this.info = info;
            estimatedTimeField.setText(info.estConfiguree()
                    ? formatNumber(info.getTempsPrevu() / 60.0) : "1");
            root.setStyle("-fx-background-color: #f8f9fc; -fx-background-radius: 10px; -fx-padding: 10px;");

            titleLabel = new Text(info.getNom());
            titleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
            updateTitleStyle();
            Label courseLabel = new Label(nomCourse + "  ·  " + info.calculerJoursRestantsFormatee(now()));
            courseLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #8994a8;");
            VBox titleBox = new VBox(4, titleLabel, courseLabel);
            HBox.setHgrow(titleBox, Priority.ALWAYS);
            Label weightLabel = new Label(info.getPonderation() + " % de la note");
            weightLabel.setStyle("-fx-background-color: #eef0ff; -fx-background-radius: 10px; -fx-padding: 6px 9px; -fx-text-fill: #5363d8; -fx-font-size: 11px; -fx-font-weight: bold;");
            Button toggleButton = new Button();
            toggleButton.setGraphic(new HBox(12, titleBox, weightLabel));
            toggleButton.setAlignment(Pos.CENTER_LEFT);
            toggleButton.setMaxWidth(Double.MAX_VALUE);
            toggleButton.setStyle("-fx-background-color: transparent; -fx-padding: 3px; -fx-cursor: hand;");
            toggleButton.setOnAction(event -> setEditorVisible(!editor.isVisible()));

            String inputStyle = "-fx-background-radius: 8px; -fx-border-radius: 8px; "
                    + "-fx-border-color: #e5e9f1; -fx-background-color: white;";
            estimatedTimeField.setPromptText("ex. 10");
            estimatedTimeField.setPrefWidth(100.0);
            estimatedTimeField.setStyle(inputStyle);
            estimatedTimeField.setTextFormatter(new TextFormatter<>(change ->
                    change.getControlNewText().matches("\\d*([.,]\\d{0,2})?") ? change : null));
            progressPercentField.setPromptText("0 à 100");
            progressPercentField.setPrefWidth(100.0);
            progressPercentField.setStyle(inputStyle);
            progressPercentField.setTextFormatter(new TextFormatter<>(change ->
                    change.getControlNewText().matches("\\d{0,3}") ? change : null));

            VBox estimateInput = new VBox(6, new Label("Temps estimé (heures)"), estimatedTimeField);
            VBox progressInput = new VBox(6, new Label("Avancement (%)"), progressPercentField);
            HBox configurationInputs = new HBox(12, estimateInput, progressInput);
            configurationInputs.setAlignment(Pos.CENTER_LEFT);
            validationMessage.setStyle("-fx-text-fill: #c0395a; -fx-font-size: 12px;");
            validationMessage.setVisible(false);
            validationMessage.setManaged(false);

            editor.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-padding: 12px;");
            editor.getChildren().addAll(configurationInputs, validationMessage);
            Button saveButton = new Button("Enregistrer la remise");
            saveButton.setStyle("-fx-background-color: #5363d8; -fx-background-radius: 7px; -fx-padding: 8px 12px; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
            saveButton.setOnAction(event -> saveConfiguration());
            editor.getChildren().add(saveButton);
            setEditorVisible(false);
            root.getChildren().addAll(toggleButton, editor);
        }

        private void saveConfiguration() {
            int minutes;
            try {
                minutes = parseEstimatedMinutes(estimatedTimeField.getText());
            } catch (IllegalArgumentException exception) {
                showValidationMessage(exception.getMessage());
                return;
            }

            String progressText = progressPercentField.getText().strip();
            if (progressText.isEmpty()) {
                showValidationMessage("Saisissez un avancement entre 0 et 100 %.");
                return;
            }
            int progressPercent = Integer.parseInt(progressText);
            if (progressPercent > 100) {
                showValidationMessage("L'avancement doit être compris entre 0 et 100 %.");
                return;
            }

            // Configuration dans le domaine
            info.configurer(minutes, progressPercent);

            showValidationMessage(null);
            updateTitleStyle();
            setEditorVisible(false);
            actualiserPlanningCalendrier();
        }

        private void showValidationMessage(String message) {
            validationMessage.setText(message == null ? "" : message);
            validationMessage.setVisible(message != null);
            validationMessage.setManaged(message != null);
        }

        private void updateTitleStyle() {
            boolean terminee = info.estTerminee();
            titleLabel.setStrikethrough(terminee);
            if (info.estConfiguree() && !terminee) {
                titleLabel.setStyle("-fx-fill: #5363d8;");
            } else {
                titleLabel.setStyle("-fx-fill: #8994a8;");
            }
        }

        private void setEditorVisible(boolean visible) {
            editor.setVisible(visible);
            editor.setManaged(visible);
        }

    }

    static int parseEstimatedMinutes(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Saisissez le temps estimé en heures.");
        }

        double hours;
        try {
            hours = Double.parseDouble(text.strip().replace(',', '.'));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Saisissez un temps estimé valide en heures.", exception);
        }

        if (!Double.isFinite(hours) || hours < 0.25) {
            throw new IllegalArgumentException("Le temps estimé doit être d'au moins 15 minutes.");
        }
        long minutes = Math.round(hours * 60);
        if (minutes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Le temps estimé dépasse la capacité de stockage.");
        }
        return (int) minutes;
    }

    public BrioAPI getApi() {
        return api;
    }

    public void setApi(BrioAPI api) {
        this.api = api;
        String userName = api == null || api.getUserInfo() == null ? null : api.getUserInfo().name();
        boolean hasName = userName != null && !userName.isBlank();
        greetingPrefix.setText(hasName ? "Salut, " : "Salut");
        greetingName.setText(hasName ? userName.trim() : "");
    }
}
