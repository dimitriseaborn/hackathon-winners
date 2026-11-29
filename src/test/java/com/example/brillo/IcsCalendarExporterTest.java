package com.example.brillo;

import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.CreneauEtude;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PlageHoraire;
import com.example.brillo.domaine.SeanceEtude;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IcsCalendarExporterTest {
    @Test
    void mergesAdjacentStudySessionsForTheSameCourse() {
        Cours course = new Cours("math", "Mathématiques", 0, 0);
        Evaluation midterm = new Evaluation("midterm", "Examen intra",
                LocalDateTime.parse("2026-12-10T09:30:00"), 20);
        Evaluation finalExam = new Evaluation("final", "Examen final",
                LocalDateTime.parse("2026-12-11T09:30:00"), 20);
        course.ajouterRemises(List.of(midterm, finalExam));
        CreneauEtude firstSlot = new CreneauEtude(
                LocalDateTime.parse("2026-12-08T14:00:00"),
                LocalDateTime.parse("2026-12-08T14:15:00"));
        CreneauEtude secondSlot = new CreneauEtude(firstSlot.fin(), firstSlot.fin().plusMinutes(15));
        Map<CreneauEtude, List<SeanceEtude>> studySessions = Map.of(
                firstSlot, List.of(new SeanceEtude(course, midterm, firstSlot.debut().toLocalDate(), 15)),
                secondSlot, List.of(new SeanceEtude(course, finalExam, secondSlot.debut().toLocalDate(), 15)));

        String calendar = IcsCalendarExporter.generate(List.of(course), studySessions);

        assertEquals(1, occurrences(calendar, "SUMMARY:Étude - Mathématiques"));
        assertTrue(calendar.contains("DTSTART:20261208T140000\r\n"));
        assertTrue(calendar.contains("DTEND:20261208T143000\r\n"));
        assertTrue(calendar.contains("SUMMARY:Étude - Mathématiques - Examen intra\\, Examen final\r\n"));
        assertTrue(calendar.contains("DESCRIPTION:Séance d’étude suggérée : 30 min\r\n"));
    }

    @Test
    void exportsSuggestedStudySessionsAtTheirPlannedTimes() {
        Cours course = course("math", "Mathématiques", "Examen intra", "2026-12-10T09:30:00");
        Evaluation evaluation = course.getEvaluations().getFirst();
        CreneauEtude slot = new CreneauEtude(
                LocalDateTime.parse("2026-12-08T14:00:00"),
                LocalDateTime.parse("2026-12-08T15:00:00"));
        SeanceEtude studySession = new SeanceEtude(course, evaluation, slot.debut().toLocalDate(), 30);

        String calendar = IcsCalendarExporter.generate(List.of(course), Map.of(slot, List.of(studySession)));

        assertEquals(2, occurrences(calendar, "BEGIN:VEVENT\r\n"));
        assertTrue(calendar.contains("DTSTART:20261208T140000\r\n"));
        assertTrue(calendar.contains("DTEND:20261208T143000\r\n"));
        assertTrue(calendar.contains("SUMMARY:Étude - Mathématiques - Examen intra\r\n"));
        assertTrue(calendar.contains("DESCRIPTION:Séance d’étude suggérée : 30 min\r\n"));
    }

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
    void doesNotExportCourseWithoutEvaluationsAsCalendarEvent() {
        Cours course = new Cours("math", "Mathématiques", "MAT-1000", 0, 0);

        String calendar = IcsCalendarExporter.generate(List.of(course));

        assertEquals(0, occurrences(calendar, "BEGIN:VEVENT\r\n"));
    }

    @Test
    void exportsEachClassAndConnectedLabMeetingDuringItsPeriod() {
        Cours course = new Cours("glo-2100", "Algorithmes et structures de données",
                "GLO-2100", 0, 0);
        course.ajouterPlagesHoraires(List.of(
                schedule("CLAS", DayOfWeek.THURSDAY, "15:30", "18:20", "Alexandre-Vachon", "VCH-3880"),
                schedule("LABO", DayOfWeek.FRIDAY, "10:30", "12:20", "Adrien-Pouliot", "PLT-3920")));

        String calendar = IcsCalendarExporter.generate(List.of(course));
        String unfoldedCalendar = calendar.replace("\r\n ", "");

        assertEquals(30, occurrences(calendar, "BEGIN:VEVENT\r\n"));
        assertTrue(calendar.contains("DTSTART:20260903T153000\r\n"));
        assertTrue(calendar.contains("DTEND:20260903T182000\r\n"));
        assertTrue(calendar.contains("DTSTART:20260904T103000\r\n"));
        assertTrue(calendar.contains("SUMMARY:GLO-2100 - Algorithmes et structures de données - Laboratoire\r\n"));
        assertTrue(unfoldedCalendar.contains("VCH-3880"));
        assertTrue(unfoldedCalendar.contains("PLT-3920"));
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

    private static PlageHoraire schedule(String type, DayOfWeek day, String start, String end,
                                         String venue, String room) {
        return new PlageHoraire(type,
                OffsetDateTime.parse("2026-08-31T00:00:00-04:00"),
                OffsetDateTime.parse("2026-12-11T23:59:59-05:00"),
                day, LocalTime.parse(start), LocalTime.parse(end), venue, room, "Québec");
    }

    private static int occurrences(String text, String value) {
        return (text.length() - text.replace(value, "").length()) / value.length();
    }
}