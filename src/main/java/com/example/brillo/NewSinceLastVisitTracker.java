package com.example.brillo;

import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PlageHoraire;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class NewSinceLastVisitTracker {
    private static final int SNAPSHOT_VERSION = 2;
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder()
            .findAndAddModules()
            .build();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale.CANADA_FRENCH);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final Path snapshotFile;

    public NewSinceLastVisitTracker(Path snapshotFile) {
        this.snapshotFile = Objects.requireNonNull(snapshotFile);
    }

    public static Path defaultSnapshotPath(String accountId, String session) {
        String identity = (accountId == null || accountId.isBlank() ? "unknown-account" : accountId)
                + "|" + (session == null ? "" : session);
        String fileName = sha256(identity) + ".json";
        return Path.of(System.getProperty("user.home"), ".study-flow", "history", fileName);
    }

    public TrackingResult update(String accountId, String session, List<Cours> courses,
                                 Map<String, ResultatsCours.Element> resultsByCourse) throws IOException {
        String normalizedSession = session == null ? "" : session;
        String accountKey = sha256(accountId == null || accountId.isBlank() ? "unknown-account" : accountId);
        Snapshot previous = readSnapshot();
        boolean matchingSnapshot = previous != null
                && previous.version() == SNAPSHOT_VERSION
                && Objects.equals(previous.accountKey(), accountKey)
                && Objects.equals(previous.session(), normalizedSession);

        List<Cours> loadedCourses = courses == null ? List.of() : courses;
        if (loadedCourses.isEmpty() && matchingSnapshot) {
            return new TrackingResult(Status.NO_DATA, List.of());
        }

        Snapshot current = createSnapshot(accountKey, normalizedSession, loadedCourses, resultsByCourse,
                matchingSnapshot ? previous : null);
        if (!matchingSnapshot) {
            writeSnapshot(current);
            return new TrackingResult(Status.BASELINE_CREATED, List.of());
        }

        List<Update> updates = compare(previous, current);
        writeSnapshot(current);
        return new TrackingResult(updates.isEmpty() ? Status.NO_CHANGES : Status.UPDATED, updates);
    }

    private Snapshot readSnapshot() {
        if (!Files.isRegularFile(snapshotFile)) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(snapshotFile.toFile(), Snapshot.class);
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    private void writeSnapshot(Snapshot snapshot) throws IOException {
        Path absolutePath = snapshotFile.toAbsolutePath();
        Path parent = absolutePath.getParent();
        Files.createDirectories(parent);
        Path temporaryFile = Files.createTempFile(parent, "history-", ".tmp");
        try {
            OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValue(temporaryFile.toFile(), snapshot);
            try {
                Files.move(temporaryFile, absolutePath, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporaryFile, absolutePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private static Snapshot createSnapshot(String accountKey, String session, List<Cours> courses,
                                           Map<String, ResultatsCours.Element> resultsByCourse,
                                           Snapshot previous) {
        Map<String, CourseSnapshot> courseSnapshots = new LinkedHashMap<>();
        for (Cours course : courses) {
            if (course == null || course.getId() == null || course.getId().isBlank()) {
                continue;
            }

            Map<String, AssessmentSnapshot> assessments = new LinkedHashMap<>();
            for (Evaluation evaluation : course.getEvaluations()) {
                if (evaluation == null) {
                    continue;
                }
                String key = evaluationKey(evaluation);
                assessments.put(key, new AssessmentSnapshot(
                        evaluation.getNom(), evaluation.getDateDebut(), evaluation.getDateFin(),
                        evaluation.getPonderation(), evaluation.isSommativePonderation()));
            }
            Map<String, ScheduleSnapshot> schedules = createSchedules(course.getPlagesHoraires());

            Map<String, GradeSnapshot> grades = new LinkedHashMap<>();
            Double courseAverage = null;
            CourseSnapshot previousCourse = previous == null || previous.courses() == null
                    ? null : previous.courses().get(course.getId());
            if (previousCourse != null) {
                courseAverage = previousCourse.courseAverage();
                if (previousCourse.grades() != null) {
                    grades.putAll(previousCourse.grades());
                }
            }
            boolean resultsLoaded = resultsByCourse != null && resultsByCourse.containsKey(course.getId());
            ResultatsCours.Element results = resultsLoaded ? resultsByCourse.get(course.getId()) : null;
            if (resultsLoaded) {
                grades.clear();
                courseAverage = null;
            }
            if (results != null) {
                if (results.nombreResultatsObtenus() > 0) {
                    courseAverage = normalize(results.moyenneEnPourcentage());
                }
                if (results.resultatsEvaluationsApprenantAbrege() != null) {
                    for (ResultatsCours.ResultatEvaluation result : results.resultatsEvaluationsApprenantAbrege()) {
                        if (result == null || result.idEvaluation() == null || result.idEvaluation().isBlank()) {
                            continue;
                        }
                        Double percentage = value(result.notePourcentage());
                        Double adjustedPercentage = value(result.notePourcentageAjustee());
                        Double weightedValue = value(result.notePonderee());
                        if (percentage == null && adjustedPercentage == null && weightedValue == null) {
                            continue;
                        }
                        grades.put(result.idEvaluation(), new GradeSnapshot(percentage, adjustedPercentage,
                                weightedValue, result.sommativePonderation(), result.formative(),
                                result.noteCalculStatistiqueExclus()));
                    }
                }
            }

            courseSnapshots.put(course.getId(), new CourseSnapshot(course.getNom(), course.getCodeCours(),
                    courseAverage, assessments, grades, schedules));
        }
        return new Snapshot(SNAPSHOT_VERSION, accountKey, session, courseSnapshots);
    }

    private static List<Update> compare(Snapshot previous, Snapshot current) {
        List<Update> updates = new ArrayList<>();
        Map<String, CourseSnapshot> previousCourses = previous.courses() == null ? Map.of() : previous.courses();
        Map<String, CourseSnapshot> currentCourses = current.courses() == null ? Map.of() : current.courses();

        currentCourses.forEach((courseId, course) -> {
            CourseSnapshot oldCourse = previousCourses.get(courseId);
            String courseName = courseName(course);
            if (oldCourse == null) {
                updates.add(new Update(UpdateType.COURSE_ADDED, "Nouveau cours", courseName,
                        "Ce cours a été ajouté à votre session.", null));
            }
            compareAssessments(oldCourse, course, courseName, updates);
            compareGrades(oldCourse, course, courseName, updates);
            compareSchedules(oldCourse, course, courseName, updates);
            if (oldCourse != null && changed(oldCourse.courseAverage(), course.courseAverage())) {
                updates.add(new Update(UpdateType.COURSE_GRADE_CHANGED, "Moyenne du cours mise à jour",
                        courseName, percentageChange(oldCourse.courseAverage(), course.courseAverage()), null));
            }
        });

        previousCourses.forEach((courseId, course) -> {
            if (!currentCourses.containsKey(courseId)) {
                updates.add(new Update(UpdateType.COURSE_REMOVED, "Cours retiré", courseName(course),
                        "Ce cours n’apparaît plus dans votre session.", null));
            }
        });
        return List.copyOf(updates);
    }

    private static void compareAssessments(CourseSnapshot oldCourse, CourseSnapshot course, String courseName,
                                           List<Update> updates) {
        Map<String, AssessmentSnapshot> oldAssessments = oldCourse == null || oldCourse.assessments() == null
                ? Map.of() : oldCourse.assessments();
        Map<String, AssessmentSnapshot> assessments = course.assessments() == null ? Map.of() : course.assessments();
        assessments.forEach((assessmentId, assessment) -> {
            AssessmentSnapshot oldAssessment = oldAssessments.get(assessmentId);
            String name = safeName(assessment.name(), "Évaluation");
            if (oldAssessment == null) {
                updates.add(new Update(UpdateType.NEW_ASSESSMENT, "Nouvelle évaluation", courseName,
                        name + " · " + assessmentDetails(assessment), assessment.dueDate()));
            } else if (datesChanged(oldAssessment, assessment)) {
                updates.add(new Update(UpdateType.ASSESSMENT_DATE_CHANGED, "Date d’évaluation modifiée",
                        courseName, name + " · " + dateChange(oldAssessment, assessment), assessment.dueDate()));
            } else if (!Objects.equals(oldAssessment.name(), assessment.name())
                    || Double.compare(oldAssessment.weight(), assessment.weight()) != 0
                    || oldAssessment.summative() != assessment.summative()) {
                updates.add(new Update(UpdateType.ASSESSMENT_CHANGED, "Évaluation mise à jour", courseName,
                        name + " · " + assessmentDetails(assessment), assessment.dueDate()));
            }
        });

        oldAssessments.forEach((assessmentId, assessment) -> {
            if (!assessments.containsKey(assessmentId)) {
                updates.add(new Update(UpdateType.ASSESSMENT_REMOVED, "Évaluation retirée", courseName,
                        safeName(assessment.name(), "Évaluation") + " n’apparaît plus dans le cours.",
                        assessment.dueDate()));
            }
        });
    }

    private static void compareGrades(CourseSnapshot oldCourse, CourseSnapshot course, String courseName,
                                      List<Update> updates) {
        Map<String, GradeSnapshot> oldGrades = oldCourse == null || oldCourse.grades() == null
                ? Map.of() : oldCourse.grades();
        Map<String, GradeSnapshot> grades = course.grades() == null ? Map.of() : course.grades();
        Map<String, AssessmentSnapshot> assessments = course.assessments() == null ? Map.of() : course.assessments();

        grades.forEach((assessmentId, grade) -> {
            GradeSnapshot oldGrade = oldGrades.get(assessmentId);
            if (oldGrade == null) {
                updates.add(new Update(UpdateType.NEW_GRADE, "Nouvelle note publiée", courseName,
                        gradeDetails(assessments.get(assessmentId), grade), null));
            } else if (!oldGrade.equals(grade)) {
                updates.add(new Update(UpdateType.GRADE_CHANGED, "Note mise à jour", courseName,
                        gradeChange(assessments.get(assessmentId), oldGrade, grade), null));
            }
        });
    }

    private static void compareSchedules(CourseSnapshot oldCourse, CourseSnapshot course, String courseName,
                                         List<Update> updates) {
        Map<String, ScheduleSnapshot> oldSchedules = oldCourse == null || oldCourse.schedules() == null
                ? Map.of() : oldCourse.schedules();
        Map<String, ScheduleSnapshot> schedules = course.schedules() == null ? Map.of() : course.schedules();
        schedules.forEach((scheduleId, schedule) -> {
            ScheduleSnapshot oldSchedule = oldSchedules.get(scheduleId);
            if (oldSchedule == null) {
                updates.add(new Update(UpdateType.SCHEDULE_ADDED, "Horaire ajouté", courseName,
                        scheduleDetails(schedule), null));
            } else if (!oldSchedule.equals(schedule)) {
                updates.add(new Update(UpdateType.SCHEDULE_CHANGED, "Horaire modifié", courseName,
                        scheduleDetails(oldSchedule) + " → " + scheduleDetails(schedule), null));
            }
        });
        oldSchedules.forEach((scheduleId, schedule) -> {
            if (!schedules.containsKey(scheduleId)) {
                updates.add(new Update(UpdateType.SCHEDULE_REMOVED, "Horaire retiré", courseName,
                        scheduleDetails(schedule), null));
            }
        });
    }

    private static Map<String, ScheduleSnapshot> createSchedules(List<PlageHoraire> plagesHoraires) {
        Map<String, ScheduleSnapshot> schedules = new LinkedHashMap<>();
        Map<String, Integer> occurrencesParTypeEtJour = new LinkedHashMap<>();
        if (plagesHoraires == null) {
            return schedules;
        }
        for (PlageHoraire plage : plagesHoraires) {
            if (plage == null) {
                continue;
            }
            String type = safeName(plage.type(), "Horaire");
            String jour = plage.jour() == null ? "jour-inconnu" : plage.jour().name();
            String cleBase = type + "|" + jour;
            int occurrence = occurrencesParTypeEtJour.merge(cleBase, 1, Integer::sum);
            schedules.put(cleBase + "|" + occurrence, new ScheduleSnapshot(type,
                    plage.periodeDebut() == null ? null : plage.periodeDebut().toLocalDateTime(),
                    plage.periodeFin() == null ? null : plage.periodeFin().toLocalDateTime(), jour,
                    plage.heureDebut(), plage.heureFin(),
                    plage.lieu(), plage.local(), plage.adresseComplete()));
        }
        return schedules;
    }

    private static String scheduleDetails(ScheduleSnapshot schedule) {
        StringBuilder details = new StringBuilder(scheduleType(schedule.type()))
                .append(" · ").append(scheduleDay(schedule.day())).append(" ")
                .append(schedule.heureDebut() == null ? "—" : TIME_FORMAT.format(schedule.heureDebut()))
                .append("–").append(schedule.heureFin() == null ? "—" : TIME_FORMAT.format(schedule.heureFin()));
        if (schedule.local() != null && !schedule.local().isBlank()) {
            details.append(" · ").append(schedule.local());
        }
        if (schedule.lieu() != null && !schedule.lieu().isBlank()) {
            details.append(" · ").append(schedule.lieu());
        }
        if (schedule.periodStart() != null || schedule.periodEnd() != null) {
            details.append(" · ")
                    .append(schedule.periodStart() == null ? "—" : formatDate(schedule.periodStart()))
                    .append(" → ")
                    .append(schedule.periodEnd() == null ? "—" : formatDate(schedule.periodEnd()));
        }
        return details.toString();
    }

    private static String scheduleType(String type) {
        if ("CLAS".equalsIgnoreCase(type)) {
            return "Cours";
        }
        if ("LABO".equalsIgnoreCase(type)) {
            return "Laboratoire";
        }
        return type;
    }

    private static String scheduleDay(String day) {
        if (day == null) {
            return "Jour inconnu";
        }
        return switch (day) {
            case "MONDAY" -> "Lundi";
            case "TUESDAY" -> "Mardi";
            case "WEDNESDAY" -> "Mercredi";
            case "THURSDAY" -> "Jeudi";
            case "FRIDAY" -> "Vendredi";
            case "SATURDAY" -> "Samedi";
            case "SUNDAY" -> "Dimanche";
            default -> day;
        };
    }

    private static String gradeDetails(AssessmentSnapshot assessment, GradeSnapshot grade) {
        String name = assessment == null ? "Résultat" : safeName(assessment.name(), "Résultat");
        Double percentage = displayedPercentage(grade);
        return name + (percentage == null ? " · Résultat publié" : " · " + formatPercentage(percentage));
    }

    private static String gradeChange(AssessmentSnapshot assessment, GradeSnapshot oldGrade, GradeSnapshot grade) {
        String name = assessment == null ? "Résultat" : safeName(assessment.name(), "Résultat");
        return name + " · " + formatPercentage(displayedPercentage(oldGrade)) + " → "
                + formatPercentage(displayedPercentage(grade));
    }

    private static String percentageChange(Double oldPercentage, Double percentage) {
        return formatPercentage(oldPercentage) + " → " + formatPercentage(percentage);
    }

    private static String formatPercentage(Double percentage) {
        return percentage == null ? "—" : String.format(Locale.CANADA_FRENCH, "%.2f %%", percentage);
    }

    private static Double displayedPercentage(GradeSnapshot grade) {
        return grade.adjustedPercentage() == null ? grade.percentage() : grade.adjustedPercentage();
    }

    private static String assessmentDetails(AssessmentSnapshot assessment) {
        String dueDate = assessment.dueDate() == null ? "Date non précisée" : formatDate(assessment.dueDate());
        String weight = assessment.weight() > 0
                ? " · Pondération : " + String.format(Locale.CANADA_FRENCH, "%.2f %%", assessment.weight())
                : "";
        return "Échéance : " + dueDate + weight;
    }

    private static String dateChange(AssessmentSnapshot oldAssessment, AssessmentSnapshot assessment) {
        String oldDate = oldAssessment.dueDate() == null ? "non précisée" : formatDate(oldAssessment.dueDate());
        String newDate = assessment.dueDate() == null ? "non précisée" : formatDate(assessment.dueDate());
        StringBuilder detail = new StringBuilder("Échéance : ").append(oldDate).append(" → ").append(newDate);
        if (!Objects.equals(oldAssessment.startDate(), assessment.startDate())) {
            detail.append(" · Début : ")
                    .append(oldAssessment.startDate() == null ? "non précisé" : formatDate(oldAssessment.startDate()))
                    .append(" → ")
                    .append(assessment.startDate() == null ? "non précisé" : formatDate(assessment.startDate()));
        }
        if (Double.compare(oldAssessment.weight(), assessment.weight()) != 0) {
            detail.append(" · Pondération : ")
                    .append(String.format(Locale.CANADA_FRENCH, "%.2f %% → %.2f %%",
                            oldAssessment.weight(), assessment.weight()));
        }
        return detail.toString();
    }

    private static boolean datesChanged(AssessmentSnapshot first, AssessmentSnapshot second) {
        return !Objects.equals(first.startDate(), second.startDate())
                || !Objects.equals(first.dueDate(), second.dueDate());
    }

    private static String formatDate(LocalDateTime date) {
        return DATE_FORMAT.format(date);
    }


    private static String courseName(CourseSnapshot course) {
        return safeName(course.name(), safeName(course.code(), "Cours"));
    }

    private static String safeName(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String evaluationKey(Evaluation evaluation) {
        if (evaluation.getId() != null && !evaluation.getId().isBlank()) {
            return evaluation.getId();
        }
        return safeName(evaluation.getNom(), "evaluation") + "|" + evaluation.getDateEvaluation();
    }

    private static Double value(ResultatsCours.ValeurNote value) {
        return value == null ? null : normalize(value.valeur());
    }

    private static Double normalize(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static boolean changed(Double first, Double second) {
        return first != null && second != null && Double.compare(first, second) != 0;
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    public enum Status {
        BASELINE_CREATED,
        NO_CHANGES,
        UPDATED,
        NO_DATA
    }

    public enum UpdateType {
        COURSE_ADDED,
        COURSE_REMOVED,
        NEW_ASSESSMENT,
        ASSESSMENT_DATE_CHANGED,
        ASSESSMENT_CHANGED,
        ASSESSMENT_REMOVED,
        NEW_GRADE,
        GRADE_CHANGED,
        COURSE_GRADE_CHANGED,
        SCHEDULE_ADDED,
        SCHEDULE_CHANGED,
        SCHEDULE_REMOVED
    }

    public record Update(UpdateType type, String title, String courseName, String details, LocalDateTime date) {
    }

    public record TrackingResult(Status status, List<Update> updates) {
        public TrackingResult {
            updates = List.copyOf(updates);
        }
    }

    public record Snapshot(int version, String accountKey, String session, Map<String, CourseSnapshot> courses) {
    }

    public record CourseSnapshot(String name, String code, Double courseAverage,
                                 Map<String, AssessmentSnapshot> assessments, Map<String, GradeSnapshot> grades,
                                 Map<String, ScheduleSnapshot> schedules) {
    }

    public record AssessmentSnapshot(String name, LocalDateTime startDate, LocalDateTime dueDate,
                                     double weight, boolean summative) {
    }

    public record GradeSnapshot(Double percentage, Double adjustedPercentage, Double weightedValue,
                                boolean summative, boolean formative, boolean excludedFromStatistics) {
    }

    public record ScheduleSnapshot(String type, LocalDateTime periodStart, LocalDateTime periodEnd,
                                   String day, LocalTime heureDebut, LocalTime heureFin,
                                   String lieu, String local, String adresseComplete) {
    }
}