package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.ListeEvaluations;
import com.example.brillo.domaine.Evaluation;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class APIEvaluationMappingTest {
    @Test
    void mapsSubmissionDeadlineWhenEffectivePeriodIsMissing() throws Exception {
        String json = """
                {
                  "idEvaluation": "evaluation-2",
                  "titre": "Livrable 1 - Analyse",
                  "ponderation": {"valeur": 9.0},
                  "typePeriodeEvaluation": "DATE_REMISE",
                  "parametresEvaluationGroupe": [{
                    "horodateRemise": "2026-09-22T15:00:00-04:00"
                  }]
                }
                """;
        ListeEvaluations.Element element = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, ListeEvaluations.Element.class);

        Evaluation evaluation = API.toEvaluation(element);

        assertEquals(LocalDateTime.parse("2026-09-22T15:00:00"), evaluation.getDateEvaluation());
        assertNull(evaluation.getDateDebut());
    }

    @Test
    void mapsStartAndEndOfEffectiveEvaluationPeriod() throws Exception {
        String json = """
                {
                  "idEvaluation": "exam",
                  "titre": "Examen intra",
                  "ponderation": {"valeur": 20.0},
                  "periodeDisponibiliteEffective": {
                    "horodateDebut": "2026-10-24T09:00:00-04:00",
                    "horodateFin": "2026-10-24T11:50:00-04:00"
                  }
                }
                """;
        ListeEvaluations.Element element = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, ListeEvaluations.Element.class);

        Evaluation evaluation = API.toEvaluation(element);

        assertEquals(LocalDateTime.parse("2026-10-24T09:00:00"), evaluation.getDateDebut());
        assertEquals(LocalDateTime.parse("2026-10-24T11:50:00"), evaluation.getDateFin());
        assertEquals(evaluation.getDateFin(), evaluation.getDateEvaluation());
        assertTrue(!evaluation.estConfiguree());
        assertEquals(0, evaluation.getTempsPrevu());
    }

    @Test
    void doesNotAssignDefaultTimeBasedOnEvaluationWeight() throws Exception {
        String json = """
                [{
                  "idEvaluation": "quiz-10",
                  "titre": "Quiz 10%",
                  "ponderation": {"valeur": 10.0}
                }, {
                  "idEvaluation": "exam-30",
                  "titre": "Examen 30%",
                  "ponderation": {"valeur": 30.0}
                }]
                """;
        List<ListeEvaluations.Element> elements = JsonMapper.builder()
                .findAndAddModules()
                .build()
                .readValue(json, new TypeReference<>() { });

        Evaluation tenPercent = API.toEvaluation(elements.get(0));
        Evaluation thirtyPercent = API.toEvaluation(elements.get(1));

        assertEquals(0, tenPercent.getTempsPrevu());
        assertEquals(0, thirtyPercent.getTempsPrevu());
        assertTrue(!tenPercent.estConfiguree());
        assertTrue(!thirtyPercent.estConfiguree());
    }

    @Test
    void doesNotAssignDefaultTimeToEvaluationWithZeroWeight() throws Exception {
        String json = """
                {
                  "idEvaluation": "quiz",
                  "titre": "Quiz sans pondération",
                  "ponderation": {"valeur": 0.0}
                }
                """;
        ListeEvaluations.Element element = JsonMapper.builder()
                .findAndAddModules()
                .build()
                .readValue(json, ListeEvaluations.Element.class);

        Evaluation evaluation = API.toEvaluation(element);

        assertTrue(!evaluation.estConfiguree());
        assertEquals(0, evaluation.getTempsPrevu());
    }

    @Test
    void mapsStartAndEndOfGroupEvaluationPeriod() throws Exception {
        String json = """
                {
                  "idEvaluation": "exam",
                  "titre": "Examen intra",
                  "ponderation": {"valeur": 20.0},
                  "parametresEvaluationGroupe": [{
                    "periodeEvaluation": {
                      "horodateDebut": "2026-10-24T09:00:00-04:00",
                      "horodateFin": "2026-10-24T11:50:00-04:00"
                    }
                  }]
                }
                """;
        ListeEvaluations.Element element = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, ListeEvaluations.Element.class);

        Evaluation evaluation = API.toEvaluation(element);

        assertEquals(LocalDateTime.parse("2026-10-24T09:00:00"), evaluation.getDateDebut());
        assertEquals(LocalDateTime.parse("2026-10-24T11:50:00"), evaluation.getDateFin());
    }

    @Test
    void skipsEvaluationsWithoutAnEndDateAndCollectsWarnings() throws Exception {
        String json = """
                [{
                  "idEvaluation": "invalid",
                  "titre": "Examen sans date",
                  "ponderation": {"valeur": 10.0}
                }, {
                  "idEvaluation": "valid",
                  "titre": "Examen valide",
                  "ponderation": {"valeur": 20.0},
                  "periodeDisponibiliteEffective": {
                    "horodateFin": "2026-12-10T09:30:00-05:00"
                  }
                }]
                """;
        List<ListeEvaluations.Element> elements = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, new TypeReference<>() { });
        List<String> warnings = new ArrayList<>();

        List<Evaluation> evaluations = API.mapEvaluations(elements, "Mathématiques", warnings::add);

        assertEquals(1, evaluations.size());
        assertEquals("Examen valide", evaluations.get(0).getNom());
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("Mathématiques"));
        assertTrue(warnings.get(0).contains("Examen sans date"));
    }
}