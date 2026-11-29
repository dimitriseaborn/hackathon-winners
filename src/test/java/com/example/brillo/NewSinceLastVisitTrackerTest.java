package com.example.brillo;

import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PlageHoraire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NewSinceLastVisitTrackerTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void initializesBaselineAndPersistsItAcrossTrackerInstances() throws Exception {
        Path snapshotFile = temporaryDirectory.resolve("history.json");
        NewSinceLastVisitTracker tracker = new NewSinceLastVisitTracker(snapshotFile);

        var firstRun = tracker.update("account", "A26", List.of(course("2026-12-10T14:00:00")), Map.of());

        assertEquals(NewSinceLastVisitTracker.Status.BASELINE_CREATED, firstRun.status());
        assertTrue(firstRun.updates().isEmpty());
        assertTrue(java.nio.file.Files.exists(snapshotFile));

        var nextRun = new NewSinceLastVisitTracker(snapshotFile)
                .update("account", "A26", List.of(course("2026-12-10T14:00:00")), Map.of());

        assertEquals(NewSinceLastVisitTracker.Status.NO_CHANGES, nextRun.status());
        assertTrue(nextRun.updates().isEmpty());
    }

    @Test
    void reportsNewAssessmentsAndChangedDates() throws Exception {
        NewSinceLastVisitTracker tracker = new NewSinceLastVisitTracker(temporaryDirectory.resolve("history.json"));
        tracker.update("account", "A26", List.of(course("2026-12-10T14:00:00")), Map.of());

        Cours changedCourse = course("2026-12-12T14:00:00");
        changedCourse.ajouterRemise(new Evaluation("exam-final", "Examen final",
                LocalDateTime.parse("2026-12-15T13:30:00"), 35.0));
        var result = tracker.update("account", "A26", List.of(changedCourse), Map.of());

        assertEquals(2, result.updates().size());
        assertTrue(result.updates().stream().anyMatch(update ->
                update.type() == NewSinceLastVisitTracker.UpdateType.ASSESSMENT_DATE_CHANGED));
        assertTrue(result.updates().stream().anyMatch(update ->
                update.type() == NewSinceLastVisitTracker.UpdateType.NEW_ASSESSMENT));
    }

    @Test
    void reportsNewAndChangedPublishedGrades() throws Exception {
        NewSinceLastVisitTracker tracker = new NewSinceLastVisitTracker(temporaryDirectory.resolve("history.json"));
        Cours course = course("2026-12-10T14:00:00");
        course.ajouterRemise(new Evaluation("exam-final", "Final exam",
                LocalDateTime.parse("2026-12-15T13:30:00"), 35.0));
        tracker.update("account", "A26", List.of(course), Map.of(course.getId(), results(1, 72.5)));

        var published = tracker.update("account", "A26", List.of(course), Map.of(course.getId(), results(2, 78.0)));

        assertTrue(published.updates().stream().anyMatch(update ->
                update.type() == NewSinceLastVisitTracker.UpdateType.NEW_GRADE));
        assertTrue(published.updates().stream().anyMatch(update ->
                update.type() == NewSinceLastVisitTracker.UpdateType.COURSE_GRADE_CHANGED));

        var changed = tracker.update("account", "A26", List.of(course), Map.of(course.getId(), results(2, 80.0)));
        assertTrue(changed.updates().stream().anyMatch(update ->
                update.type() == NewSinceLastVisitTracker.UpdateType.GRADE_CHANGED));
    }

    @Test
    void doesNotReplaceSavedBaselineWhenNoCoursesWereLoaded() throws Exception {
        NewSinceLastVisitTracker tracker = new NewSinceLastVisitTracker(temporaryDirectory.resolve("history.json"));
        tracker.update("account", "A26", List.of(course("2026-12-10T14:00:00")), Map.of());

        var emptyRun = tracker.update("account", "A26", List.of(), Map.of());
        assertEquals(NewSinceLastVisitTracker.Status.NO_DATA, emptyRun.status());
        assertTrue(emptyRun.updates().isEmpty());

        var recoveredRun = tracker.update("account", "A26", List.of(course("2026-12-12T14:00:00")), Map.of());
        assertTrue(recoveredRun.updates().stream().anyMatch(update ->
                update.type() == NewSinceLastVisitTracker.UpdateType.ASSESSMENT_DATE_CHANGED));
    }

    @Test
    void reportsChangedClassSchedules() throws Exception {
        NewSinceLastVisitTracker tracker = new NewSinceLastVisitTracker(temporaryDirectory.resolve("history.json"));
        Cours course = course("2026-12-10T14:00:00");
        course.ajouterPlagesHoraires(List.of(schedule(LocalTime.of(15, 30))));
        tracker.update("account", "A26", List.of(course), Map.of());

        Cours changedCourse = course("2026-12-10T14:00:00");
        changedCourse.ajouterPlagesHoraires(List.of(schedule(LocalTime.of(16, 0))));
        var result = tracker.update("account", "A26", List.of(changedCourse), Map.of());

        assertTrue(result.updates().stream().anyMatch(update ->
                update.type() == NewSinceLastVisitTracker.UpdateType.SCHEDULE_CHANGED));
    }

    @Test
    void doesNotReportUnchangedClassSchedulesOnSubsequentRuns() throws Exception {
        Path snapshotFile = temporaryDirectory.resolve("history.json");
        Cours course = course("2026-12-10T14:00:00");
        course.ajouterPlagesHoraires(List.of(schedule(LocalTime.of(15, 30))));
        new NewSinceLastVisitTracker(snapshotFile).update("account", "A26", List.of(course), Map.of());

        var result = new NewSinceLastVisitTracker(snapshotFile)
                .update("account", "A26", List.of(course), Map.of());

        assertTrue(result.updates().isEmpty(), result.updates().toString());
        assertEquals(NewSinceLastVisitTracker.Status.NO_CHANGES, result.status());
    }

    private static Cours course(String dueDate) {
        Cours course = new Cours("course-1", "Algorithms", "CS-101", 0, 0);
        course.ajouterRemise(new Evaluation("assignment-1", "Assignment 1",
                LocalDateTime.parse(dueDate), 20.0));
        return course;
    }

    private static ResultatsCours.Element results(int count, double percentage) {
        List<ResultatsCours.ResultatEvaluation> evaluations = new java.util.ArrayList<>();
        evaluations.add(result("assignment-1", percentage));
        if (count > 1) {
            evaluations.add(result("exam-final", 65.0));
        }
        return new ResultatsCours.Element("user-1", count, 0,
                new ResultatsCours.ValeurNote(percentage), new ResultatsCours.ValeurNote(100.0),
                evaluations);
    }

    private static ResultatsCours.ResultatEvaluation result(String id, double percentage) {
        return new ResultatsCours.ResultatEvaluation(id, null, true, false,
                new ResultatsCours.ValeurNote(percentage), null,
                new ResultatsCours.ValeurNote(20), false);
    }

    private static PlageHoraire schedule(LocalTime startTime) {
        return new PlageHoraire("CLAS", OffsetDateTime.parse("2026-08-31T15:30:00-04:00"),
                OffsetDateTime.parse("2026-12-11T18:20:00-05:00"), DayOfWeek.THURSDAY,
                startTime, LocalTime.of(18, 20), "Alexandre-Vachon", "VCH-3880", "Québec");
    }
}