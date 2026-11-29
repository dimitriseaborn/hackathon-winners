package com.example.brillo;

import com.example.brillo.domaine.Cours;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class WeeklyCalendarView extends VBox {
    private static final int START_HOUR = 8;
    private static final int END_HOUR = 22;
    private static final int HOURS_PER_DAY = END_HOUR - START_HOUR;
    private static final double MIN_HOUR_HEIGHT = 36.0;
    private static final double EVENT_HEIGHT = 58.0;
    private static final double TIME_AXIS_WIDTH = 54.0;
    private static final DateTimeFormatter DAY_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH);
    private static final DateTimeFormatter WEEK_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy HH:mm", Locale.FRENCH);

    private final List<CalendarEntry> entries;
    private final Label weekLabel = new Label();
    private final HBox dayHeaders = new HBox(8.0);
    private final HBox dayColumns = new HBox(8.0);
    private final DoubleProperty hourHeight = new SimpleDoubleProperty(MIN_HOUR_HEIGHT);
    private LocalDate weekStart = LocalDate.now().with(DayOfWeek.MONDAY);

    public WeeklyCalendarView(List<Cours> courses) {
        entries = courses.stream()
                .flatMap(course -> course.getEvaluations().stream()
                        .filter(evaluation -> evaluation.getDateFin() != null)
                        .map(evaluation -> new CalendarEntry(
                                evaluation.getDateDebut(), evaluation.getDateFin(),
                                evaluation.getNom(), course.getNom())))
                .sorted(Comparator.comparing(CalendarEntry::sortDate))
                .toList();

        setSpacing(16.0);
        setPadding(new Insets(22.0));
        setStyle("-fx-background-color: white; -fx-background-radius: 16px;");
        setMaxHeight(Double.MAX_VALUE);

        Button previousWeekButton = navigationButton("‹", "Semaine précédente");
        previousWeekButton.setOnAction(event -> showWeek(weekStart.minusWeeks(1)));
        Button todayButton = navigationButton("Aujourd'hui", "Revenir à la semaine courante");
        todayButton.setOnAction(event -> showWeek(LocalDate.now().with(DayOfWeek.MONDAY)));
        Button nextWeekButton = navigationButton("›", "Semaine suivante");
        nextWeekButton.setOnAction(event -> showWeek(weekStart.plusWeeks(1)));

        weekLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #17233c;");
        HBox.setHgrow(weekLabel, Priority.ALWAYS);
        HBox toolbar = new HBox(10.0, weekLabel, previousWeekButton, todayButton, nextWeekButton);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        ScrollPane weekScrollPane = new ScrollPane();
        hourHeight.bind(Bindings.createDoubleBinding(
                () -> Math.max(MIN_HOUR_HEIGHT,
                        weekScrollPane.getViewportBounds().getHeight() / HOURS_PER_DAY),
                weekScrollPane.viewportBoundsProperty()));

        Pane timeAxis = createTimeAxis();
        HBox timeline = new HBox(8.0, timeAxis, dayColumns);
        timeline.minHeightProperty().bind(hourHeight.multiply(HOURS_PER_DAY));
        timeline.prefHeightProperty().bind(hourHeight.multiply(HOURS_PER_DAY));
        timeline.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(dayColumns, Priority.ALWAYS);
        weekScrollPane.setContent(timeline);
        weekScrollPane.setFitToWidth(true);
        weekScrollPane.setFitToHeight(true);
        weekScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        weekScrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        weekScrollPane.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(weekScrollPane, Priority.ALWAYS);

        getChildren().setAll(toolbar, dayHeaders, weekScrollPane);
        showWeek(weekStart);
    }

    private void showWeek(LocalDate start) {
        weekStart = start.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        weekLabel.setText("Semaine du " + weekStart.format(WEEK_FORMAT)
                + " au " + weekEnd.format(WEEK_FORMAT));

        dayHeaders.getChildren().clear();
        dayColumns.getChildren().clear();
        Region timeAxisHeader = new Region();
        timeAxisHeader.setMinWidth(TIME_AXIS_WIDTH);
        timeAxisHeader.setPrefWidth(TIME_AXIS_WIDTH);
        timeAxisHeader.setMaxWidth(TIME_AXIS_WIDTH);
        dayHeaders.getChildren().add(timeAxisHeader);

        for (int dayIndex = 0; dayIndex < 7; dayIndex++) {
            LocalDate date = weekStart.plusDays(dayIndex);
            boolean isToday = date.equals(LocalDate.now());
            Label heading = new Label(capitalize(date.format(DAY_FORMAT)));
            heading.setMaxWidth(Double.MAX_VALUE);
            heading.setAlignment(Pos.CENTER);
            heading.setStyle(isToday
                    ? "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: white;"
                    + " -fx-padding: 8px 4px; -fx-background-color: #5363d8; -fx-background-radius: 8px;"
                    : "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #5363d8;"
                    + " -fx-padding: 8px 4px; -fx-background-color: #f8f9fc; -fx-background-radius: 8px;");
            HBox.setHgrow(heading, Priority.ALWAYS);
            dayHeaders.getChildren().add(heading);

            Pane dayColumn = createDayColumn(date);
            HBox.setHgrow(dayColumn, Priority.ALWAYS);
            dayColumns.getChildren().add(dayColumn);
        }
        dayColumns.setMinWidth(0.0);
    }

    private Pane createTimeAxis() {
        Pane timeAxis = new Pane();
        timeAxis.setMinWidth(TIME_AXIS_WIDTH);
        timeAxis.setPrefWidth(TIME_AXIS_WIDTH);
        timeAxis.setMaxWidth(TIME_AXIS_WIDTH);
        timeAxis.minHeightProperty().bind(hourHeight.multiply(HOURS_PER_DAY));
        timeAxis.prefHeightProperty().bind(hourHeight.multiply(HOURS_PER_DAY));
        timeAxis.setMaxHeight(Double.MAX_VALUE);
        for (int hour = START_HOUR; hour <= END_HOUR; hour++) {
            Label hourLabel = new Label(String.format(Locale.ROOT, "%02d:00", hour));
            hourLabel.setAlignment(Pos.TOP_RIGHT);
            hourLabel.setMinWidth(TIME_AXIS_WIDTH);
            hourLabel.setPrefWidth(TIME_AXIS_WIDTH);
            hourLabel.setMaxWidth(TIME_AXIS_WIDTH);
            hourLabel.setMinHeight(16.0);
            hourLabel.setPrefHeight(16.0);
            hourLabel.setMaxHeight(16.0);
            hourLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #8994a8; -fx-padding: 2px 4px 0 0;");
            int hourOfDay = hour;
            double endpointOffset = hour == END_HOUR ? -16.0 : 0.0;
            hourLabel.layoutYProperty().bind(Bindings.createDoubleBinding(
                    () -> hourHeight.get() * (hourOfDay - START_HOUR) + endpointOffset,
                    hourHeight));
            timeAxis.getChildren().add(hourLabel);
        }
        return timeAxis;
    }

    private Pane createDayColumn(LocalDate date) {
        Pane column = new Pane();
        column.setMinWidth(0.0);
        column.setPrefWidth(140.0);
        column.minHeightProperty().bind(hourHeight.multiply(HOURS_PER_DAY));
        column.prefHeightProperty().bind(hourHeight.multiply(HOURS_PER_DAY));
        column.setMaxHeight(Double.MAX_VALUE);
        column.setStyle(date.equals(LocalDate.now())
                ? "-fx-background-color: #f1f3ff;"
                : "-fx-background-color: white;");

        for (int hour = 0; hour <= HOURS_PER_DAY; hour++) {
            Line hourLine = new Line(0.0, 0.0, 0.0, 0.0);
            hourLine.startYProperty().bind(hourHeight.multiply(hour));
            hourLine.endYProperty().bind(hourHeight.multiply(hour));
            hourLine.endXProperty().bind(column.widthProperty());
            hourLine.setStroke(hour == 0 ? javafx.scene.paint.Color.web("#dfe4ee")
                    : javafx.scene.paint.Color.web("#e9edf4"));
            hourLine.setMouseTransparent(true);
            column.getChildren().add(hourLine);
        }

        List<CalendarSegment> dayEntries = entries.stream()
                .map(entry -> createDaySegment(entry, date))
                .filter(segment -> segment != null)
                .sorted(Comparator.comparingDouble(CalendarSegment::topHourOffset))
                .toList();
        List<Double> laneEnds = new java.util.ArrayList<>();
        List<PositionedEntry> positionedEntries = new java.util.ArrayList<>();
        for (CalendarSegment segment : dayEntries) {
            int lane = 0;
            while (lane < laneEnds.size() && laneEnds.get(lane) > segment.topHourOffset()) {
                lane++;
            }
            double segmentEnd = segment.topHourOffset() + segment.heightHours();
            if (lane == laneEnds.size()) {
                laneEnds.add(segmentEnd);
            } else {
                laneEnds.set(lane, segmentEnd);
            }
            positionedEntries.add(new PositionedEntry(segment, lane));
        }

        int laneCount = Math.max(1, laneEnds.size());
        for (PositionedEntry positioned : positionedEntries) {
            CalendarSegment segment = positioned.segment();
            VBox card = createEventCard(segment);
            card.layoutXProperty().bind(column.widthProperty()
                    .multiply((double) positioned.lane() / laneCount).add(4.0));
            card.prefWidthProperty().bind(column.widthProperty().divide(laneCount).subtract(8.0));
            card.minWidthProperty().bind(column.widthProperty().divide(laneCount).subtract(8.0));
            card.layoutYProperty().bind(hourHeight.multiply(segment.topHourOffset()));
            card.minHeightProperty().bind(hourHeight.multiply(segment.heightHours()));
            card.prefHeightProperty().bind(hourHeight.multiply(segment.heightHours()));
            card.maxHeightProperty().bind(hourHeight.multiply(segment.heightHours()));
            column.getChildren().add(card);
        }
        return column;
    }

    private CalendarSegment createDaySegment(CalendarEntry entry, LocalDate date) {
        double minimumHeightHours = EVENT_HEIGHT / MIN_HOUR_HEIGHT;
        if (entry.start() == null) {
            if (!entry.end().toLocalDate().equals(date)) {
                return null;
            }
            double endOffset = entry.end().getHour() + entry.end().getMinute() / 60.0 - START_HOUR;
            double top = Math.max(0.0, Math.min(endOffset - minimumHeightHours / 2.0,
                    HOURS_PER_DAY - minimumHeightHours));
            return new CalendarSegment(entry, top, minimumHeightHours,
                    entry.end().format(TIME_FORMAT));
        }

        LocalDateTime visibleStart = date.atTime(START_HOUR, 0);
        LocalDateTime visibleEnd = date.atTime(END_HOUR, 0);
        if (!entry.start().isBefore(visibleEnd) || !entry.end().isAfter(visibleStart)) {
            return null;
        }

        LocalDateTime segmentStart = entry.start().isBefore(visibleStart) ? visibleStart : entry.start();
        LocalDateTime segmentEnd = entry.end().isAfter(visibleEnd) ? visibleEnd : entry.end();
        double top = Duration.between(visibleStart, segmentStart).toMinutes() / 60.0;
        double duration = Duration.between(segmentStart, segmentEnd).toMinutes() / 60.0;
        double height = Math.max(minimumHeightHours, duration);
        top = Math.min(top, HOURS_PER_DAY - height);
        String timeLabel = segmentStart.format(TIME_FORMAT) + " – " + segmentEnd.format(TIME_FORMAT);
        return new CalendarSegment(entry, top, height, timeLabel);
    }

    private VBox createEventCard(CalendarSegment segment) {
        CalendarEntry entry = segment.entry();
        VBox card = new VBox(2.0);
        card.setPadding(new Insets(5.0));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 7px;"
                + " -fx-border-color: #dce1ff; -fx-border-radius: 7px; -fx-border-width: 1px;");

        Label title = new Label(entry.title() == null || entry.title().isBlank()
                ? "Évaluation sans nom" : entry.title());
        title.setWrapText(true);
        title.setMaxHeight(27.0);
        title.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #29364d;");
        card.getChildren().add(title);

        if (entry.course() != null && !entry.course().isBlank()) {
            Label course = new Label(entry.course());
            course.setMaxWidth(Double.MAX_VALUE);
            course.setStyle("-fx-font-size: 9px; -fx-text-fill: #718096;");
            card.getChildren().add(course);
        }

        Label time = new Label(segment.timeLabel());
        time.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #5363d8;");
        card.getChildren().add(time);
        Tooltip.install(card, new Tooltip(title.getText()
                + (entry.course() == null || entry.course().isBlank() ? "" : "\n" + entry.course())
                + "\n" + (entry.start() == null
                ? "Échéance : " + entry.end().format(DATE_TIME_FORMAT)
                : entry.start().format(DATE_TIME_FORMAT) + " – " + entry.end().format(DATE_TIME_FORMAT))));
        return card;
    }

    private static Button navigationButton(String text, String accessibleText) {
        Button button = new Button(text);
        button.setAccessibleText(accessibleText);
        button.setStyle("-fx-background-color: #eef0ff; -fx-background-radius: 8px; "
                + "-fx-padding: 8px 11px; -fx-text-fill: #5363d8; -fx-font-weight: bold; -fx-cursor: hand;");
        return button;
    }

    private static String capitalize(String value) {
        return value.isEmpty() ? value : value.substring(0, 1).toUpperCase(Locale.FRENCH) + value.substring(1);
    }

    private record CalendarEntry(LocalDateTime start, LocalDateTime end, String title, String course) {
        private LocalDateTime sortDate() {
            return start == null ? end : start;
        }
    }

    private record CalendarSegment(CalendarEntry entry, double topHourOffset, double heightHours,
                                   String timeLabel) {
    }

    private record PositionedEntry(CalendarSegment segment, int lane) {
    }
}