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
import javafx.scene.control.Tooltip;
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
                    List.of(
                            new AssignmentResult("Quiz du chapitre 1", 10, 58, 62, 0),
                            new AssignmentResult("Devoir 1", 15, 74, 70, 33),
                            new AssignmentResult("Examen intra", 25, 82, 75, 67),
                            new AssignmentResult("Devoir 2", 15, 91, 83, 100)
                    )),
            "Biologie", new CourseSnapshot(78, 3, 3, 2, List.of("Compte rendu de laboratoire", "Examen de synthèse", "Quiz final"),
                    List.of(
                            new AssignmentResult("Quiz cellulaire", 10, 63, 64, 0),
                            new AssignmentResult("Rapport de laboratoire 1", 20, 70, 69, 50),
                            new AssignmentResult("Examen intra", 25, 83, 78, 100)
                    )),
            "Histoire", new CourseSnapshot(88, 1, 5, 0, List.of("Dissertation finale"),
                    List.of(
                            new AssignmentResult("Analyse de source", 10, 65, 62, 0),
                            new AssignmentResult("Quiz 1", 10, 71, 67, 25),
                            new AssignmentResult("Examen intra", 25, 78, 71, 50),
                            new AssignmentResult("Travail de recherche", 20, 84, 75, 75),
                            new AssignmentResult("Présentation orale", 15, 90, 83, 100)
                    )),
            "Français", new CourseSnapshot(82, 2, 4, 1, List.of("Analyse littéraire", "Rédaction finale"),
                    List.of(
                            new AssignmentResult("Quiz de lecture", 15, 60, 61, 0),
                            new AssignmentResult("Analyse de texte", 20, 72, 70, 33),
                            new AssignmentResult("Présentation orale", 20, 79, 74, 67),
                            new AssignmentResult("Rédaction 1", 20, 85, 82, 100)
                    )),
            "Anglais", new CourseSnapshot(91, 1, 6, 0, List.of("Présentation orale"),
                    List.of(
                            new AssignmentResult("Quiz de vocabulaire", 10, 72, 65, 0),
                            new AssignmentResult("Compréhension écrite", 10, 77, 69, 20),
                            new AssignmentResult("Rédaction 1", 15, 82, 73, 40),
                            new AssignmentResult("Présentation", 20, 87, 77, 60),
                            new AssignmentResult("Examen oral", 15, 92, 81, 80),
                            new AssignmentResult("Rédaction 2", 15, 98, 85, 100)
                    ))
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
        addDemoPoints(studentGrades, snapshot.completedAssignments(), false);

        XYChart.Series<Number, Number> groupAverage = new XYChart.Series<>();
        groupAverage.setName("Moyenne du groupe");
        addDemoPoints(groupAverage, snapshot.completedAssignments(), true);

        chart.getData().setAll(List.of(studentGrades, groupAverage));
        chartContainer.getChildren().setAll(chart);
    }

    private void addDemoPoints(XYChart.Series<Number, Number> series, List<AssignmentResult> assignments,
                               boolean groupSeries) {
        for (AssignmentResult assignment : assignments) {
            int grade = groupSeries ? assignment.groupAveragePercent() : assignment.gradePercent();
            XYChart.Data<Number, Number> point = new XYChart.Data<>(assignment.sessionProgressPercent(), grade);
            String tooltipText = "Remise : " + assignment.title()
                    + "\nPoids dans la note totale : " + assignment.weightPercent() + " %"
                    + "\nNote reçue : " + assignment.gradePercent() + "%"
                    + (groupSeries ? "\nMoyenne du groupe : " + assignment.groupAveragePercent() + " %" : "");
            point.nodeProperty().addListener((observable, oldNode, newNode) -> {
                if (newNode != null) {
                    Tooltip.install(newNode, new Tooltip(tooltipText));
                }
            });
            if (point.getNode() != null) {
                Tooltip.install(point.getNode(), new Tooltip(tooltipText));
            }
            series.getData().add(point);
        }
    }

    private record CourseSnapshot(int currentAverage, int remainingEvaluations, int completedEvaluations,
                                  int goalsAtRisk, List<String> remainingAssignments,
                                  List<AssignmentResult> completedAssignments) {
    }

    private record AssignmentResult(String title, int weightPercent, int gradePercent,
                                    int groupAveragePercent, int sessionProgressPercent) {
    }
}