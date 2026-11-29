package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.ListeCours;
import com.example.brillo.brioAPI.dto.ListeEvaluations;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class APIResponseMappingTest {
    private final JsonMapper jsonMapper = JsonMapper.builder()
            .findAndAddModules()
            .build();

    @Test
    void createsCoursesWhenElementsOrAttributesAreNull() throws Exception {
        ListeCours response = jsonMapper.readValue("""
                {"elements":[null, {"idSite":null, "nomSite":null, "codeCours":"GLO-2100"}]}
                """, ListeCours.class);

        List<Cours> courses = API.creerCours(response);

        assertEquals(1, courses.size());
        assertNull(courses.getFirst().getId());
        assertNull(courses.getFirst().getNom());
        assertEquals("GLO-2100", courses.getFirst().getCodeCours());
    }

    @Test
    void createsNoCoursesWhenElementsAreNull() throws Exception {
        ListeCours response = jsonMapper.readValue("{\"elements\":null}", ListeCours.class);

        assertEquals(List.of(), API.creerCours(response));
        assertEquals(List.of(), API.creerCours(null));
    }

    @Test
    void createsEvaluationsWhenNestedAttributesAreNull() throws Exception {
        ListeEvaluations response = jsonMapper.readValue("""
                {"elements":[null, {
                  "idEvaluation":null,
                  "titre":null,
                  "ponderation":null,
                  "periodeDisponibiliteEffective":null
                }, {
                  "idEvaluation":"evaluation-2",
                  "ponderation":{"valeur":12.5},
                  "periodeDisponibiliteEffective":{}
                }]}
                """, ListeEvaluations.class);

        List<Evaluation> evaluations = API.creerEvaluations(response);

        assertEquals(2, evaluations.size());
        assertNull(evaluations.getFirst().getId());
        assertNull(evaluations.getFirst().getNom());
        assertNull(evaluations.getFirst().getDateEvaluation());
        assertEquals(0.0, evaluations.getFirst().getPonderation());
        assertNull(evaluations.get(1).getDateEvaluation());
        assertEquals(12.5, evaluations.get(1).getPonderation());
    }

    @Test
    void createsNoEvaluationsWhenElementsAreNull() throws Exception {
        ListeEvaluations response = jsonMapper.readValue("{\"elements\":null}", ListeEvaluations.class);

        assertEquals(List.of(), API.creerEvaluations(response));
        assertEquals(List.of(), API.creerEvaluations(null));
    }
}