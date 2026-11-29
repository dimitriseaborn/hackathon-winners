package com.example.brillo;

import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.List;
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
        StringBuilder calendar = new StringBuilder();
        appendLine(calendar, "BEGIN:VCALENDAR");
        appendLine(calendar, "VERSION:2.0");
        appendLine(calendar, "PRODID:-//Study Flow//Evaluations//EN");
        appendLine(calendar, "CALSCALE:GREGORIAN");
        appendLine(calendar, "METHOD:PUBLISH");
        String timestamp = DATE_TIME_FORMAT.format(Instant.now());

        for (Cours cour : cours) {
            for (Evaluation evaluation : cour.getEvaluations()) {
                appendEvent(calendar, cour, evaluation, timestamp);
            }
        }

        appendLine(calendar, "END:VCALENDAR");
        return calendar.toString();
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

    private static String eventUid(Cours cour, Evaluation evaluation) {
        String key = String.valueOf(cour.getId()) + ":" + String.valueOf(evaluation.getId());
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)) + "@study-flow";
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