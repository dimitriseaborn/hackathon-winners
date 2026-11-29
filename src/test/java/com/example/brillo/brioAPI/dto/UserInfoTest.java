package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserInfoTest {
    @Test
    void deserializesNestedIdentityAndOffsetTimestamps() throws Exception {
        String json = """
                {
                  "sub": "user-1",
                  "name": "Dimitri Seaborn",
                  "preferred_username": "disea@example.ca",
                  "zoneInfo": "America/Montreal",
                  "locale": "fr-CA",
                  "updated_at": "2026-11-19T12:14:46.239114Z",
                  "aud": ["brio", "ena2-ui"],
                  "identite": {
                    "idUtilisateur": "user-1",
                    "identifiantConnexion": "disea@example.ca",
                    "idCompte": "account-1",
                    "nomAffichage": "Dimitri Seaborn",
                    "utilisateur": {
                      "idUtilisateur": "user-1",
                      "typeUtilisateur": "PERSONNE",
                      "comptes": [{
                        "idCompte": "account-1",
                        "typeCompte": "SSO",
                        "idFournisseurConnexion": "provider-1",
                        "identifiantsConnexion": [{"identifiant": "disea@example.ca"}],
                        "actif": true,
                        "suspendu": false,
                        "horodateActivation": "2025-04-15T07:15:30.927238-04:00"
                      }, {
                        "idCompte": "account-2",
                        "typeCompte": "PROVISOIRE"
                      }],
                      "infoPersonne": {
                        "certifie": false,
                        "prenom": "Dimitri",
                        "nom": "Seaborn",
                        "courrielPrincipal": "disea@example.ca",
                        "consentement": false
                      },
                      "langue": "fr",
                      "locale": "fr-CA",
                      "fuseauHoraire": "America/Montreal",
                      "idsUnitesOrganisationsLiees": ["unit-1"],
                      "utilisateurOrganisations": [{
                        "idUtilisateurOrganisation": "user-unit-1",
                        "idUtilisateur": "user-1",
                        "idUniteOrganisation": "unit-1",
                        "employe": false,
                        "suiviModifications": {
                          "horodateCreation": "2025-04-15T07:15:30.92751-04:00",
                          "horodateModification": "2026-10-29T07:34:58.92385-04:00",
                          "idCreateur": "creator-1",
                          "idDernierAuteur": "author-1",
                          "numeroChangement": 325105639933586227
                        }
                      }],
                      "suiviModifications": {
                        "horodateCreation": "2025-04-15T07:15:30.92734-04:00",
                        "horodateModification": "2026-11-19T07:14:46.239114-05:00",
                        "idCreateur": "creator-1",
                        "idDernierAuteur": "author-1",
                        "numeroChangement": 327010679510507370
                      }
                    },
                    "affectationsEffectives": [{
                      "idRole": "unit-1-utilisateur_organisation",
                      "typeRessource": "unite",
                      "idRessource": "unit-1"
                    }],
                    "sommaireUnitesLiees": [{
                      "id": "unit-1",
                      "nom": "Université Laval",
                      "nomAbrege": "UL",
                      "logoUnite": {"idFichier": "file-1", "urlFichier": "https://example.ca/file-1"},
                      "logoMatricielUnite": {"idFichier": "file-2", "urlFichier": "https://example.ca/file-2"}
                    }]
                  }
                }
                """;

        UserInfo userInfo = JsonMapper.builder()
                .findAndAddModules()
                .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .build()
                .readValue(json, UserInfo.class);

        assertEquals("user-1", userInfo.sub());
        assertEquals("disea@example.ca", userInfo.preferredUsername());
        assertEquals(OffsetDateTime.parse("2026-11-19T12:14:46.239114Z"), userInfo.updatedAt());
        assertEquals("disea@example.ca", userInfo.identite().utilisateur().comptes().get(0)
                .identifiantsConnexion().get(0).identifiant());
        assertEquals(OffsetDateTime.parse("2025-04-15T07:15:30.927238-04:00"),
                userInfo.identite().utilisateur().comptes().get(0).horodateActivation());
        assertNull(userInfo.identite().utilisateur().comptes().get(1).idFournisseurConnexion());
        assertEquals(325105639933586227L, userInfo.identite().utilisateur().utilisateurOrganisations().get(0)
                .suiviModifications().numeroChangement());
        assertEquals("https://example.ca/file-2", userInfo.identite().sommaireUnitesLiees().get(0)
                .logoMatricielUnite().urlFichier());
    }
}