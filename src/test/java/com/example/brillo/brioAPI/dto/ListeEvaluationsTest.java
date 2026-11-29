package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ListeEvaluationsTest {
    @Test
    void deserializesExamAndTeamEvaluationPeriods() throws Exception {
        String json = """
                {
                  "position": 0,
                  "nbResultatsCourant": 2,
                  "nbResultatsTotal": 8,
                  "positionPageSuivante": -1,
                  "positionMaximale": -1,
                  "elements": [{
                    "idEvaluation": "site-1-evaluation-1",
                    "idSite": "site-1",
                    "titre": "Examen intra",
                    "ponderation": {"valeur": 20.0},
                    "titreAbrege": "ex1",
                    "modeTravail": "INDIVIDUEL",
                    "gestionEquipes": false,
                    "sommativePonderation": true,
                    "sommativeNotePassage": false,
                    "formative": false,
                    "typePeriodeEvaluation": "PERIODE",
                    "parametresEvaluationGroupe": [{
                      "idEvaluation": "evaluation-1",
                      "idGroupe": "group-1",
                      "nomGroupe": "85008",
                      "periodeEvaluation": {
                        "horodateDebut": "2026-10-24T09:00:00-04:00",
                        "horodateFin": "2026-10-24T11:50:00-04:00",
                        "statut": "TERMINEE",
                        "enToutTemps": false
                      },
                      "lieu": "VCH-2850"
                    }],
                    "periodeDisponibiliteEffective": {
                      "horodateDebut": "2026-10-24T09:00:00-04:00",
                      "horodateFin": "2026-10-24T11:50:00-04:00",
                      "statut": "TERMINEE",
                      "enToutTemps": false
                    },
                    "resultatsSaisis": true,
                    "estLieQuestionnaire": false,
                    "nbQuestions": 0,
                    "aucuneQuestionNotee": false,
                    "possedeFichierRemis": false,
                    "contribueSucces": false,
                    "contribueParticipation": false
                  }, {
                    "idEvaluation": "site-1-evaluation-2",
                    "idSite": "site-1",
                    "titre": "Livrable 1 - Analyse",
                    "ponderation": {"valeur": 9.0},
                    "titreAbrege": "L1",
                    "modeTravail": "EQUIPE",
                    "gestionEquipes": true,
                    "sommativePonderation": true,
                    "sommativeNotePassage": false,
                    "formative": false,
                    "typePeriodeEvaluation": "DATE_REMISE",
                    "parametresEvaluationGroupe": [{
                      "idEvaluation": "evaluation-2",
                      "idGroupe": "group-1",
                      "nomGroupe": "85008",
                      "horodateRemise": "2026-09-22T15:00:00-04:00"
                    }],
                    "resultatsSaisis": true,
                    "estLieQuestionnaire": false,
                    "nbQuestions": 0,
                    "aucuneQuestionNotee": false,
                    "idListeElementsARemettre": "submission-list-1",
                    "possedeFichierRemis": false,
                    "contribueSucces": false,
                    "contribueParticipation": false,
                    "idEnsembleEquipes": "teams-1",
                    "nbMembresMinimum": 4,
                    "nbMembresMaximum": 5,
                    "typeCreationEquipe": "CREATION_PAR_ETUDIANT"
                  }]
                }
                """;

        ListeEvaluations listeEvaluations = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, ListeEvaluations.class);

        assertEquals(8, listeEvaluations.nbResultatsTotal());
        assertEquals(20.0, listeEvaluations.elements().getFirst().ponderation().valeur());
        assertEquals(OffsetDateTime.parse("2026-10-24T09:00:00-04:00"),
                listeEvaluations.elements().getFirst().periodeDisponibiliteEffective().horodateDebut());
        assertNull(listeEvaluations.elements().getFirst().idEnsembleEquipes());
        assertEquals(OffsetDateTime.parse("2026-09-22T15:00:00-04:00"),
                listeEvaluations.elements().get(1).parametresEvaluationGroupe().getFirst().horodateRemise());
        assertEquals(4, listeEvaluations.elements().get(1).nbMembresMinimum());
        assertNull(listeEvaluations.elements().get(1).periodeDisponibiliteEffective());
    }
}