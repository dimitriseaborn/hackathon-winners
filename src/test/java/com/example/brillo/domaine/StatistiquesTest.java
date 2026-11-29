package com.example.brillo.domaine;

import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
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
}