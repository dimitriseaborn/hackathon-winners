package com.example.brillo;

import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.PeriodeDisponibilite;
import com.example.brillo.domaine.PlageHoraire;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class WeeklyCalendarView extends VBox {
    private static final Logger LOGGER = Logger.getLogger(WeeklyCalendarView.class.getName());
    private static final int START_HOUR = 8;
    private static final int END_HOUR = 22;
    private static final int HOURS_PER_DAY = END_HOUR - START_HOUR;
    private static final double MIN_HOUR_HEIGHT = 40.0;
    private static final double EVENT_HEIGHT = 58.0;
    private static final double TIME_AXIS_WIDTH = 54.0;
    private static final DateTimeFormatter DAY_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH);
    private static final DateTimeFormatter WEEK_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy HH:mm", Locale.FRENCH);
    private static final List<CourseColor> COURSE_COLORS = List.of(
            new CourseColor("#edf2ff", "#8ca8ef", "#dfe8ff", "#334b8a"),
            new CourseColor("#e9f8f0", "#87c9a5", "#d7f0e2", "#286b4d"),
            new CourseColor("#fff1e7", "#f3ad7a", "#ffe2ce", "#8a4b20"),
            new CourseColor("#f5edff", "#b69add", "#e9ddfa", "#624583"),
            new CourseColor("#e8f7fb", "#7fc7d6", "#d4f0f5", "#2b6571"),
            new CourseColor("#fff6dc", "#e3c36d", "#fff0bd", "#705819"),
            new CourseColor("#fdebf0", "#e29ab0", "#f8d7e1", "#854258"),
            new CourseColor("#ecf5e8", "#9bc58b", "#dcebd4", "#456a3a"));
    private static final CourseColor NO_EVALUATION_COLOR =
            new CourseColor("#f9dfe2", "#d98790", "#ffe0e4", "#8b3c47");

    private final List<CalendarEntry> entries;
    private final List<PeriodeDisponibilite> disponibilites = new ArrayList<>();
    private final Map<String, CourseColor> courseColors = new LinkedHashMap<>();
    private Map<PeriodeDisponibilite, LibellePlanning> libellesPlanning = Map.of();
    private final Consumer<List<PeriodeDisponibilite>> availabilityListener;
    private boolean deferPlanningRefresh;
    private final Label weekLabel = new Label();
    private final Label availabilityInfo = new Label(
            "Glissez sur le calendrier pour ajouter une disponibilité; glissez sur une plage disponible pour la retirer.");
    private final Label weekSummaryLabel = new Label();
    private final HBox dayHeaders = new HBox(8.0);
    private final HBox dayColumns = new HBox(8.0);
    private final DoubleProperty hourHeight = new SimpleDoubleProperty(MIN_HOUR_HEIGHT);
    private LocalDate weekStart = LocalDate.now().with(DayOfWeek.MONDAY);
    private final List<String> warnings;

    public WeeklyCalendarView(List<Cours> courses) {
        this(courses, List.of(), List.of(), ignored -> {});
    }

    public WeeklyCalendarView(List<Cours> courses, List<String> warnings) {
        this(courses, warnings, List.of(), ignored -> {});
    }

    public WeeklyCalendarView(List<Cours> courses,
                              Consumer<List<PeriodeDisponibilite>> availabilityListener) {
        this(courses, List.of(), List.of(), availabilityListener);
    }

    public WeeklyCalendarView(List<Cours> courses, List<PeriodeDisponibilite> disponibilites,
                              Consumer<List<PeriodeDisponibilite>> availabilityListener) {
        this(courses, List.of(), disponibilites, availabilityListener);
    }

    public WeeklyCalendarView(List<Cours> courses, List<String> warnings,
                              List<PeriodeDisponibilite> disponibilites,
                              Consumer<List<PeriodeDisponibilite>> availabilityListener) {
        this(courses, warnings, disponibilites, availabilityListener, null);
    }

    WeeklyCalendarView(List<Cours> courses, List<String> warnings,
                       List<PeriodeDisponibilite> disponibilites,
                       Consumer<List<PeriodeDisponibilite>> availabilityListener, Runnable exportAction) {
        this.warnings = warnings == null ? List.of() : List.copyOf(warnings);
        this.availabilityListener = availabilityListener == null ? ignored -> {} : availabilityListener;
        this.disponibilites.addAll(disponibilites);
        List<CalendarEntry> calendarEntries = new ArrayList<>();
        for (Cours course : courses) {
            String courseKey = cleCours(course);
            String courseName = nomCours(course);
            courseColors.computeIfAbsent(courseKey,
                    ignored -> COURSE_COLORS.get(courseColors.size() % COURSE_COLORS.size()));
            course.getEvaluations().stream()
                    .filter(evaluation -> evaluation.getDateFin() != null)
                    .map(evaluation -> new CalendarEntry(
                            evaluation.getDateDebut(), evaluation.getDateFin(),
                            evaluation.getNom(), courseKey, courseName, null, false,
                            evaluationLink(course.getId(), evaluation.getId())))
                    .forEach(calendarEntries::add);
            for (PlageHoraire plage : course.getPlagesHoraires()) {
                for (PlageHoraire.Occurrence occurrence : plage.occurrences()) {
                    calendarEntries.add(new CalendarEntry(occurrence.debut(), occurrence.fin(),
                            "Cours", courseKey, courseName, scheduleLocation(plage), true,
                            courseLink(course.getId())));
                }
            }
        }
        entries = calendarEntries.stream()
                .sorted(Comparator.comparing(CalendarEntry::sortDate))
                .toList();
        updateAvailabilityInfo();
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
        weekSummaryLabel.setWrapText(true);
        weekSummaryLabel.setMaxWidth(Double.MAX_VALUE);
        weekSummaryLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #a94442;"
                + " -fx-padding: 8px 10px; -fx-background-color: #fff0f0; -fx-background-radius: 8px;");
        HBox.setHgrow(weekLabel, Priority.ALWAYS);
        HBox toolbar = new HBox(10.0, weekLabel, previousWeekButton, todayButton, nextWeekButton);
        if (exportAction != null) {
            Button exportButton = navigationButton("Exporter", "Exporter le calendrier au format iCalendar");
            exportButton.setOnAction(event -> exportAction.run());
            toolbar.getChildren().add(exportButton);
        }
        toolbar.setAlignment(Pos.CENTER_LEFT);
        availabilityInfo.setStyle("-fx-font-size: 11px; -fx-text-fill: #718096;");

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

        getChildren().setAll(toolbar, weekSummaryLabel, availabilityInfo, dayHeaders, weekScrollPane);
        showWeek(weekStart);
    }

    private void showWeek(LocalDate start) {
        weekStart = start.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        weekLabel.setText("Semaine du " + weekStart.format(WEEK_FORMAT)
                + " au " + weekEnd.format(WEEK_FORMAT));
        updateWeekSummary();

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

    private void updateWeekSummary() {
        List<String> scheduleWarnings = warnings.stream()
                .filter(warning -> warning.toLowerCase(Locale.ROOT).contains("horaire"))
                .limit(3)
                .toList();
        String summary = String.join(" ", scheduleWarnings);
        if (!scheduleWarnings.isEmpty()) {
            if (warnings.stream().filter(warning -> warning.toLowerCase(Locale.ROOT).contains("horaire")).count()
                    > scheduleWarnings.size()) {
                summary += " D'autres avertissements sont disponibles dans les journaux.";
            }
        }
        weekSummaryLabel.setText(summary);
        weekSummaryLabel.setVisible(!summary.isBlank());
        weekSummaryLabel.setManaged(!summary.isBlank());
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
        column.setPickOnBounds(true);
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

            if (hour < HOURS_PER_DAY) {
                Line halfHourLine = new Line(0.0, 0.0, 0.0, 0.0);
                halfHourLine.startYProperty().bind(hourHeight.multiply(hour + 0.5));
                halfHourLine.endYProperty().bind(hourHeight.multiply(hour + 0.5));
                halfHourLine.endXProperty().bind(column.widthProperty());
                halfHourLine.setStroke(Color.web("#e9edf4"));
                halfHourLine.setStrokeWidth(1.0);
                halfHourLine.getStrokeDashArray().setAll(2.0, 4.0);
                halfHourLine.setMouseTransparent(true);
                column.getChildren().add(halfHourLine);
            }
        }

        List<VBox> libellesPlanifies = new ArrayList<>();
        for (PeriodeDisponibilite periode : disponibilites) {
            if (periode.debut().toLocalDate().equals(date)) {
                Rectangle selection = createAvailabilityRectangle(column, periode.debut(), periode.fin());
                selection.setFill(Color.TRANSPARENT);
                selection.setStroke(Color.TRANSPARENT);
                Tooltip.install(selection, new Tooltip("Disponible : "
                        + periode.debut().format(TIME_FORMAT) + " – " + periode.fin().format(TIME_FORMAT)));
                column.getChildren().add(selection);
                LibellePlanning texte = libellesPlanning.get(periode);
                if (texte != null) {
                    if (texte.minutesPlanifiees() > 0) {
                        VBox travail = createPlannedWorkContent(texte);
                        positionPlanningBubble(travail, selection, 0, texte.minutesPlanifiees());
                        libellesPlanifies.add(travail);
                    }
                    int minutesSansEvaluation = texte.minutesSansEvaluation();
                    if (minutesSansEvaluation > 0) {
                        VBox indisponible = createNoEvaluationBubble();
                        positionPlanningBubble(indisponible, selection,
                                texte.minutesPlanifiees(), minutesSansEvaluation);
                        libellesPlanifies.add(indisponible);
                    }
                }
            }
        }

        List<CalendarSegment> dayEntries = entries.stream()
                .map(entry -> createDaySegment(entry, date))
                .filter(segment -> segment != null)
                .sorted(Comparator.comparingDouble(CalendarSegment::topHourOffset))
                .toList();
        List<Double> laneEnds = new java.util.ArrayList<>();
        List<PositionedEntry> positionedEntries = new java.util.ArrayList<>();
        int groupStart = 0;
        double groupEnd = -1.0;
        for (CalendarSegment segment : dayEntries) {
            if (!laneEnds.isEmpty() && segment.topHourOffset() >= groupEnd) {
                appliquerNombreDeVoies(positionedEntries, groupStart, laneEnds.size());
                groupStart = positionedEntries.size();
                laneEnds.clear();
                groupEnd = -1.0;
            }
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
            positionedEntries.add(new PositionedEntry(segment, lane, 0));
            groupEnd = Math.max(groupEnd, segmentEnd);
        }

        if (!laneEnds.isEmpty()) {
            appliquerNombreDeVoies(positionedEntries, groupStart, laneEnds.size());
        }
        for (PositionedEntry positioned : positionedEntries) {
            CalendarSegment segment = positioned.segment();
            VBox card = createEventCard(segment);
            URI link = segment.entry().link();
            card.setMouseTransparent(link == null);
            if (link != null) {
                card.setCursor(Cursor.HAND);
                card.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
                    if (event.getButton() == MouseButton.PRIMARY) {
                        event.consume();
                    }
                });
                card.setOnMouseClicked(event -> {
                    if (event.getButton() == MouseButton.PRIMARY) {
                        event.consume();
                        openInBrowser(link);
                    }
                });
            }
            card.layoutXProperty().bind(column.widthProperty()
                    .multiply((double) positioned.lane() / positioned.laneCount()).add(4.0));
            card.prefWidthProperty().bind(column.widthProperty().divide(positioned.laneCount()).subtract(8.0));
            card.minWidthProperty().bind(column.widthProperty().divide(positioned.laneCount()).subtract(8.0));
            card.layoutYProperty().bind(hourHeight.multiply(segment.topHourOffset()));
            card.minHeightProperty().bind(hourHeight.multiply(segment.heightHours()));
            card.prefHeightProperty().bind(hourHeight.multiply(segment.heightHours()));
            card.maxHeightProperty().bind(hourHeight.multiply(segment.heightHours()));
            column.getChildren().add(card);
        }
        column.getChildren().addAll(libellesPlanifies);
        installSelectionHandlers(column, date);
        return column;
    }

    private static void appliquerNombreDeVoies(List<PositionedEntry> entries, int groupStart, int laneCount) {
        for (int index = groupStart; index < entries.size(); index++) {
            PositionedEntry entry = entries.get(index);
            entries.set(index, new PositionedEntry(entry.segment(), entry.lane(), laneCount));
        }
    }

    private void installSelectionHandlers(Pane column, LocalDate date) {
        int[] anchorSlot = {-1};
        int[] endSlot = {-1};
        boolean[] removing = {false};
        Rectangle[] preview = {null};
        column.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            anchorSlot[0] = slotAt(event, column);
            endSlot[0] = anchorSlot[0] + 1;
            removing[0] = isSelected(date, anchorSlot[0]);
            preview[0] = new Rectangle();
            preview[0].setMouseTransparent(true);
            preview[0].setFill(removing[0] ? Color.web("#ef7777", 0.2) : Color.web("#a9d2ff", 0.62));
            preview[0].setStroke(removing[0] ? Color.web("#d94f4f") : Color.web("#6aa8e8"));
            preview[0].setStrokeWidth(2.5);
            preview[0].setArcWidth(16.0);
            preview[0].setArcHeight(16.0);
            column.getChildren().add(preview[0]);
            updateSelectionPreview(column, preview[0], anchorSlot[0], endSlot[0]);
            event.consume();
        });
        column.addEventHandler(MouseEvent.MOUSE_DRAGGED, event -> {
            if (anchorSlot[0] < 0 || preview[0] == null) {
                return;
            }
            int currentSlot = slotAt(event, column);
            endSlot[0] = Math.max(anchorSlot[0], currentSlot) + 1;
            int startSlot = Math.min(anchorSlot[0], currentSlot);
            updateSelectionPreview(column, preview[0], startSlot, endSlot[0]);
            event.consume();
        });
        column.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> {
            if (anchorSlot[0] < 0) {
                return;
            }
            int currentSlot = slotAt(event, column);
            int startSlot = Math.min(anchorSlot[0], currentSlot);
            int finishSlot = Math.max(anchorSlot[0], currentSlot) + 1;
            LocalDateTime start = date.atTime(START_HOUR, 0).plusMinutes(startSlot * 15L);
            LocalDateTime finish = date.atTime(START_HOUR, 0).plusMinutes(finishSlot * 15L);
            if (removing[0]) {
                removeAvailability(start, finish);
            } else {
                addAvailability(start, finish);
            }
            anchorSlot[0] = -1;
            deferPlanningRefresh = true;
            try {
                availabilityListener.accept(List.copyOf(disponibilites));
            } finally {
                deferPlanningRefresh = false;
                showWeek(weekStart);
            }
            event.consume();
        });
    }

    private int slotAt(MouseEvent event, Pane column) {
        double y = column.sceneToLocal(event.getSceneX(), event.getSceneY()).getY();
        double minutesFromStart = Math.max(0.0,
                Math.min(HOURS_PER_DAY * 60.0 - 0.01, y / hourHeight.get() * 60.0));
        return (int) (minutesFromStart / 15.0);
    }

    private void updateSelectionPreview(Pane column, Rectangle preview, int startSlot, int endSlot) {
        double slotHeight = hourHeight.get() / 4.0;
        preview.setX(2.0);
        preview.setY(startSlot * slotHeight);
        preview.setWidth(Math.max(0.0, column.getWidth() - 4.0));
        preview.setHeight(Math.max(slotHeight, (endSlot - startSlot) * slotHeight));
    }

    private Rectangle createAvailabilityRectangle(Pane column, LocalDateTime start, LocalDateTime end) {
        Rectangle rectangle = new Rectangle();
        double startOffset = Duration.between(start.toLocalDate().atTime(START_HOUR, 0), start).toMinutes() / 60.0;
        double duration = Duration.between(start, end).toMinutes() / 60.0;
        rectangle.layoutYProperty().bind(hourHeight.multiply(startOffset));
        rectangle.heightProperty().bind(hourHeight.multiply(duration));
        rectangle.widthProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(0.0, column.getWidth() - 4.0), column.widthProperty()));
        rectangle.setX(2.0);
        rectangle.setMouseTransparent(true);
        rectangle.setArcWidth(16.0);
        rectangle.setArcHeight(16.0);
        return rectangle;
    }

    private void positionPlanningBubble(VBox bubble, Rectangle selection, int minutesOffset, int minutes) {
        bubble.setLayoutX(4.0);
        bubble.layoutYProperty().bind(selection.layoutYProperty()
                .add(hourHeight.multiply(minutesOffset / 60.0)));
        bubble.prefWidthProperty().bind(Bindings.max(0.0, selection.widthProperty().subtract(8.0)));
        bubble.minHeightProperty().bind(hourHeight.multiply(minutes / 60.0));
        bubble.prefHeightProperty().bind(hourHeight.multiply(minutes / 60.0));
        bubble.maxHeightProperty().bind(hourHeight.multiply(minutes / 60.0));
    }

    private VBox createPlannedWorkContent(LibellePlanning planning) {
        VBox content = new VBox(6.0);
        content.setMouseTransparent(true);
        content.setMinWidth(0.0);
        content.setMinHeight(0.0);
        content.setPadding(new Insets(1.0));

        for (LibelleCours cours : planning.cours()) {
            CourseColor color = courseColors.getOrDefault(cours.cle(), COURSE_COLORS.getFirst());
            VBox courseWork = new VBox(3.0);
            courseWork.setMinWidth(0.0);
            courseWork.setMinHeight(0.0);
            courseWork.setMaxHeight(Double.MAX_VALUE);
            courseWork.setFillWidth(true);
            courseWork.setPadding(new Insets(1.0, 4.0, 1.0, 4.0));
            courseWork.setStyle(studySessionCardStyle(color));
            VBox.setVgrow(courseWork, Priority.ALWAYS);

            Label courseName = createCourseNameLabel(cours.nom(), color);
            courseWork.getChildren().add(courseName);

            for (LibelleRemise remise : cours.remises()) {
                Label assignment = new Label(remise.nom() + " · " + remise.duree());
                assignment.setWrapText(true);
                assignment.setTextOverrun(OverrunStyle.CLIP);
                assignment.setMinHeight(0.0);
                assignment.setMaxWidth(Double.MAX_VALUE);
                assignment.setStyle("-fx-font-size: 9px; -fx-text-fill: " + color.text() + ";");
                courseWork.getChildren().add(assignment);
            }
            content.getChildren().add(courseWork);
        }
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(content.widthProperty());
        clip.heightProperty().bind(content.heightProperty());
        content.setClip(clip);
        Tooltip.install(content, new Tooltip(planning.detail()));
        return content;
    }

    private VBox createNoEvaluationBubble() {
        VBox bubble = new VBox();
        bubble.setMouseTransparent(true);
        bubble.setAlignment(Pos.CENTER);
        bubble.setPadding(new Insets(3.0, 5.0, 3.0, 5.0));
        bubble.setStyle(courseCardStyle(NO_EVALUATION_COLOR) + " -fx-border-width: 3px;");

        Label message = new Label("Pas d'évaluation configurée");
        message.setAlignment(Pos.CENTER);
        message.setWrapText(true);
        message.setTextOverrun(OverrunStyle.CLIP);
        message.setMinHeight(0.0);
        message.setMaxWidth(Double.MAX_VALUE);
        message.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: "
                + NO_EVALUATION_COLOR.text() + ";");
        bubble.getChildren().add(message);
        Tooltip.install(bubble, new Tooltip(message.getText()));
        return bubble;
    }

    private static Label createCourseNameLabel(String name, CourseColor color) {
        return createCourseNameLabel(name, color, color.text());
    }

    private static Label createCourseNameLabel(String name, CourseColor color, String textColor) {
        Label courseName = new Label(name);
        courseName.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: "
                + textColor + ";");
        courseName.setWrapText(true);
        courseName.setTextOverrun(OverrunStyle.CLIP);
        courseName.setMinWidth(0.0);
        courseName.setMinHeight(0.0);
        courseName.setMaxWidth(Double.MAX_VALUE);
        return courseName;
    }

    private static String courseCardStyle(CourseColor color) {
        return "-fx-background-color: " + color.background() + "; -fx-background-radius: 8px;"
                + " -fx-border-color: " + color.border() + "; -fx-border-radius: 8px; -fx-border-width: 1.5px;";
    }

    private static String studySessionCardStyle(CourseColor color) {
        return "-fx-background-color: " + color.pillBackground() + "; -fx-background-radius: 8px;"
                + " -fx-border-color: " + color.border() + "; -fx-border-radius: 8px; -fx-border-width: 4px;";
    }

    private static Canvas createHatchedBackground(VBox card, CourseColor color) {
        Canvas background = new Canvas();
        background.setManaged(false);
        background.setMouseTransparent(true);
        background.setLayoutX(1.5);
        background.setLayoutY(1.5);
        background.widthProperty().bind(Bindings.max(0.0, card.widthProperty().subtract(3.0)));
        background.heightProperty().bind(Bindings.max(0.0, card.heightProperty().subtract(3.0)));
        Runnable redraw = () -> drawHatchedBackground(background, color);
        background.widthProperty().addListener((observable, oldValue, newValue) -> redraw.run());
        background.heightProperty().addListener((observable, oldValue, newValue) -> redraw.run());
        redraw.run();
        return background;
    }

    private static void drawHatchedBackground(Canvas canvas, CourseColor color) {
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        if (width <= 0.0 || height <= 0.0) {
            return;
        }

        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.clearRect(0.0, 0.0, width, height);
        graphics.save();
        double radius = Math.min(7.0, Math.min(width, height) / 2.0);
        graphics.beginPath();
        graphics.moveTo(radius, 0.0);
        graphics.lineTo(width - radius, 0.0);
        graphics.arcTo(width, 0.0, width, radius, radius);
        graphics.lineTo(width, height - radius);
        graphics.arcTo(width, height, width - radius, height, radius);
        graphics.lineTo(radius, height);
        graphics.arcTo(0.0, height, 0.0, height - radius, radius);
        graphics.lineTo(0.0, radius);
        graphics.arcTo(0.0, 0.0, radius, 0.0, radius);
        graphics.closePath();
        graphics.clip();
        graphics.setFill(Color.web(color.background()));
        graphics.fillRect(0.0, 0.0, width, height);
        graphics.setStroke(Color.web(color.border()).deriveColor(0.0, 1.0, 1.0, 0.4));
        graphics.setLineWidth(1.0);
        for (double start = -height; start < width; start += 9.0) {
            graphics.strokeLine(start, height, start + height, 0.0);
        }
        graphics.restore();
    }

    private static String courseMeetingCardStyle(CourseColor color) {
        return "-fx-background-color: " + color.background() + "; -fx-background-radius: 8px;"
                + " -fx-border-color: " + color.border() + "; -fx-border-radius: 8px; -fx-border-width: 1.5px;";
    }

    List<PeriodeDisponibilite> getDisponibilites() {
        return List.copyOf(disponibilites);
    }

    void afficherLibellesPlanning(Map<PeriodeDisponibilite, LibellePlanning> libelles) {
        libellesPlanning = Map.copyOf(libelles);
        if (!deferPlanningRefresh) {
            showWeek(weekStart);
        }
    }

    record LibelleRemise(String nom, String duree) {}

    record LibelleCours(String cle, String nom, List<LibelleRemise> remises) {
        LibelleCours {
            remises = List.copyOf(remises);
        }
    }

    record LibellePlanning(List<LibelleCours> cours, String detail,
                           int minutesPlanifiees, int minutesDisponibles) {
        LibellePlanning {
            cours = List.copyOf(cours);
        }

        int minutesSansEvaluation() {
            return Math.max(0, minutesDisponibles - minutesPlanifiees);
        }
    }

    private boolean isSelected(LocalDate date, int slot) {
        LocalDateTime time = date.atTime(START_HOUR, 0).plusMinutes(slot * 15L);
        return disponibilites.stream().anyMatch(periode -> !time.isBefore(periode.debut())
                && time.isBefore(periode.fin()));
    }

    private void addAvailability(LocalDateTime start, LocalDateTime end) {
        disponibilites.add(new PeriodeDisponibilite(start, end));
        disponibilites.sort(Comparator.comparing(PeriodeDisponibilite::debut));
        List<PeriodeDisponibilite> merged = new ArrayList<>();
        for (PeriodeDisponibilite periode : disponibilites) {
            if (!merged.isEmpty() && !periode.debut().isAfter(merged.getLast().fin())) {
                PeriodeDisponibilite previous = merged.removeLast();
                merged.add(new PeriodeDisponibilite(previous.debut(),
                        periode.fin().isAfter(previous.fin()) ? periode.fin() : previous.fin()));
            } else {
                merged.add(periode);
            }
        }
        disponibilites.clear();
        disponibilites.addAll(merged);
        updateAvailabilityInfo();
    }

    private void removeAvailability(LocalDateTime start, LocalDateTime end) {
        List<PeriodeDisponibilite> remaining = new ArrayList<>();
        for (PeriodeDisponibilite periode : disponibilites) {
            if (!periode.debut().isBefore(end) || !periode.fin().isAfter(start)) {
                remaining.add(periode);
                continue;
            }
            if (periode.debut().isBefore(start)) {
                remaining.add(new PeriodeDisponibilite(periode.debut(), start));
            }
            if (periode.fin().isAfter(end)) {
                remaining.add(new PeriodeDisponibilite(end, periode.fin()));
            }
        }
        disponibilites.clear();
        disponibilites.addAll(remaining);
        updateAvailabilityInfo();
    }

    private void updateAvailabilityInfo() {
        int totalMinutes = disponibilites.stream().mapToInt(PeriodeDisponibilite::getDureeMinutes).sum();
        int hours = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        String available = hours + " h" + (minutes == 0 ? "" : " " + minutes + " min");
        availabilityInfo.setText(disponibilites.isEmpty()
                ? "Glissez sur le calendrier pour ajouter une disponibilité; glissez sur une plage disponible pour la retirer."
                : available + " disponibles");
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
        CourseColor color = courseColors.getOrDefault(entry.courseKey(), COURSE_COLORS.getFirst());
        VBox card = new VBox(2.0);
        card.setPadding(new Insets(5.0));
        card.setStyle(entry.courseMeeting() ? courseMeetingCardStyle(color) : courseCardStyle(color));
        if (entry.courseMeeting()) {
            card.getChildren().add(createHatchedBackground(card, color));
        }

        String textColor = entry.courseMeeting() ? "#17233c" : color.text();
        Label course = createCourseNameLabel(entry.course() == null || entry.course().isBlank()
                ? "Cours sans nom" : entry.course(), color, textColor);
        card.getChildren().add(course);

        Label title = new Label(entry.title() == null || entry.title().isBlank()
                ? "Évaluation sans nom" : entry.title());
        title.setWrapText(true);
        title.setMaxHeight(27.0);
        title.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: "
                + (entry.courseMeeting() ? textColor : "#29364d") + ";");
        card.getChildren().add(title);

        Label time = new Label(segment.timeLabel());
        time.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: " + textColor + ";");
        card.getChildren().add(time);
        Tooltip.install(card, new Tooltip(title.getText()
                + (entry.course() == null || entry.course().isBlank() ? "" : "\n" + entry.course())
                + (entry.detail() == null || entry.detail().isBlank() ? "" : "\n" + entry.detail())
                + "\n" + (entry.start() == null
                ? "Échéance : " + entry.end().format(DATE_TIME_FORMAT)
                : entry.start().format(DATE_TIME_FORMAT) + " – " + entry.end().format(DATE_TIME_FORMAT))));
        return card;
    }

    private static String scheduleLocation(PlageHoraire plage) {
        List<String> details = new ArrayList<>();
        if (plage.lieu() != null && !plage.lieu().isBlank()) {
            details.add(plage.lieu());
        }
        if (plage.local() != null && !plage.local().isBlank()) {
            details.add("Local " + plage.local());
        }
        if (plage.adresseComplete() != null && !plage.adresseComplete().isBlank()) {
            details.add(plage.adresseComplete());
        }
        return String.join(" — ", details);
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

    static String cleCours(Cours course) {
        if (course.getId() != null && !course.getId().isBlank()) {
            return course.getId();
        }
        if (course.getCodeCours() != null && !course.getCodeCours().isBlank()) {
            return course.getCodeCours();
        }
        return nomCours(course);
    }

    static String nomCours(Cours course) {
        if (course.getNom() != null && !course.getNom().isBlank()) {
            return course.getNom().trim();
        }
        if (course.getCodeCours() != null && !course.getCodeCours().isBlank()) {
            return course.getCodeCours().trim();
        }
        return "Cours sans nom";
    }

    static URI courseLink(String siteId) {
        if (siteId == null || siteId.isBlank()) {
            return null;
        }
        return URI.create("https://www.brioeducation.ca/sites/" + siteId + "/modules/");
    }

    static URI evaluationLink(String siteId, String examId) {
        if (siteId == null || siteId.isBlank() || examId == null || examId.isBlank()) {
            return null;
        }
        return URI.create("https://www.brioeducation.ca/sites/" + siteId
                + "/evaluations/" + examId + "/a-propos");
    }

    private static void openInBrowser(URI link) {
        openInBrowserAsync(link, WeeklyCalendarView::browseInDefaultBrowser)
                .exceptionally(exception -> {
                    LOGGER.log(Level.WARNING, "Unable to open Brio link in the default browser: " + link,
                            exception);
                    return null;
                });
    }

    static CompletableFuture<Void> openInBrowserAsync(URI link, Consumer<URI> browserOpener) {
        return CompletableFuture.runAsync(() -> browserOpener.accept(link));
    }

    private static void browseInDefaultBrowser(URI link) {
        if (!Desktop.isDesktopSupported()) {
            return;
        }
        Desktop desktop = Desktop.getDesktop();
        if (!desktop.isSupported(Desktop.Action.BROWSE)) {
            return;
        }
        try {
            desktop.browse(link);
        } catch (IOException | UnsupportedOperationException exception) {
            LOGGER.log(Level.WARNING, "Unable to open Brio link in the default browser: " + link, exception);
        }
    }

    private record CourseColor(String background, String border, String pillBackground, String text) {}

    private record CalendarEntry(LocalDateTime start, LocalDateTime end, String title, String courseKey,
                                 String course, String detail, boolean courseMeeting, URI link) {
        private LocalDateTime sortDate() {
            return start == null ? end : start;
        }
    }

    private record CalendarSegment(CalendarEntry entry, double topHourOffset, double heightHours,
                                   String timeLabel) {
    }

    private record PositionedEntry(CalendarSegment segment, int lane, int laneCount) {
    }
}
