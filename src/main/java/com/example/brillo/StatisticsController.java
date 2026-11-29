package com.example.brillo;

import com.example.brillo.domaine.Statistiques;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Locale;

public class StatisticsController {
    private Statistiques statistiques;
    private final Map<String, Double> hypotheses = new HashMap<>();
    private String dernierCoursSelectionne;

    @FXML
    private ComboBox<String> sessionSelector;
    @FXML
    private ComboBox<String> courseSelector;
    @FXML
    private Label selectionSummaryLabel;
    @FXML
    private Label currentAverageLabel;
    @FXML
    private Label remainingEvaluationsLabel;
    @FXML
    private Label completedEvaluationsLabel;
    @FXML
    private Label goalsAtRiskLabel;
    @FXML
    private VBox simulatorContainer;
    @FXML
    private VBox chartContainer;
    @FXML
    private Button closeButton;

    @FXML
    private void initialize() {
        sessionSelector.setDisable(true);
        courseSelector.setOnAction(event -> refreshStatistics());
        sessionSelector.setOnAction(event -> refreshStatistics());
    }

    public void setStatistiques(Statistiques statistiques) {
        this.statistiques = statistiques;
        chargerCours();
        refreshStatistics();
    }

    private void chargerCours() {
        if (statistiques == null) {
            return;
        }
        courseSelector.getItems().clear();
        for (Cours cours : statistiques.getCours()) {
            courseSelector.getItems().add(cours.getNom());
        }
        if (!courseSelector.getItems().isEmpty()) {
            courseSelector.getSelectionModel().selectFirst();
        }
    }


    @FXML
    private void onCloseStatistics() {
        ((Stage) closeButton.getScene().getWindow()).close();
    }

    private void refreshStatistics() {
        if (statistiques == null || courseSelector.getValue() == null) {
            return;
        }
        String selectedCourse = courseSelector.getValue();
        Cours cours = statistiques.getCours().stream().filter(c -> c.getNom().equals(selectedCourse)).findFirst().orElse(null);
        if (cours == null) {
            return;
        }
        String coursId = cours.getId();
        if (!coursId.equals(dernierCoursSelectionne)) {
            hypotheses.clear();
            dernierCoursSelectionne = coursId;
        }
        selectionSummaryLabel.setText(cours.getNom());
        double moyenne = statistiques.moyenneCours(coursId);
        currentAverageLabel.setText(String.format("%.1f %%", moyenne));
        List<Evaluation> evaluationsRestantes = statistiques.evaluationsRestantes(coursId);
        remainingEvaluationsLabel.setText(String.valueOf(evaluationsRestantes.size()));
        long evaluationsTerminees = statistiques.evaluationsTerminees(coursId);
        completedEvaluationsLabel.setText(String.valueOf(evaluationsTerminees));
        boolean coursARisque = statistiques.coursARisque().stream().anyMatch(c -> c.getId().equals(coursId));
        goalsAtRiskLabel.setText(goalStatusText(cours, coursARisque));
        simulatorContainer.getChildren().clear();
        Label moyenneFinaleLabel = new Label();
        moyenneFinaleLabel.setStyle("-fx-font-weight: bold;");
        for (Evaluation evaluation : evaluationsRestantes) {
            simulatorContainer.getChildren().add(createSimulationCard(evaluation, coursId, moyenneFinaleLabel));
        }
        simulatorContainer.getChildren().add(moyenneFinaleLabel);
        actualiserMoyenneFinale(coursId, moyenneFinaleLabel);
        createProgressChart(coursId, selectedCourse);
    }

    static String goalStatusText(Cours cours, boolean coursARisque) {
        String statut = coursARisque ? "Pas en voie d'atteindre l'objectif" : "En voie d'atteindre l'objectif";
        String objectif = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.FRENCH))
                .format(cours.getNoteEsperee());
        return statut + " · objectif : " + objectif + " %";
    }

    private VBox createSimulationCard(Evaluation evaluation, String coursId, Label moyenneFinaleLabel) {
        VBox card = new VBox(10);
        card.getStyleClass().add("simulation-card");
        Label assignmentLabel = new Label("Évaluation : " + evaluation.getNom());
        Slider gradeSlider = new Slider(0, 100, 75);
        gradeSlider.setShowTickLabels(true);
        gradeSlider.setShowTickMarks(true);
        gradeSlider.setMajorTickUnit(25);
        gradeSlider.setBlockIncrement(1);
        Label gradeLabel = new Label("Note simulée : 75 %");
        Label weightLabel = new Label("Pondération : " + evaluation.getPonderation() + " %");
        hypotheses.put(evaluation.getId(), 75.0);
        gradeSlider.valueProperty().addListener(
                (observable, ancienneValeur, nouvelleValeur) -> {
                    double note = nouvelleValeur.doubleValue();
                    hypotheses.put(evaluation.getId(), note);
                    gradeLabel.setText(String.format("Note simulée : %.0f %%", note));
                    actualiserMoyenneFinale(coursId, moyenneFinaleLabel);
                }
        );
        HBox sliderContainer = new HBox(10);
        sliderContainer.getChildren().add(gradeSlider);
        HBox.setHgrow(gradeSlider, Priority.ALWAYS);
        card.getChildren().addAll(assignmentLabel, weightLabel, sliderContainer, gradeLabel);
        return card;
    }

    private void createProgressChart(String coursId, String selectedCourse) {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Points enregistrés");
        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        yAxis.setLabel("Note (%)");
        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Progression - " + selectedCourse);
        chart.setAnimated(false);
        XYChart.Series<Number, Number> studentGrades = new XYChart.Series<>();
        studentGrades.setName("Ma moyenne");
        XYChart.Series<Number, Number> groupAverage = new XYChart.Series<>();
        groupAverage.setName("Moyenne de classe");
        List<Statistiques.PointCourbe> points = statistiques.courbeAvancement(coursId);
        int index = 1;
        for (Statistiques.PointCourbe point : points) {
            studentGrades.getData().add(new XYChart.Data<>(index, point.toi()));
            if (point.moyenneClasse() != null) {
                groupAverage.getData().add(new XYChart.Data<>(index, point.moyenneClasse()));
            }
            index++;
        }
        chart.getData().addAll(studentGrades, groupAverage);
        chartContainer.getChildren().setAll(chart);
    }

    private void actualiserMoyenneFinale(String coursId, Label moyenneFinaleLabel) {
        double moyenneSimulee = statistiques.simuler(coursId, hypotheses);
        moyenneFinaleLabel.setText(String.format("Moyenne finale projetée : %.1f %%", moyenneSimulee));
    }
}

