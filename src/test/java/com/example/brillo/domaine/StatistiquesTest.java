package com.example.brillo.domaine;

import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatistiquesTest {
    private final JsonMapper jsonMapper = JsonMapper.builder()
            .findAndAddModules()
            .build();

    @Test
    void moyenneCoursUsesCourseResultsAverageOverPublishedWeight() throws Exception {
        ResultatsCours response = jsonMapper.readValue("""
                {"element": {
                  "idUtilisateur": "fbzyaev1560",
                  "nombreResultatsObtenus": 2,
                  "nombreResultatsPonderesAVenir": 3,
                  "noteCumulee": {"valeur": 42.16},
                  "ponderationCumulee": {"valeur": 43.0},
                  "resultatsEvaluationsApprenantAbrege": [
                    {"idEvaluation":"pnhrvbk128-nmsyvbv472", "notePonderee":{"valeur":35.0}, "sommativePonderation":true, "formative":false, "notePourcentage":{"valeur":94.0}, "notePourcentageAjustee":{"valeur":100.0}, "ponderation":{"valeur":35.0}},
                    {"idEvaluation":"pnhrvbk128-nmsyvbv474", "notePonderee":{"valeur":7.16}, "sommativePonderation":true, "formative":false, "notePourcentage":{"valeur":89.5}, "notePourcentageAjustee":{"valeur":89.5}, "ponderation":{"valeur":8.0}}
                  ]
                }}
                """, ResultatsCours.class);
        Cours cours = new Cours("course-1", "Algorithmes", 42.16, 0);
        Statistiques statistiques = new Statistiques(List.of(cours), LocalDate.now(),
                Map.of("course-1", response.element()));

        assertEquals(42.16 / 43.0 * 100, statistiques.moyenneCours("course-1"), 0.001);
    }

    @Test
    void moyenneCoursIsZeroWhenNoCourseWeightHasBeenPublished() {
        ResultatsCours.Element results = new ResultatsCours.Element(
                "user-1", 0, 3,
                new ResultatsCours.ValeurNote(0), new ResultatsCours.ValeurNote(0), List.of());
        Cours cours = new Cours("course-1", "Algorithmes", 0, 0);
        Statistiques statistiques = new Statistiques(List.of(cours), LocalDate.now(),
                Map.of("course-1", results));

        assertEquals(0, statistiques.moyenneCours("course-1"), 0.001);
    }

    @Test
    void publishedEvaluationResultsAreCountedAsCompleted() {
        ResultatsCours.Element results = new ResultatsCours.Element(
                "user-1", 1, 1, new ResultatsCours.ValeurNote(20), new ResultatsCours.ValeurNote(40),
                List.of(new ResultatsCours.ResultatEvaluation("eval-1", new ResultatsCours.ValeurNote(20),
                        true, false, new ResultatsCours.ValeurNote(80), new ResultatsCours.ValeurNote(80),
                        new ResultatsCours.ValeurNote(40), false)));
        Cours cours = new Cours("course-1", "Algorithmes", 50, 0);
        cours.ajouterRemise(new Evaluation("eval-1", "Quiz", LocalDateTime.now(), 40));
        cours.ajouterRemise(new Evaluation("eval-2", "Examen", LocalDateTime.now(), 60));
        Statistiques statistiques = new Statistiques(List.of(cours), LocalDate.now(), Map.of("course-1", results));

        assertEquals(1, statistiques.evaluationsTerminees("course-1"));
        assertEquals(1, statistiques.evaluationRestante());
        assertEquals(1, statistiques.evaluationsRestantes("course-1").size());
        assertEquals("eval-2", statistiques.evaluationsRestantes("course-1").get(0).getId());
    }

    @Test
    void simulationUsesAdjustedGradeFromCourseResults() {
        ResultatsCours.Element results = new ResultatsCours.Element(
                "user-1", 1, 1, new ResultatsCours.ValeurNote(32), new ResultatsCours.ValeurNote(40),
                List.of(new ResultatsCours.ResultatEvaluation("eval-1", new ResultatsCours.ValeurNote(32),
                        true, false, new ResultatsCours.ValeurNote(80), new ResultatsCours.ValeurNote(85),
                        new ResultatsCours.ValeurNote(40), false)));
        Cours cours = new Cours("course-1", "Algorithmes", 80, 0);
        cours.ajouterRemise(new Evaluation("eval-1", "Quiz", LocalDateTime.now(), 40));
        cours.ajouterRemise(new Evaluation("eval-2", "Examen", LocalDateTime.now(), 60));
        Statistiques statistiques = new Statistiques(List.of(cours), LocalDate.now(), Map.of("course-1", results));

        assertEquals(79, statistiques.simuler("course-1", Map.of("eval-2", 75.0)), 0.001);
    }
}