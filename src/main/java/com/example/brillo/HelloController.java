package com.example.brillo;

import com.example.brillo.brioAPI.API;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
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
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import com.example.brillo.domaine.PreferencesUtilisateur;

import java.time.LocalDate;

import javafx.scene.control.ProgressBar;

import java.time.format.DateTimeFormatter;

import static java.time.LocalDateTime.now;

public class HelloController {

    private API api;
    private static final List<AssignmentInfo> SAMPLE_ASSIGNMENTS = List.of(
            new AssignmentInfo("Révision du chapitre 6", "Mathématiques", "Aujourd'hui", 20),
            new AssignmentInfo("Compte rendu de laboratoire", "Biologie", "Demain", 25),
            new AssignmentInfo("Lecture : pages 42–68", "Histoire", "Dans 2 jours", 15),
            new AssignmentInfo("Exercices de grammaire", "Français", "Dans 3 jours", 10),
            new AssignmentInfo("Préparer la présentation", "Anglais", "Dans 5 jours", 30)
    );
    private PreferencesUtilisateur preferences;
    private List<Cours> cours = new ArrayList<>();

    private final Planificateur planificateur =
            new Planificateur();

    private Planning planning;
    @FXML
    private VBox assignmentsContainer;
    @FXML
    private Label assignmentCountLabel;
    @FXML
    private TextField mathPercentageGoal;
    @FXML
    private TextField mathLetterGoal;
    @FXML
    private TextField biologyPercentageGoal;
    @FXML
    private TextField biologyLetterGoal;
    @FXML
    private TextField historyPercentageGoal;
    @FXML
    private TextField historyLetterGoal;
    @FXML
    private TextField frenchPercentageGoal;
    @FXML
    private TextField frenchLetterGoal;
    @FXML
    private TextField englishPercentageGoal;
    @FXML
    private TextField englishLetterGoal;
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
    private TextField courseCountField;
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

    @FXML
    private void initialize() {
        linkGradeInputs(mathPercentageGoal, mathLetterGoal);
        linkGradeInputs(biologyPercentageGoal, biologyLetterGoal);
        linkGradeInputs(historyPercentageGoal, historyLetterGoal);
        linkGradeInputs(frenchPercentageGoal, frenchLetterGoal);
        linkGradeInputs(englishPercentageGoal, englishLetterGoal);

    }

    public void init_controlleur() {

        cours = api.getListeCours("A26", s -> {});

        assignmentCards.clear();
        assignmentsContainer.getChildren().clear();

        for (Cours matiere : cours) {

            List<Evaluation> evaluations =
                    api.getListeEvaluations(matiere.getId(), matiere.getNom(), s -> {});

            for (Evaluation evaluation : evaluations) {

                matiere.ajouterRemise(evaluation);

                AssignmentCard card = new AssignmentCard(
                        evaluation,
                        matiere.getNom());

                assignmentCards.add(card);
                assignmentsContainer.getChildren().add(card.root);
            }
        }

        updateAssignmentCount();
    }

