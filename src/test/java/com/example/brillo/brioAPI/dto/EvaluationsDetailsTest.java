package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EvaluationsDetailsTest {
    @Test
    void deserializesEvaluationDetailsAndOptionalCriteria() throws Exception {
        String json = """
                {
                  "element": {
                    "utilisateur": {
                      "idUtilisateur": "student-1",
                      "prenom": "Dimitri",
                      "nom": "Seaborn",
                      "courriel": "dimitri@example.ca",
                      "numeroDossier": "537389141",
                      "typeUtilisateurSite": "APPRENANT"
                    }
                  },
                  "idUtilisateur": "student-1",
                  "notes": [{
                    "idResultatMethodeCorrection": "result-1",
                    "idMethodeCorrection": "method-1",
                    "idApprenant": "student-1",
                    "note": {"valeur": 94.0},
                    "notePourcentage": {"valeur": 94.0},
                    "notePonderee": {"valeur": 84.6},
                    "noteAjustee": {"valeur": 94.0},
                    "typeMethodeCorrection": "CORRECTION_PAR_ENSEIGNANT",
                    "resultatsCriteresMethodeCorrectionEvaluation": [{}]
                  }],
                  "notePourcentage": {"valeur": 94.6},
                  "notePourcentageAjustee": {"valeur": 94.6},
                  "statutPublication": "PUBLIE",
                  "datePublication": "2026-10-07T13:08:37.256-04:00",
                  "prenomUtilisateurPublication": "Anthony",
                  "nomUtilisateurPublication": "Deschênes",
                  "nombreFichiersRetroaction": 0,
                  "hasFichiersRetroaction": false,
                  "nombreFichiersRemis": 0,
                  "noteCalculStatistiqueExclus": false,
                  "autorisations": {
                    "idUtilisateur": "student-1",
                    "actionsAutorisees": ["resultatsevaluation.obtenirResultatEvaluationApprenant"]
                  },
                  "hasCommentaireRetroaction": false,
                  "resultatEquipeApprenant": {
                    "idEquipe": "team-1",
                    "nom": "Équipe 6"
                  }
                }
                """;

        EvaluationsDetails details = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, EvaluationsDetails.class);

        assertEquals("Dimitri", details.element().utilisateur().prenom());
        assertEquals(94.0, details.notes().getFirst().note().valeur());
        EvaluationsDetails.CritereEvaluation critere = details.notes().getFirst()
                .resultatsCriteresMethodeCorrectionEvaluation().getFirst();
        assertNull(critere.critere());
        assertNull(critere.ordre());
        assertNull(critere.note());
        assertEquals(OffsetDateTime.parse("2026-10-07T13:08:37.256-04:00"), details.datePublication());
        assertEquals("resultatsevaluation.obtenirResultatEvaluationApprenant",
                details.autorisations().actionsAutorisees().getFirst());
        assertEquals("Équipe 6", details.resultatEquipeApprenant().nom());
        assertEquals("method-1", details.notes().getFirst().idMethodeCorrection());
    }
}