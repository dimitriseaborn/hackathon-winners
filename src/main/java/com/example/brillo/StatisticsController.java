package com.example.brillo;

import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;

public class StatisticsController {
    private static final List<String> COURSES = List.of(
            "Mathématiques", "Biologie", "Histoire", "Français", "Anglais"
    );

    private static final Map<String, CourseSnapshot> DEMO_STATISTICS = Map.of(
            "Mathématiques", new CourseSnapshot(84, 2, 4, 1, List.of("Examen final", "Devoir intégrateur"),
                    List.of(58, 66, 74, 82, 91, 98), List.of(62, 66, 70, 75, 79, 83)),
            "Biologie", new CourseSnapshot(78, 3, 3, 2, List.of("Compte rendu de laboratoire", "Examen de synthèse", "Quiz final"),
                    List.of(55, 63, 70, 77, 83, 89), List.of(60, 64, 69, 74, 78, 82)),
            "Histoire", new CourseSnapshot(88, 1, 5, 0, List.of("Dissertation finale"),
                    List.of(65, 71, 78, 84, 90, 96), List.of(62, 67, 71, 75, 79, 83)),
            "Français", new CourseSnapshot(82, 2, 4, 1, List.of("Analyse littéraire", "Rédaction finale"),
                    List.of(60, 66, 72, 79, 85, 92), List.of(61, 66, 70, 74, 78, 82)),
            "Anglais", new CourseSnapshot(91, 1, 6, 0, List.of("Présentation orale"),
                    List.of(72, 77, 82, 87, 92, 98), List.of(65, 69, 73, 77, 81, 85))
    );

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
        sessionSelector.getItems().setAll("Automne 2026", "Hiver 2026", "Automne 2025");
        courseSelector.getItems().setAll(COURSES);
        sessionSelector.getSelectionModel().selectFirst();
        courseSelector.getSelectionModel().selectFirst();
        sessionSelector.setOnAction(event -> refreshStatistics());
        courseSelector.setOnAction(event -> refreshStatistics());
        refreshStatistics();
    }

    @FXML
    private void onCloseStatistics() {
        ((Stage) closeButton.getScene().getWindow()).close();
    }

    private void refreshStatistics() {
        String selectedCourse = courseSelector.getValue();
        String selectedSession = sessionSelector.getValue();
        CourseSnapshot snapshot = DEMO_STATISTICS.get(selectedCourse);
        if (snapshot == null || selectedSession == null) {
            return;
        }

        selectionSummaryLabel.setText(selectedCourse + " · " + selectedSession + " · données de démonstration");
        currentAverageLabel.setText(snapshot.currentAverage() + " %");
        remainingEvaluationsLabel.setText(Integer.toString(snapshot.remainingEvaluations()));
        completedEvaluationsLabel.setText(Integer.toString(snapshot.completedEvaluations()));
        goalsAtRiskLabel.setText(Integer.toString(snapshot.goalsAtRisk()));
        simulatorContainer.getChildren().clear();
        for (String assignment : snapshot.remainingAssignments()) {
            simulatorContainer.getChildren().add(createSimulationCard(assignment));
        }
        createProgressChart(snapshot, selectedCourse);
    }

    private VBox createSimulationCard(String assignment) {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: #f8f9fc; -fx-background-radius: 10px; -fx-padding: 14px;");

        Label assignmentLabel = new Label(assignment);
        assignmentLabel.setWrapText(true);
        assignmentLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #29364d;");

        Slider gradeSlider = new Slider(0, 100, 75);
        gradeSlider.setMajorTickUnit(25);
        gradeSlider.setShowTickMarks(true);
        gradeSlider.setShowTickLabels(false);
        gradeSlider.setBlockIncrement(1);
        gradeSlider.setMaxWidth(Double.MAX_VALUE);

        Label simulatedGradeLabel = new Label("Note fictive : 75 %");
        simulatedGradeLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #5363d8;");
        gradeSlider.valueProperty().addListener((observable, oldValue, newValue) ->
                simulatedGradeLabel.setText("Note fictive : " + Math.round(newValue.doubleValue()) + " %"));

        TextField expectedGradeField = new TextField("Note attendue : -- % · Objectif : non calculé");
        expectedGradeField.setEditable(false);
        expectedGradeField.setFocusTraversable(false);
        expectedGradeField.setStyle("-fx-background-color: white; -fx-border-color: #e5e9f1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-text-fill: #718096;");

        HBox sliderHeader = new HBox(simulatedGradeLabel);
        sliderHeader.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(simulatedGradeLabel, Priority.ALWAYS);
        card.getChildren().addAll(assignmentLabel, sliderHeader, gradeSlider, expectedGradeField);
        return card;
    }

    private void createProgressChart(CourseSnapshot snapshot, String selectedCourse) {
        NumberAxis sessionProgressAxis = new NumberAxis(0, 100, 20);
        sessionProgressAxis.setLabel("Progression de la session (%)");
        NumberAxis gradeAxis = new NumberAxis(0, 100, 20);
        gradeAxis.setLabel("Note (%)");

        LineChart<Number, Number> chart = new LineChart<>(sessionProgressAxis, gradeAxis);
        chart.setTitle("Évolution illustrative · " + selectedCourse);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setPrefHeight(340);

        XYChart.Series<Number, Number> studentGrades = new XYChart.Series<>();
        studentGrades.setName("Ma note");
        addDemoPoints(studentGrades, snapshot.studentProgress());

        XYChart.Series<Number, Number> groupAverage = new XYChart.Series<>();
        groupAverage.setName("Moyenne du groupe");
        addDemoPoints(groupAverage, snapshot.groupProgress());

        chart.getData().setAll(List.of(studentGrades, groupAverage));
        chartContainer.getChildren().setAll(chart);
    }

    private void addDemoPoints(XYChart.Series<Number, Number> series, List<Integer> grades) {
        List<Integer> sessionProgress = List.of(0, 20, 40, 60, 80, 100);
        for (int index = 0; index < grades.size(); index++) {
            series.getData().add(new XYChart.Data<>(sessionProgress.get(index), grades.get(index)));
        }
    }

    private record CourseSnapshot(int currentAverage, int remainingEvaluations, int completedEvaluations,
                                  int goalsAtRisk, List<String> remainingAssignments,
                                  List<Integer> studentProgress, List<Integer> groupProgress) {
    }
}