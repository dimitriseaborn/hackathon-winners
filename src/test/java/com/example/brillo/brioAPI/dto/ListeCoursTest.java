package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ListeCoursTest {
    @Test
    void deserializesCourseListAndLinkedPeople() throws Exception {
        String json = """
                {
                  "position": 0,
                  "nbResultatsCourant": 1,
                  "nbResultatsTotal": 5,
                  "positionPageSuivante": -1,
                  "positionMaximale": -1,
                  "elements": [{
                    "idSite": "site-1",
                    "idUniteOrganisation": "unit-1",
                    "nomSite": "Probabilités pour l'ingénierie",
                    "typeSite": "COURS",
                    "groupeApprenantsPersonnalises": [{
                      "codeCours": "STT-2920",
                      "nomCours": "Probabilités pour l'ingénierie",
                      "codeGroupe": "88939",
                      "isEnseignant": false
                    }],
                    "typeUtilisateurSite": "APPRENANT",
                    "periodeParticipationSite": {
                      "horodateDebut": "2026-08-28T08:17:39.642-04:00",
                      "horodateFin": "2031-12-10T00:00:00-05:00",
                      "statut": "EN_COURS",
                      "enToutTemps": false
                    },
                    "idUtilisateurEnseignants": ["teacher-1"],
                    "affectations": [],
                    "idUtilisateurPublication": "publisher-1",
                    "horodatePublication": "2026-08-10T11:20:49.017-04:00",
                    "suiviModifications": {
                      "horodateCreation": "2026-08-10T11:20:43.446-04:00",
                      "horodateModification": "2026-08-28T08:17:39.642-04:00",
                      "idCreateur": "creator-1",
                      "idDernierAuteur": "author-1",
                      "numeroChangement": 319491313125204073
                    }
                  }],
                  "elementsLies": {
                    "sites.SommairePersonne": {
                      "teacher-1": {
                        "idUtilisateur": "teacher-1",
                        "prenom": "Maxime",
                        "nom": "Genest",
                        "courriel": "maxime@example.ca"
                      },
                      "teacher-2": {
                        "idUtilisateur": "teacher-2",
                        "prenom": "Marc Philippe",
                        "nom": "Parent",
                        "courriel": "marc@example.ca",
                        "urlPhotoProfil": "https://example.ca/photo"
                      }
                    }
                  }
                }
                """;

        ListeCours listeCours = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, ListeCours.class);

        assertEquals(5, listeCours.nbResultatsTotal());
        assertEquals(-1, listeCours.positionPageSuivante());
        assertEquals("STT-2920", listeCours.elements().getFirst().groupeApprenantsPersonnalises().getFirst().codeCours());
        assertEquals(OffsetDateTime.parse("2026-08-28T08:17:39.642-04:00").toInstant(),
                listeCours.elements().getFirst().periodeParticipationSite().horodateDebut().toInstant());
        assertEquals(319491313125204073L, listeCours.elements().getFirst().suiviModifications().numeroChangement());
        assertEquals("Maxime", listeCours.elementsLies().sommairePersonnes().get("teacher-1").prenom());
        assertNull(listeCours.elementsLies().sommairePersonnes().get("teacher-1").urlPhotoProfil());
        assertEquals("https://example.ca/photo",
                listeCours.elementsLies().sommairePersonnes().get("teacher-2").urlPhotoProfil());
    }
}