    @FXML
    private void onOpenStatistics() throws IOException {
        FXMLLoader loader = new FXMLLoader(HelloController.class.getResource("statistiques.fxml"));
        Stage statisticsStage = new Stage();
        statisticsStage.initOwner((Stage) statisticsButton.getScene().getWindow());
        statisticsStage.setTitle("Study Flow · Mes statistiques");
        statisticsStage.setScene(new Scene(loader.load(), 1240, 900));
        statisticsStage.setMinWidth(1240);
        statisticsStage.setMinHeight(820);
        statisticsStage.show();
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
            double heures = Double.parseDouble(
                    availableTimeField.getText().replace(',', '.'));

            int nombreMatieres = Integer.parseInt(
                    courseCountField.getText());

            if (!Double.isFinite(heures) || heures < 0 || heures > 24) {
                throw new IllegalArgumentException(
                        "Le temps disponible doit être compris entre 0 et 24 heures.");
            }

            int minutes = (int) Math.round(heures * 60);

            LocalDate aujourdHui = LocalDate.now();

            preferences = new PreferencesUtilisateur(nombreMatieres);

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

        TextInputDialog sessionDialog = new TextInputDialog();
        sessionDialog.setTitle("Exporter le calendrier");
        sessionDialog.setHeaderText("Choisissez la session Brio à exporter");
        sessionDialog.setContentText("Code de session :");
        Optional<String> session = sessionDialog.showAndWait()
                .map(String::trim)
                .filter(value -> !value.isBlank());
        if (session.isEmpty()) {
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

        try {
            List<String> warnings = new ArrayList<>();
            List<Cours> cours = api.getListeCours(session.get(), warnings::add);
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

    private void showExportError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur d'export");
        alert.setHeaderText("Le calendrier n'a pas pu être exporté");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void linkGradeInputs(TextField percentageField, TextField letterField) {
        AtomicBoolean syncing = new AtomicBoolean();
        percentageField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (syncing.get()) {
                return;
            }
            Double percentage = parsePercentage(newValue);
            if (percentage != null) {
                syncing.set(true);
                letterField.setText(letterForPercentage(percentage));
                syncing.set(false);
            }
        });
        letterField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (syncing.get()) {
                return;
            }
            Integer percentage = percentageForLetter(newValue);
            if (percentage != null) {
                syncing.set(true);
                percentageField.setText(Integer.toString(percentage));
                letterField.setText(letterForPercentage(percentage));
                syncing.set(false);
            }
        });
    }

    private void updateAssignmentCount() {
        long configuredCount = assignmentCards.stream()
                .filter(card -> card.info.estConfiguree())
                .count();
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

    private String formatDuration(int minutes) {

        int heures = minutes / 60;
        int reste = minutes % 60;

        if (heures == 0) {
            return reste + " min";
        }

        if (reste == 0) {
            return heures + " h";
        }

        return heures + " h " + reste;
    }


    private void displayDayPlanner() {

        plannerDateLabel.setText(
                planning.getDateDebut().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE d MMMM yyyy",
                                Locale.FRENCH)));

        // Temps réellement planifié
        availableTimeLabel.setText(
                formatDuration(planning.calculerTempsTotal()));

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

    private static Integer percentageForLetter(String text) {
        if (text == null) {
            return null;
        }
        return switch (text.trim().toUpperCase(Locale.ROOT)) {
            case "A" -> 90;
            case "B" -> 80;
            case "C" -> 70;
            case "D" -> 60;
            case "F" -> 50;
            default -> null;
        };
    }

    private static String letterForPercentage(double percentage) {
        //todo aller chercher la conversion pour ce cours dans API
        if (percentage >= 90) {
            return "A";
        }
        if (percentage >= 80) {
            return "B";
        }
        if (percentage >= 70) {
            return "C";
        }
        if (percentage >= 60) {
            return "D";
        }
        return "F";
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
        private final Slider estimatedTimeSlider = new Slider(0.25, 8, 1);
        private final Slider progressSlider = new Slider(0, 100, 0);
        private boolean configured;
        private double estimatedHours = 1;
        private int progressPercent;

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

            configureSlider(estimatedTimeSlider, 1, 3, 0.25);
            configureSlider(progressSlider, 25, 4, 5);
            Label estimateValue = new Label(formatNumber(estimatedTimeSlider.getValue()) + " h");
            Label progressValue = new Label("0 %");
            estimatedTimeSlider.valueProperty().addListener((observable, oldValue, newValue) ->
                    estimateValue.setText(formatNumber(newValue.doubleValue()) + " h"));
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

            estimatedHours = estimatedTimeSlider.getValue();

            progressPercent =
                    (int) Math.round(progressSlider.getValue());

            int minutes = (int) Math.round(estimatedHours * 60);

            // Configuration dans le domaine
            info.configurer(minutes, progressPercent);

            statusLabel.setText(
                    "Configurée · "
                            + formatNumber(estimatedHours)
                            + " h · "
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
        }

        private void setEditorVisible(boolean visible) {
            editor.setVisible(visible);
            editor.setManaged(visible);
        }

        private void configureSlider(Slider slider, double majorTick, int minorTickCount, double blockIncrement) {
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
