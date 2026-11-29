package com.example.brillo;

import com.example.brillo.brioAPI.API;
import com.example.brillo.brioAPI.EchelleCoteConverter;
import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.CreneauEtude;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PeriodeDisponibilite;
import javafx.animation.AnimationTimer;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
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
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import com.example.brillo.algorithme.Planificateur;
import com.example.brillo.domaine.Planning;
import com.example.brillo.domaine.SeanceEtude;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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

import com.example.brillo.domaine.PreferencesUtilisateur;

import java.time.LocalDate;

import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;

import java.time.format.DateTimeFormatter;

import static java.time.LocalDateTime.now;
import javafx.scene.Parent;
import com.example.brillo.domaine.Statistiques;
import com.example.brillo.brioAPI.dto.EvaluationsDetails;
import java.util.HashMap;
import java.util.Map;

public class HelloController {

    private API api;
    private static final String SESSION_COURANTE = "A26";
    private static final List<AssignmentInfo> SAMPLE_ASSIGNMENTS = List.of(
            new AssignmentInfo("Révision du chapitre 6", "Mathématiques", "Aujourd'hui", 20),
            new AssignmentInfo("Compte rendu de laboratoire", "Biologie", "Demain", 25),
            new AssignmentInfo("Lecture : pages 42–68", "Histoire", "Dans 2 jours", 15),
            new AssignmentInfo("Exercices de grammaire", "Français", "Dans 3 jours", 10),
            new AssignmentInfo("Préparer la présentation", "Anglais", "Dans 5 jours", 30)
    );
    private List<Cours> cours;
    private PreferencesUtilisateur preferences;
    */
    private List<Cours> cours = new ArrayList<>();
    private WeeklyCalendarView calendrier;

    /* Code de planification quotidienne conservé en commentaire.
    private final Planificateur planificateur =
            new Planificateur();

    private Planning planning;
    */
    @FXML
    private VBox assignmentsContainer;
    @FXML
    private Label assignmentCountLabel;
    @FXML
    private VBox courseGoalsContainer;
    @FXML
    private VBox dashboardContent;
    @FXML
    private ScrollPane mainScrollPane;
    /*
    @FXML
    private TextArea plannerResultArea;
    */
    @FXML
    private Button statisticsButton;
    /*
    @FXML
    private Button configureDayButton;
    @FXML
    private VBox dayConfigurationSection;
    @FXML
    private VBox dayConfigurationContainer;
    @FXML
    private TextField availableTimeField;
    @FXML
    private VBox plannerResultContainer;
    @FXML
    private VBox dayPlannerContainer;
    @FXML
    private VBox studySessionsContainer;
    @FXML
    private Label plannerDateLabel;
    @FXML
    private Label availableTimeLabel;
    @FXML
    private Label plannedCoursesLabel;
    */
    @FXML
    private Label greetingLabel;

    private final List<AssignmentCard> assignmentCards = new ArrayList<>();

