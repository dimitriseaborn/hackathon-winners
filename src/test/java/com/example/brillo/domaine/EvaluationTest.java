package com.example.brillo.domaine;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EvaluationTest {
    @Test
    void returnsZeroDaysWhenEvaluationDateIsMissing() {
        Evaluation evaluation = new Evaluation("evaluation-1", "Examen", null, 20);

        assertEquals(0.0, evaluation.calculerJoursRestants(LocalDateTime.now()));
    }

    @Test
    void formatsDueTodayAsToday() {
        LocalDateTime dateReference = LocalDateTime.of(2026, 11, 29, 12, 0);
        Evaluation evaluation = new Evaluation(
                "evaluation-1", "Examen", dateReference.plusHours(5), 20);

        assertEquals("Aujourd'hui",
                evaluation.calculerJoursRestantsFormatee(dateReference));
    }

    @Test
    void formatsOneRemainingDayAsTomorrow() {
        LocalDateTime dateReference = LocalDateTime.of(2026, 11, 29, 12, 0);
        Evaluation evaluation = new Evaluation(
                "evaluation-1", "Examen", dateReference.plusDays(1), 20);

        assertEquals("Demain",
                evaluation.calculerJoursRestantsFormatee(dateReference));
    }

    @Test
    void roundsRemainingDaysDownBeforeFormatting() {
        LocalDateTime dateReference = LocalDateTime.of(2026, 11, 29, 12, 0);
        Evaluation evaluation = new Evaluation(
                "evaluation-1", "Examen", dateReference.plusHours(47).plusMinutes(59), 20);

        assertEquals("Demain",
                evaluation.calculerJoursRestantsFormatee(dateReference));
    }

    @Test
    void formatsSeveralRemainingDays() {
        LocalDateTime dateReference = LocalDateTime.of(2026, 11, 29, 12, 0);
        Evaluation evaluation = new Evaluation(
                "evaluation-1", "Examen", dateReference.plusDays(3), 20);

        assertEquals("Dans 3 jours",
                evaluation.calculerJoursRestantsFormatee(dateReference));
    }

    @Test
    void reportsWhenEvaluationDateIsMissing() {
        Evaluation evaluation = new Evaluation("evaluation-1", "Examen", null, 20);

        assertEquals("Date inconnue",
                evaluation.calculerJoursRestantsFormatee(LocalDateTime.now()));
    }
}