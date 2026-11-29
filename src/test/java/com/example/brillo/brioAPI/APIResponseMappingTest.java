package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.ListeCours;
import com.example.brillo.brioAPI.dto.ListeEvaluations;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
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
    void skipsEvaluationsWhenDatesAreMissing() throws Exception {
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

        List<String> warnings = new ArrayList<>();
        List<Evaluation> evaluations = API.mapEvaluations(response.elements(), "Mathématiques", warnings::add);

        assertEquals(List.of(), evaluations);
        assertEquals(3, warnings.size());
    }

    @Test
    void createsNoEvaluationsWhenElementsAreNull() throws Exception {
        ListeEvaluations response = jsonMapper.readValue("{\"elements\":null}", ListeEvaluations.class);

        List<String> warnings = new ArrayList<>();
        assertEquals(List.of(), API.mapEvaluations(response.elements(), "Mathématiques", warnings::add));
        assertEquals(List.of(), warnings);
    }
}
