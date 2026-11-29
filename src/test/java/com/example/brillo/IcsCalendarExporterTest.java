package com.example.brillo;

import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IcsCalendarExporterTest {
    @Test
    void exportsEveryEvaluationFromAllCourses() {
        Cours maths = course("math", "Mathématiques", "Examen", "2026-12-10T09:30:00");
        Cours biology = course("bio", "Biologie", "Rapport", "2026-12-11T00:30:00");

        String calendar = IcsCalendarExporter.generate(List.of(maths, biology));

        assertTrue(calendar.startsWith("BEGIN:VCALENDAR\r\n"));
        assertEquals(2, occurrences(calendar, "BEGIN:VEVENT\r\n"));
        assertTrue(calendar.contains("DTSTART:20261210T083000\r\n"));
        assertTrue(calendar.contains("DTEND:20261210T093000\r\n"));
        assertTrue(calendar.contains("DTSTART:20261210T233000\r\n"));
        assertTrue(calendar.contains("DTEND:20261211T003000\r\n"));
        assertTrue(calendar.contains("SUMMARY:Mathématiques - Examen\r\n"));
        assertTrue(calendar.contains("DESCRIPTION:Échéance à 00:30\r\n"));
        assertTrue(calendar.endsWith("END:VCALENDAR\r\n"));
    }

    @Test
    void exportsProvidedEvaluationStartAndEnd() {
        Cours course = new Cours("exam", "Mathématiques", 0, 0);
        course.ajouterRemise(new Evaluation("exam-1", "Examen intra",
                LocalDateTime.parse("2026-12-10T09:00:00"),
                LocalDateTime.parse("2026-12-10T11:50:00"), 20));

        String calendar = IcsCalendarExporter.generate(List.of(course));

        assertTrue(calendar.contains("DTSTART:20261210T090000\r\n"));
        assertTrue(calendar.contains("DTEND:20261210T115000\r\n"));
    }

    @Test
    void escapesIcalendarTextAndFoldsLongUtf8Lines() {
        String longName = "Cours, " + "é".repeat(50) + "; final\\";
        Cours course = course("long", longName, "Examen, final", "2026-12-10T09:30:00");

        String calendar = IcsCalendarExporter.generate(List.of(course));

        assertTrue(calendar.contains("SUMMARY:Cours\\, "));
        assertTrue(calendar.contains("\\; final\\\\ - Examen\\, final"));
        assertTrue(calendar.contains("\r\n "));
        for (String line : calendar.split("\r\n")) {
            assertTrue(line.getBytes(StandardCharsets.UTF_8).length <= 75);
        }
    }

    private static Cours course(String id, String courseName, String evaluationName, String date) {
        Cours course = new Cours(id, courseName, 0, 0);
        course.ajouterRemise(new Evaluation(id + "-evaluation", evaluationName,
                LocalDateTime.parse(date), 20));
        return course;
    }

    private static int occurrences(String text, String value) {
        return (text.length() - text.replace(value, "").length()) / value.length();
    }
}