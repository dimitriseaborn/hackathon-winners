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
}