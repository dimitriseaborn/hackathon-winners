package com.example.brillo;

import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.CreneauEtude;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PlageHoraire;
import com.example.brillo.domaine.SeanceEtude;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class IcsCalendarExporter {
    private static final DateTimeFormatter LOCAL_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private static final DateTimeFormatter DATE_TIME_FORMAT = new DateTimeFormatterBuilder()
            .appendPattern("yyyyMMdd'T'HHmmss'Z'")
            .toFormatter()
            .withZone(ZoneOffset.UTC);

    private IcsCalendarExporter() {
    }

    public static String generate(List<Cours> cours) {
        return generate(cours, Map.of());
    }

    public static String generate(List<Cours> cours, Map<CreneauEtude, List<SeanceEtude>> studySessions) {
        StringBuilder calendar = new StringBuilder();
        appendLine(calendar, "BEGIN:VCALENDAR");
        appendLine(calendar, "VERSION:2.0");
        appendLine(calendar, "PRODID:-//Study Flow//Course Calendar//EN");
        appendLine(calendar, "CALSCALE:GREGORIAN");
        appendLine(calendar, "METHOD:PUBLISH");
        String timestamp = DATE_TIME_FORMAT.format(Instant.now());

        for (Cours cour : cours) {
            for (Evaluation evaluation : cour.getEvaluations()) {
                appendEvent(calendar, cour, evaluation, timestamp);
            }
            for (PlageHoraire plage : cour.getPlagesHoraires()) {
                for (PlageHoraire.Occurrence occurrence : plage.occurrences()) {
                    appendCourseMeeting(calendar, cour, plage, occurrence, timestamp);
                }
            }
        }
        List<StudyEvent> plannedStudyEvents = new ArrayList<>();
        for (CreneauEtude slot : studySessions.keySet().stream()
                .sorted(Comparator.comparing(CreneauEtude::debut)).toList()) {
            LocalDateTime startDate = slot.debut();
            for (SeanceEtude studySession : studySessions.get(slot)) {
                LocalDateTime endDate = startDate.plusMinutes(studySession.getDuree());
                plannedStudyEvents.add(new StudyEvent(studySession, startDate, endDate,
                        studySession.getDuree(), List.of(evaluationName(studySession))));
                startDate = endDate;
            }
        }
        plannedStudyEvents.sort(Comparator.comparing(StudyEvent::startDate));

        List<StudyEvent> mergedStudyEvents = new ArrayList<>();
        for (StudyEvent studyEvent : plannedStudyEvents) {
            if (!mergedStudyEvents.isEmpty()) {
                int lastIndex = mergedStudyEvents.size() - 1;
                StudyEvent previous = mergedStudyEvents.get(lastIndex);
                if (previous.endDate().equals(studyEvent.startDate())
                        && sameCourse(previous.session().getCours(), studyEvent.session().getCours())) {
                    mergedStudyEvents.set(lastIndex, previous.merge(studyEvent));
                    continue;
                }
            }
            mergedStudyEvents.add(studyEvent);
        }
        mergedStudyEvents.forEach(studyEvent -> appendStudySession(calendar, studyEvent, timestamp));

        appendLine(calendar, "END:VCALENDAR");
        return calendar.toString();
    }

    private static void appendStudySession(StringBuilder calendar, StudyEvent studyEvent, String timestamp) {
        SeanceEtude studySession = studyEvent.session();
        Cours cour = studySession.getCours();
        appendLine(calendar, "BEGIN:VEVENT");
        appendLine(calendar, "UID:" + studySessionUid(studySession, studyEvent.startDate()));
        appendLine(calendar, "DTSTAMP:" + timestamp);
        appendLine(calendar, "DTSTART:" + LOCAL_DATE_TIME_FORMAT.format(studyEvent.startDate()));
        appendLine(calendar, "DTEND:" + LOCAL_DATE_TIME_FORMAT.format(studyEvent.endDate()));
        appendLine(calendar, "SUMMARY:" + escapeText("Étude - " + courseSummary(cour) + " - "
                + String.join(", ", studyEvent.evaluationNames())));
        appendLine(calendar, "DESCRIPTION:" + escapeText("Séance d’étude suggérée : "
                + studyEvent.duration() + " min"));
        appendLine(calendar, "TRANSP:TRANSPARENT");
        appendLine(calendar, "END:VEVENT");
    }

    private static String evaluationName(SeanceEtude studySession) {
        String name = studySession.getRemise().getNom();
        return name == null || name.isBlank() ? "Évaluation sans nom" : name;
    }

    private static boolean sameCourse(Cours first, Cours second) {
        return first == second || first.getId() != null && first.getId().equals(second.getId());
    }

    private static void appendEvent(StringBuilder calendar, Cours cour, Evaluation evaluation, String timestamp) {
        LocalDateTime dueDate = evaluation.getDateEvaluation();
        LocalDateTime startDate = evaluation.getDateDebut() == null
                ? dueDate.minusHours(1)
                : evaluation.getDateDebut();
        appendLine(calendar, "BEGIN:VEVENT");
        appendLine(calendar, "UID:" + eventUid(cour, evaluation));
        appendLine(calendar, "DTSTAMP:" + timestamp);
        appendLine(calendar, "DTSTART:" + LOCAL_DATE_TIME_FORMAT.format(startDate));
        appendLine(calendar, "DTEND:" + LOCAL_DATE_TIME_FORMAT.format(dueDate));
        appendLine(calendar, "SUMMARY:" + escapeText(cour.getNom() + " - " + evaluation.getNom()));
        appendLine(calendar, "DESCRIPTION:" + escapeText("Échéance à "
                + dueDate.toLocalTime().toString()));
        appendLine(calendar, "TRANSP:TRANSPARENT");
        appendLine(calendar, "END:VEVENT");
    }

    private static void appendCourseMeeting(StringBuilder calendar, Cours cour, PlageHoraire plage,
                                            PlageHoraire.Occurrence occurrence, String timestamp) {
        appendLine(calendar, "BEGIN:VEVENT");
        appendLine(calendar, "UID:" + courseMeetingUid(cour, plage, occurrence));
        appendLine(calendar, "DTSTAMP:" + timestamp);
        appendLine(calendar, "DTSTART:" + LOCAL_DATE_TIME_FORMAT.format(occurrence.debut()));
        appendLine(calendar, "DTEND:" + LOCAL_DATE_TIME_FORMAT.format(occurrence.fin()));
        appendLine(calendar, "SUMMARY:" + escapeText(courseSummary(cour) + " - " + scheduleLabel(plage.type())));
        appendLine(calendar, "DESCRIPTION:" + escapeText(scheduleDescription(plage)));
        appendLine(calendar, "TRANSP:TRANSPARENT");
        appendLine(calendar, "END:VEVENT");
    }

    private static String courseMeetingUid(Cours cour, PlageHoraire plage, PlageHoraire.Occurrence occurrence) {
        String key = String.valueOf(cour.getId()) + ":" + plage + ":" + occurrence.debut();
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)) + "@study-flow";
    }

    private static String courseSummary(Cours cour) {
        String code = cour.getCodeCours();
        String name = cour.getNom();
        if (code == null || code.isBlank()) {
            return name == null || name.isBlank() ? "Cours" : name;
        }
        return name == null || name.isBlank() ? code : code + " - " + name;
    }

    private static String scheduleLabel(String type) {
        if ("CLAS".equals(type)) {
            return "Cours";
        }
        if ("LABO".equals(type)) {
            return "Laboratoire";
        }
        return type == null || type.isBlank() ? "Séance" : type;
    }

    private static String scheduleDescription(PlageHoraire plage) {
        StringBuilder description = new StringBuilder("Séance : ").append(scheduleLabel(plage.type()));
        if (plage.lieu() != null && !plage.lieu().isBlank()) {
            description.append("\nLieu : ").append(plage.lieu());
        }
        if (plage.local() != null && !plage.local().isBlank()) {
            description.append("\nLocal : ").append(plage.local());
        }
        if (plage.adresseComplete() != null && !plage.adresseComplete().isBlank()) {
            description.append("\nAdresse : ").append(plage.adresseComplete());
        }
        return description.toString();
    }

    private static String eventUid(Cours cour, Evaluation evaluation) {
        String key = String.valueOf(cour.getId()) + ":" + String.valueOf(evaluation.getId());
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)) + "@study-flow";
    }

    private static String studySessionUid(SeanceEtude studySession, LocalDateTime startDate) {
        String key = String.valueOf(studySession.getCours().getId()) + ":"
                + String.valueOf(studySession.getRemise().getId()) + ":" + startDate;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)) + "@study-flow";
    }

    private record StudyEvent(SeanceEtude session, LocalDateTime startDate, LocalDateTime endDate,
                              int duration, List<String> evaluationNames) {
        private StudyEvent merge(StudyEvent next) {
            List<String> names = new ArrayList<>(evaluationNames);
            for (String name : next.evaluationNames()) {
                if (!names.contains(name)) {
                    names.add(name);
                }
            }
            return new StudyEvent(session, startDate, next.endDate(), duration + next.duration(), List.copyOf(names));
        }
    }

    private static String escapeText(String text) {
        return text.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "\\n");
    }

    private static void appendLine(StringBuilder output, String line) {
        int octets = 0;
        for (int offset = 0; offset < line.length();) {
            int codePoint = line.codePointAt(offset);
            String character = new String(Character.toChars(codePoint));
            int characterOctets = character.getBytes(StandardCharsets.UTF_8).length;
            if (octets + characterOctets > 75) {
                output.append("\r\n ");
                octets = 1;
            }
            output.append(character);
            octets += characterOctets;
            offset += Character.charCount(codePoint);
        }
        output.append("\r\n");
    }
}