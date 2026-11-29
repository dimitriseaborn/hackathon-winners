package com.example.brillo;

import com.example.brillo.brioAPI.API;
import com.example.brillo.brioAPI.EchelleCoteConverter;
import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.CreneauEtude;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PeriodeDisponibilite;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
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

import java.time.format.DateTimeFormatter;

import static java.time.LocalDateTime.now;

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
    private PreferencesUtilisateur preferences;
    private List<Cours> cours = new ArrayList<>();
    private WeeklyCalendarView calendrier;

    private final Planificateur planificateur =
            new Planificateur();

    private Planning planning;
    @FXML
    private VBox assignmentsContainer;
    @FXML
    private Label assignmentCountLabel;
    @FXML
    private VBox courseGoalsContainer;
    @FXML
    private VBox dashboardContent;
    @FXML
    private TextArea plannerResultArea;
    @FXML
    private Button statisticsButton;
    @FXML
    private Button configureDayButton;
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
        Node header = dashboardContent.getChildren().get(0);
        List<Node> dashboardSections = new ArrayList<>(
                dashboardContent.getChildren().subList(1, dashboardContent.getChildren().size()));
        dashboardContent.getChildren().clear();

        VBox dashboardTabContent = new VBox(24.0);
        dashboardTabContent.getChildren().setAll(dashboardSections);

        Tab dashboardTab = new Tab("Tableau de bord", dashboardTabContent);
        calendrier = new WeeklyCalendarView(cours, this::actualiserPlanningCalendrier);
        Tab calendarTab = new Tab("Calendrier", calendrier);
        dashboardTab.setClosable(false);
        calendarTab.setClosable(false);

        TabPane tabs = new TabPane(dashboardTab, calendarTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setPrefHeight(680.0);
        tabs.setMinHeight(560.0);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        dashboardContent.getChildren().setAll(header, tabs);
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
        Label courseLabel = new Label(nomCoursSimplifie(course));
        courseLabel.setMinWidth(Region.USE_PREF_SIZE);
        if (course.getNom() != null && !course.getNom().isBlank()) {
            courseLabel.setTooltip(new Tooltip(course.getNom()));
        }
        courseLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #29364d;");

        TextField percentageGoal = new TextField("85");
        percentageGoal.setPrefWidth(70.0);
        TextField letterGoal = new TextField();
        letterGoal.setPrefWidth(58.0);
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

    private static String nomCoursSimplifie(Cours course) {
        if (course.getCodeCours() != null && !course.getCodeCours().isBlank()) {
            return course.getCodeCours().trim();
        }
        if (course.getNom() != null && !course.getNom().isBlank()) {
            return course.getNom().trim();
        }
        return "Cours sans nom";
    }

    public void ajusterLargeurMinimale() {
        if (dashboardContent.getScene() != null) {
            Stage stage = (Stage) dashboardContent.getScene().getWindow();
            WindowSizing.ajusterLargeurMinimale(stage, dashboardContent);
        }
    }

    @FXML
    private void onOpenStatistics() throws IOException {
        FXMLLoader loader = new FXMLLoader(HelloController.class.getResource("statistiques.fxml"));
        Stage statisticsStage = new Stage();
        statisticsStage.initOwner((Stage) statisticsButton.getScene().getWindow());
        statisticsStage.setTitle("Study Flow · Mes statistiques");
        Scene scene = new Scene(loader.load(), 1240, 900);
        statisticsStage.setScene(scene);
        statisticsStage.setMinHeight(820);
        statisticsStage.show();
        WindowSizing.ajusterLargeurMinimale(statisticsStage, (Region) scene.getRoot());
    }

    @FXML
    private void onConfigureDay() {

        configureDayButton.setVisible(false);
        configureDayButton.setManaged(false);

        dayPlannerContainer.setVisible(false);
        dayPlannerContainer.setManaged(false);

        dayConfigurationContainer.setVisible(true);
        dayConfigurationContainer.setManaged(true);
    }

    @FXML
    private void onCreatePlan() {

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

        } catch (IllegalArgumentException e) {

            plannerResultArea.setText(
                    "Configuration invalide : " + e.getMessage());

            plannerResultContainer.setVisible(true);
            plannerResultContainer.setManaged(true);
        }
    }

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
        long configuredCount = assignmentCards.stream()
                .filter(card -> card.info.estConfiguree())
                .count();
        int total = assignmentCards.size();
        assignmentCountLabel.setText(total + (total > 1 ? " évaluations" : " évaluation")
                + " · " + configuredCount + (configuredCount > 1 ? " configurées" : " configurée"));
    }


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
        dayConfigurationContainer.setVisible(false);
        dayConfigurationContainer.setManaged(false);

        // Afficher le planning
        dayPlannerContainer.setVisible(true);
        dayPlannerContainer.setManaged(true);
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

    private record AssignmentInfo(String title, String course, String dueLabel, int weightPercent) {
    }

    private final class AssignmentCard {
        private final Evaluation info;
        private final VBox root = new VBox(9);
        private final VBox editor = new VBox(10);
        private final Label statusLabel = new Label("À configurer");
        private final Slider estimatedTimeSlider = new Slider(15, 480, 60);
        private final Slider progressSlider = new Slider(0, 100, 0);

        private AssignmentCard(Evaluation info, String nomCourse) {
            this.info = info;
            root.setStyle("-fx-background-color: #f8f9fc; -fx-background-radius: 10px; -fx-padding: 10px;");

            Label titleLabel = new Label(info.getNom());
            titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #29364d;");
            Label courseLabel = new Label(nomCourse + "  ·  " + info.calculerJoursRestantsFormatee(now()));
            courseLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #8994a8;");
            VBox titleBox = new VBox(4, titleLabel, courseLabel);
            HBox.setHgrow(titleBox, Priority.ALWAYS);
            Label weightLabel = new Label(info.getPonderation() + " % de la note");
            weightLabel.setStyle("-fx-background-color: #eef0ff; -fx-background-radius: 10px; -fx-padding: 6px 9px; -fx-text-fill: #5363d8; -fx-font-size: 11px; -fx-font-weight: bold;");
            statusLabel.setStyle("-fx-background-color: #fff0e8; -fx-background-radius: 10px; -fx-padding: 6px 9px; -fx-text-fill: #d97742; -fx-font-size: 11px;");

            Button toggleButton = new Button();
            toggleButton.setGraphic(new HBox(12, titleBox, weightLabel, statusLabel));
            toggleButton.setAlignment(Pos.CENTER_LEFT);
            toggleButton.setMaxWidth(Double.MAX_VALUE);
            toggleButton.setStyle("-fx-background-color: transparent; -fx-padding: 3px; -fx-cursor: hand;");
            toggleButton.setOnAction(event -> setEditorVisible(!editor.isVisible()));

            configureSlider(estimatedTimeSlider, 60, 3, 15);
            configureSlider(progressSlider, 20, 1, 10);
            Label estimateValue = new Label(formatDuration((int) estimatedTimeSlider.getValue()));
            Label progressValue = new Label("0 %");
            estimatedTimeSlider.valueProperty().addListener((observable, oldValue, newValue) ->
                    estimateValue.setText(formatDuration((int) Math.round(newValue.doubleValue()))));
            progressSlider.valueProperty().addListener((observable, oldValue, newValue) ->
                    progressValue.setText(Math.round(newValue.doubleValue()) + " %"));

            editor.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-padding: 12px;");
            editor.getChildren().addAll(
                    createSliderRow("Temps estimé", estimateValue), estimatedTimeSlider,
                    createSliderRow("Avancement du travail", progressValue), progressSlider
            );
            Button saveButton = new Button("Enregistrer la remise");
            saveButton.setStyle("-fx-background-color: #5363d8; -fx-background-radius: 7px; -fx-padding: 8px 12px; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
            saveButton.setOnAction(event -> saveConfiguration());
            editor.getChildren().add(saveButton);
            setEditorVisible(false);
            root.getChildren().addAll(toggleButton, editor);
        }

        private HBox createSliderRow(String title, Label value) {
            Label titleLabel = new Label(title);
            titleLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #526078;");
            value.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #5363d8;");
            HBox row = new HBox(titleLabel, value);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setSpacing(8);
            HBox.setHgrow(titleLabel, Priority.ALWAYS);
            return row;
        }

        private void saveConfiguration() {

            int minutes = (int) Math.round(estimatedTimeSlider.getValue());
            int progressPercent = (int) Math.round(progressSlider.getValue());

            // Configuration dans le domaine
            info.configurer(minutes, progressPercent);

            statusLabel.setText(
                    "Configurée · "
                            + formatDuration(minutes)
                            + " · "
                            + progressPercent
                            + " % fait");

            statusLabel.setStyle(
                    "-fx-background-color: #e6f7ed;" +
                            "-fx-background-radius: 10px;" +
                            "-fx-padding: 6px 9px;" +
                            "-fx-text-fill: #27834b;" +
                            "-fx-font-size: 11px;");

            setEditorVisible(false);
            updateAssignmentCount();
            if (calendrier != null && !calendrier.getDisponibilites().isEmpty()) {
                actualiserPlanningCalendrier(calendrier.getDisponibilites());
            }
        }

        private void setEditorVisible(boolean visible) {
            editor.setVisible(visible);
            editor.setManaged(visible);
        }

        private void configureSlider(Slider slider, double majorTick, int minorTickCount, double blockIncrement) {
            slider.setPrefWidth(240);
            slider.setMaxWidth(240);
            slider.setMajorTickUnit(majorTick);
            slider.setMinorTickCount(minorTickCount);
            slider.setBlockIncrement(blockIncrement);
            slider.setSnapToTicks(true);
            slider.setShowTickMarks(true);
            slider.setShowTickLabels(false);
        }

    }

    public API getApi() {
        return api;
    }

    public void setApi(API api) {
        this.api = api;
        greetingLabel.setText("Bonjour, " + api.getUserInfo().name() + " 👋");
    }
}
