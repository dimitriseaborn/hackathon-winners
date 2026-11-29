package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.ListeCours;
import com.example.brillo.brioAPI.dto.ListeEvaluations;
import com.example.brillo.brioAPI.dto.ListePlagesHoraires;
import com.example.brillo.brioAPI.dto.SommaireSite;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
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
    void selectsCurrentLearnerGroupBeforeDefaultGroup() throws Exception {
        SommaireSite response = jsonMapper.readValue("""
                {"element": {
                  "idSite": "course-site",
                  "idGroupeApprenantParDefaut": "default-group",
                  "infosApprenant": {"idGroupeApprenantsCourant": "current-group"}
                }}
                """, SommaireSite.class);

        assertEquals("current-group", API.idGroupeCourant(response));
    }

    @Test
    void mapsDirectAndConnectedGroupSchedules() throws Exception {
        ListePlagesHoraires response = jsonMapper.readValue("""
                {"element": {
                  "plagesHoraires": [{
                    "type": "CLAS",
                    "periode": {
                      "horodateDebut": "2026-08-31T00:00:00-04:00",
                      "horodateFin": "2026-12-11T18:20:00-05:00",
                      "statut": "EN_COURS",
                      "enToutTemps": false
                    },
                    "jour": "JEUDI",
                    "heureDebut": "15:30:00",
                    "heureFin": "18:20:00",
                    "lieu": "Alexandre-Vachon",
                    "local": "VCH-3880",
                    "adresseComplete": "1045, avenue de la Médecine"
                  }],
                  "plagesHorairesConnexes": [{
                    "codeGroupeExterne": "85010",
                    "plagesHoraires": [{
                      "type": "LABO",
                      "periode": {
                        "horodateDebut": "2026-08-31T10:30:00-04:00",
                        "horodateFin": "2026-12-11T12:20:00-05:00",
                        "statut": "EN_COURS",
                        "enToutTemps": false
                      },
                      "jour": "VENDREDI",
                      "heureDebut": "10:30:00",
                      "heureFin": "12:20:00",
                      "lieu": "Adrien-Pouliot",
                      "local": "PLT-3920",
                      "adresseComplete": "1065, avenue de la médecine"
                    }]
                  }]
                }}
                """, ListePlagesHoraires.class);
        Cours course = new Cours("course-1", "Algorithmes", "GLO-2100", 0, 0);

        API.ajouterPlagesHoraires(course, response, null);

        assertEquals(2, course.getPlagesHoraires().size());
        assertEquals(DayOfWeek.THURSDAY, course.getPlagesHoraires().getFirst().jour());
        assertEquals("VCH-3880", course.getPlagesHoraires().getFirst().local());
        assertEquals(DayOfWeek.FRIDAY, course.getPlagesHoraires().get(1).jour());
        assertEquals("LABO", course.getPlagesHoraires().get(1).type());
    }

    @Test
    void warnsWhenTheScheduleResponseContainsNoMeetings() throws Exception {
        ListePlagesHoraires response = jsonMapper.readValue("""
                {"element": {"plagesHoraires": [], "plagesHorairesConnexes": []}}
                """, ListePlagesHoraires.class);
        Cours course = new Cours("course-1", "Algorithmes", "GLO-2100", 0, 0);
        List<String> warnings = new java.util.ArrayList<>();

        API.ajouterPlagesHoraires(course, response, warnings::add);

        assertEquals(0, course.getPlagesHoraires().size());
        assertEquals(1, warnings.size());
        assertEquals("Cours « Algorithmes » : aucun horaire reçu de l'API.", warnings.getFirst());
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

    @Test
    void mapsSummativePonderationFlag() throws Exception {
        ListeEvaluations response = jsonMapper.readValue("""
                {"elements":[
                  {"idEvaluation":"summative", "ponderation":{"valeur":35}, "sommativePonderation":true},
                  {"idEvaluation":"formative", "ponderation":{"valeur":20}, "sommativePonderation":false}
                ]}
                """, ListeEvaluations.class);

        List<Evaluation> evaluations = API.creerEvaluations(response);

        assertEquals(true, evaluations.get(0).isSommativePonderation());
        assertEquals(false, evaluations.get(1).isSommativePonderation());
    }
}