    public void init_controlleur() {

        cours = api.getListeCours(SESSION_COURANTE, s -> {});
        populateCourseGoals();

        assignmentCards.clear();

        for (Cours matiere : cours) {

            for (Evaluation evaluation : matiere.getEvaluations()) {
                if (evaluation.estTerminee() || evaluation.estEnRetard()) {
                    continue;
                }

                AssignmentCard card = new AssignmentCard(
                        evaluation,
                        matiere.getNom());

    public void init_controlleur() {
        //todo ne pas mettre les remises deja passee
        cours = api.getListeCours("A26", s -> {});
        for (Cours c : cours) {
            List<Evaluation> evaluations = c.getEvaluations();
            c.ajouterRemises(evaluations);
            for (Evaluation info : evaluations) {
                AssignmentCard card = new AssignmentCard(info, c.getNom());
                assignmentCards.add(card);
            }
        }

        assignmentCards.sort(Comparator.comparing(card -> card.info.getDateEvaluation()));
        assignmentsContainer.getChildren().setAll(
                assignmentCards.stream().map(card -> card.root).toList());
        updateAssignmentCount();
        installNavigationTabs();
    }

    private void installNavigationTabs() {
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
        calendrier = new WeeklyCalendarView(cours, this::actualiserPlanningCalendrier);
        Tab calendarTab = new Tab("Calendrier", calendrier);
        dashboardTab.setClosable(false);
        calendarTab.setClosable(false);

        TabPane tabs = new TabPane(dashboardTab, calendarTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStyleClass().add("dashboard-tabs");
        tabs.getStylesheets().add(HelloController.class.getResource("espace_etudiant.css").toExternalForm());
        dashboardContent.getChildren().setAll(greetingHeader, tabs);
    }

    private void populateCourseGoals() {
        courseGoalsContainer.getChildren().clear();
        for (Cours course : cours) {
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

    private HBox createCourseGoalRow(Cours course, EchelleCote echelle) {
        String nomCours = course.getNom();
        if (nomCours == null || nomCours.isBlank()) {
            nomCours = course.getCodeCours();
        }
        Label courseLabel = new Label(nomCours == null || nomCours.isBlank() ? "Cours sans nom" : nomCours.trim());
        courseLabel.setMinWidth(Region.USE_PREF_SIZE);
        courseLabel.setAlignment(Pos.CENTER);
        if (course.getNom() != null && !course.getNom().isBlank()) {
            courseLabel.setTooltip(new Tooltip(course.getNom()));
        }
        courseLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #29364d;");

        TextField percentageGoal = new TextField("85");
        percentageGoal.setPrefWidth(70.0);
        percentageGoal.setAlignment(Pos.CENTER);
        TextField letterGoal = new TextField();
        letterGoal.setPrefWidth(58.0);
        letterGoal.setAlignment(Pos.CENTER);
        String initialCote = EchelleCoteConverter.cotePourcentage(echelle, course.getCodeCours(), 85);
        if (initialCote != null) {
            letterGoal.setText(initialCote);
        }
        String champStyle = "-fx-background-radius: 8px; -fx-border-radius: 8px; "
                + "-fx-border-color: #e5e9f1; -fx-background-color: white;";
        percentageGoal.setStyle(champStyle);
        letterGoal.setStyle(champStyle);
        linkGradeInputs(percentageGoal, letterGoal, echelle, course.getCodeCours());

        HBox gradeInputs = new HBox(8.0, percentageGoal, letterGoal);
        HBox row = new HBox(10.0, courseLabel, gradeInputs);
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
        Map<String, EvaluationsDetails> detailsEvaluations = new HashMap<>();
        for (Cours c : cours) {
            for (Evaluation evaluation : c.getEvaluations()) {
                try {
                    EvaluationsDetails details = api.getEvaluationDetails(evaluation.getId());
                    if (details != null) {
                        detailsEvaluations.put(evaluation.getId(), details);
                    }
                } catch (RuntimeException exception) {
                    System.err.println("Impossible de récupérer la note de " + evaluation.getNom() + " : " + exception.getMessage());
                }
            }
        }
        FXMLLoader loader = new FXMLLoader(HelloController.class.getResource("statistiques.fxml"));
        Parent root = loader.load();
        StatisticsController controller = loader.getController();
        Statistiques statistiques = new Statistiques(cours, LocalDate.of(2026, 12, 13), detailsEvaluations);
        controller.setStatistiques(statistiques);
        Stage statisticsStage = new Stage();
        statisticsStage.initOwner((Stage) statisticsButton.getScene().getWindow());
        statisticsStage.setTitle("Study Flow · Mes statistiques");
        statisticsStage.setScene(new Scene(root, 1240, 900));
        statisticsStage.setMinWidth(1240);
        Scene scene = new Scene(loader.load(), 1240, 900);
        statisticsStage.setScene(scene);
        statisticsStage.setMinHeight(820);
        statisticsStage.show();
        WindowSizing.ajusterLargeurMinimale(statisticsStage, (Region) scene.getRoot());
    }

    /*
    @FXML
    private void onConfigureDay() {
        configureDayButton.setVisible(false);
        configureDayButton.setManaged(false);

        dayPlannerContainer.setVisible(false);
        dayPlannerContainer.setManaged(false);

        dayConfigurationSection.setVisible(true);
        dayConfigurationSection.setManaged(true);
        dayConfigurationContainer.setVisible(true);
        dayConfigurationContainer.setManaged(true);
        scrollToBottomAfterLayout(availableTimeField);
    }

    @FXML
    private void onCreatePlan() {
        Node scrollTarget = plannerResultContainer;
        try {
            int minutes = parseAvailableMinutes(availableTimeField.getText());

            LocalDate aujourdHui = LocalDate.now();

            preferences = new PreferencesUtilisateur();

            preferences.setTempsDisponible(
                    aujourdHui.getDayOfWeek(),
                    minutes);

            // Appel de notre algorithme
            planning = planificateur.genererPlanning(
                    cours,
                    preferences,
                    aujourdHui,
                    aujourdHui);

            plannerResultContainer.setVisible(false);
            plannerResultContainer.setManaged(false);

            displayDayPlanner();
            scrollTarget = dayPlannerContainer;

        } catch (IllegalArgumentException e) {

            plannerResultArea.setText(
                    "Configuration invalide : " + e.getMessage());

            plannerResultContainer.setVisible(true);
            plannerResultContainer.setManaged(true);
        }
        scrollToNodeAfterLayout(scrollTarget, null);
    }

    private void scrollToBottomAfterLayout(Node focusTarget) {
        scrollToNodeAfterLayout(mainScrollPane.getContent(), focusTarget);
    }

    private void scrollToNodeAfterLayout(Node scrollTarget, Node focusTarget) {
        if (focusTarget != null) {
            focusTarget.requestFocus();
        }

        AnimationTimer scrollTimer = new AnimationTimer() {
            private double previousContentHeight = -1;
            private double previousViewportHeight = -1;
            private int stableFrames;
            private int elapsedFrames;

            @Override
            public void handle(long now) {
                if (mainScrollPane.getScene() == null || mainScrollPane.getContent() == null) {
                    stop();
                    return;
                }

                Parent sceneRoot = mainScrollPane.getScene().getRoot();
                Node content = mainScrollPane.getContent();
                sceneRoot.applyCss();
                sceneRoot.layout();
                content.applyCss();
                if (content instanceof Parent contentParent) {
                    contentParent.layout();
                }
                mainScrollPane.layout();

                double contentHeight = content.getLayoutBounds().getHeight();
                double viewportHeight = mainScrollPane.getViewportBounds().getHeight();
                Bounds targetBounds = content.sceneToLocal(
                        scrollTarget.localToScene(scrollTarget.getBoundsInLocal()));
                double maxOffset = Math.max(0, contentHeight - viewportHeight);
                double scrollOffset = Math.min(maxOffset,
                        Math.max(0, targetBounds.getMaxY() + 24 - viewportHeight));
                double scrollRange = mainScrollPane.getVmax() - mainScrollPane.getVmin();
                double scrollValue = maxOffset == 0
                        ? mainScrollPane.getVmin()
                        : mainScrollPane.getVmin() + scrollRange * scrollOffset / maxOffset;
                mainScrollPane.setVvalue(scrollValue);

                if (Math.abs(contentHeight - previousContentHeight) < 0.5
                        && Math.abs(viewportHeight - previousViewportHeight) < 0.5) {
                    stableFrames++;
                } else {
                    stableFrames = 0;
                }
                previousContentHeight = contentHeight;
                previousViewportHeight = viewportHeight;
                elapsedFrames++;

                if (stableFrames >= 3 || elapsedFrames >= 120) {
                    mainScrollPane.setVvalue(scrollValue);
                    stop();
                }
            }
        };
        scrollTimer.start();
    }
    */

    @FXML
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
            fileChooser.setInitialFileName("evaluations.ics");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Fichier calendrier iCalendar (*.ics)", "*.ics"));
            File file = fileChooser.showSaveDialog(assignmentsContainer.getScene().getWindow());
            if (file == null) {
                return;
            }

            List<String> warnings = new ArrayList<>();
            List<Cours> cours = api.getListeCours(selectedSession.get().codeSession(), warnings::add);
            List<Evaluation> evaluations = cours.stream()
                    .flatMap(cour -> cour.getEvaluations().stream())
                    .toList();
            Files.writeString(file.toPath(), IcsCalendarExporter.generate(cours), StandardCharsets.UTF_8);
            Alert confirmation = new Alert(warnings.isEmpty() ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
            confirmation.setTitle("Export terminé");
            confirmation.setHeaderText(warnings.isEmpty()
                    ? "Calendrier enregistré"
                    : "Calendrier enregistré avec des avertissements");
            String content = evaluations.size() + " évaluation(s) exportée(s).";
            if (!warnings.isEmpty()) {
                content += "\n\nÉvaluations ignorées :\n- " + String.join("\n- ", warnings);
            }
            confirmation.setContentText(content);
            confirmation.showAndWait();
        } catch (IOException | RuntimeException exception) {
            showExportError("Impossible de récupérer les évaluations ou d'enregistrer le calendrier : "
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
                                 String codeCours) {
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
            }
        });
    }

    private void updateAssignmentCount() {
        int total = assignmentCards.size();
        assignmentCountLabel.setText(total + (total != 1 ? " évaluations" : " évaluation"));
    }


    /*
    private HBox createStudySessionCard(
            String cours,
            String evaluation,
            String echeance,
            int duree,
            double progression,
            String couleur) {

        HBox card = new HBox(15);
        card.setAlignment(Pos.CENTER_LEFT);

        card.setStyle(
                "-fx-background-color: #f8f9fc;" +
                        "-fx-background-radius: 10px;" +
                        "-fx-padding: 16px;");

        Label courseLabel = new Label(
                cours.toUpperCase(Locale.ROOT));

        courseLabel.setStyle(
                "-fx-font-size: 11px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: " + couleur + ";");

        Label evaluationLabel = new Label(evaluation);

        evaluationLabel.setStyle(
                "-fx-font-size: 15px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #29364d;");

        Label deadlineLabel = new Label(
                "Échéance : " + echeance);

        deadlineLabel.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #8994a8;");

        ProgressBar progressBar =
                new ProgressBar(progression / 100.0);

        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setStyle("-fx-accent: " + couleur + ";");

        Label progressLabel =
                new Label(formatNumber(progression) + " %");

        HBox progressRow =
                new HBox(10, progressBar, progressLabel);

        progressRow.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(progressBar, Priority.ALWAYS);

        VBox information = new VBox(
                6,
                courseLabel,
                evaluationLabel,
                deadlineLabel,
                progressRow);

        HBox.setHgrow(information, Priority.ALWAYS);

        Label durationTitle = new Label("À travailler");

        Label durationLabel =
                new Label(formatDuration(duree));

        durationLabel.setStyle(
                "-fx-font-size: 20px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #5363d8;");

        VBox durationBox = new VBox(
                5, durationTitle, durationLabel);

        durationBox.setAlignment(Pos.CENTER);

        durationBox.setStyle(
                "-fx-background-color: #eef0ff;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 12px;");

        card.getChildren().addAll(
                information, durationBox);

        return card;
    }

    private void actualiserPlanningCalendrier(List<PeriodeDisponibilite> disponibilites) {
        List<CreneauEtude> creneaux = disponibilites.stream()
                .map(periode -> new CreneauEtude(periode.debut(), periode.fin()))
                .toList();
        var planningParCreneau = planificateur.genererPlanningParCreneaux(cours, creneaux);
        Map<PeriodeDisponibilite, WeeklyCalendarView.LibellePlanning> libelles = new HashMap<>();
        planningParCreneau.forEach((creneau, seances) -> {
            PeriodeDisponibilite periode = new PeriodeDisponibilite(creneau.debut(), creneau.fin());
            if (seances.isEmpty()) {
                String message = "Aucune évaluation configurée";
                libelles.put(periode, new WeeklyCalendarView.LibellePlanning(message, message));
                return;
            }

            String duree = formatDuration(seances.stream().mapToInt(SeanceEtude::getDuree).sum());
            Map<Cours, Integer> minutesParCours = new LinkedHashMap<>();
            for (SeanceEtude seance : seances) {
                minutesParCours.merge(seance.getCours(), seance.getDuree(), Integer::sum);
            }
            StringJoiner lignes = new StringJoiner("\n");
            minutesParCours.forEach((matiere, minutes) -> lignes.add(
                    matiere.getNom() + " = " + formatDuration(minutes)));
            libelles.put(periode, new WeeklyCalendarView.LibellePlanning(
                    lignes.toString(), duree + " à étudier\n" + lignes));
        });
        calendrier.afficherLibellesPlanning(libelles);
    }

    private String formatDuration(int minutes) {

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

    private static int parseAvailableMinutes(String text) {
        String duration = text.strip().toLowerCase(Locale.ROOT);
        double hours;
        if (duration.matches("[0-9]{1,2}\\s*h(\\s*[0-9]{1,2}(\\s*(min|minutes?))?)?")) {
            String[] parts = duration.split("h", 2);
            String minuteText = parts[1].replaceFirst("\\s*(min|minutes?)$", "").strip();
            int minutes = minuteText.isEmpty() ? 0 : Integer.parseInt(minuteText);
            if (minutes >= 60) {
                throw new IllegalArgumentException("Les minutes doivent être comprises entre 0 et 59.");
            }
            hours = Integer.parseInt(parts[0].strip()) + minutes / 60.0;
        } else {
            try {
                hours = Double.parseDouble(duration.replace(',', '.'));
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Saisissez une durée comme 4 h 30 min.", exception);
            }
        }
        if (!Double.isFinite(hours) || hours < 0 || hours > 24) {
            throw new IllegalArgumentException("Le temps disponible doit être compris entre 0 et 24 heures.");
        }
        return (int) Math.round(hours * 60);
    }


    private void displayDayPlanner() {

        plannerDateLabel.setText(
                planning.getDateDebut().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE d MMMM yyyy",
                                Locale.FRENCH)));

        availableTimeLabel.setText(
                formatDuration(preferences.getTempsDisponible(planning.getDateDebut().getDayOfWeek())));

        // Nombre de matières réellement sélectionnées
        long nombreCours = planning.getSeances().stream()
                .map(seance -> seance.getCours().getId())
                .distinct()
                .count();

        plannedCoursesLabel.setText(
                Long.toString(nombreCours));

        studySessionsContainer.getChildren().clear();

        // Affichage des séances générées
        for (SeanceEtude seance : planning.getSeances()) {

            Cours matiere = seance.getCours();
            Evaluation evaluation = seance.getRemise();

            String echeance = evaluation.getDateEvaluation()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

            studySessionsContainer.getChildren().add(
                    createStudySessionCard(
                            matiere.getNom(),
                            evaluation.getNom(),
                            echeance,
                            seance.getDuree(),
                            evaluation.getProgression(),
                            "#5363d8"
                    )
            );
        }

        if (planning.estVide()) {

            studySessionsContainer.getChildren().add(
                    new Label("Aucune séance à planifier aujourd'hui."));
        }

        // Masquer le formulaire
        dayConfigurationSection.setVisible(false);
        dayConfigurationSection.setManaged(false);
        dayConfigurationContainer.setVisible(false);
        dayConfigurationContainer.setManaged(false);

        // Afficher le planning
        dayPlannerContainer.setVisible(true);
        dayPlannerContainer.setManaged(true);
    }
    */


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

    private record AssignmentInfo(String title, String course, String dueLabel, int weightPercent) {
    }

    private final class AssignmentCard {
        private final Evaluation info;
        private final VBox root = new VBox(9);
        private final VBox editor = new VBox(10);
        private final Label titleLabel;
        private final TextField estimatedTimeField = new TextField("1");
        private final TextField progressPercentField = new TextField("0");
        private final Label validationMessage = new Label();

        private AssignmentCard(Evaluation info, String nomCourse) {
            this.info = info;
            root.setStyle("-fx-background-color: #f8f9fc; -fx-background-radius: 10px; -fx-padding: 10px;");

            titleLabel = new Label(info.getNom());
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
            estimatedTimeField.setPromptText("0,25 à 8");
            estimatedTimeField.setPrefWidth(100.0);
            estimatedTimeField.setStyle(inputStyle);
            estimatedTimeField.setTextFormatter(new TextFormatter<>(change ->
                    change.getControlNewText().matches("\\d{0,2}([.,]\\d{0,2})?") ? change : null));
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
            estimatedHours = estimatedTimeSlider.getValue();
            progressPercent = (int) Math.round(progressSlider.getValue());
            int tempsPrevu = (int) Math.round(estimatedHours * 60);
            info.configurer(tempsPrevu, progressPercent);
            configured = true;
            statusLabel.setText("Configurée · " + formatNumber(estimatedHours) + " h · " + progressPercent + " % fait");
            statusLabel.setStyle("-fx-background-color: #e6f7ed;" + "-fx-background-radius: 10px;" + "-fx-padding: 6px 9px;" + "-fx-text-fill: #27834b;" + "-fx-font-size: 11px;");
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
            updateAssignmentCount();
            if (calendrier != null && !calendrier.getDisponibilites().isEmpty()) {
                actualiserPlanningCalendrier(calendrier.getDisponibilites());
            }
        }

        private void showValidationMessage(String message) {
            validationMessage.setText(message == null ? "" : message);
            validationMessage.setVisible(message != null);
            validationMessage.setManaged(message != null);
        }

        private void updateTitleStyle() {
            String couleur = info.estConfiguree() ? "#d94680" : "#8994a8";
            titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + couleur + ";");
        }

        private void setEditorVisible(boolean visible) {
            editor.setVisible(visible);
            editor.setManaged(visible);
        }

    }

    static int parseEstimatedMinutes(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Saisissez un temps estimé entre 0,25 et 8 heures.");
        }

        double hours;
        try {
            hours = Double.parseDouble(text.strip().replace(',', '.'));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Saisissez un temps estimé valide en heures.", exception);
        }

        if (!Double.isFinite(hours) || hours < 0.25 || hours > 8) {
            throw new IllegalArgumentException("Le temps estimé doit être compris entre 0,25 et 8 heures.");
        }
        return (int) Math.round(hours * 60);
    }

    public API getApi() {
        return api;
    }

    public void setApi(API api) {
        this.api = api;
        greetingLabel.setText("Bonjour, " + api.getUserInfo().name() + " 👋");
    }
}
