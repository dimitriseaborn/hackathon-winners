package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListeCoursTest {
    @Test
    void deserializesCourseGradeSummaries() throws Exception {
        String json = """
                {
                  "position": 0,
                  "nbResultatsCourant": 2,
                  "nbResultatsTotal": 5,
                  "positionPageSuivante": -1,
                  "positionMaximale": -1,
                  "elements": [{
                    "idUtilisateur": "fbzyaev1560",
                    "typeUtilisateurSite": "APPRENANT",
                    "idSite": "pnhrvbk128",
                    "nomSite": "Algorithmes et structures de données pour l'ingénierie",
                    "codeCours": "GLO-2100",
                    "siteAccessible": true,
                    "hasFonctionnalitePublierResultatsSite": true,
                    "nbResultatsPublies": 2,
                    "nbResultats": 5,
                    "ponderationCumuleePubliee": {"valeur": 43.0},
                    "noteCumuleePubliee": {"valeur": 42.16},
                    "coteProjetee": "A_PLUS"
                  }, {
                    "idUtilisateur": "fbzyaev1560",
                    "typeUtilisateurSite": "APPRENANT",
                    "idSite": "qhrddla256",
                    "nomSite": "Génie logiciel orienté objet",
                    "codeCours": "GLO-2004",
                    "siteAccessible": true,
                    "hasFonctionnalitePublierResultatsSite": true,
                    "nbResultatsPublies": 4,
                    "nbResultats": 8,
                    "ponderationCumuleePubliee": {"valeur": 43.0},
                    "noteCumuleePubliee": {"valeur": 38.68},
                    "coteProjetee": "A"
                  }]
                }
                """;

        ListeCours listeCours = JsonMapper.builder()
                .findAndAddModules()
                .build()
                .readValue(json, ListeCours.class);

        assertEquals(5, listeCours.nbResultatsTotal());
        assertEquals(-1, listeCours.positionPageSuivante());
        ListeCours.Element premierCours = listeCours.elements().getFirst();
        assertEquals("fbzyaev1560", premierCours.idUtilisateur());
        assertEquals("APPRENANT", premierCours.typeUtilisateurSite());
        assertEquals("pnhrvbk128", premierCours.idSite());
        assertEquals("Algorithmes et structures de données pour l'ingénierie", premierCours.nomSite());
        assertEquals("GLO-2100", premierCours.codeCours());
        assertEquals(true, premierCours.siteAccessible());
        assertEquals(true, premierCours.hasFonctionnalitePublierResultatsSite());
        assertEquals(2, premierCours.nbResultatsPublies());
        assertEquals(5, premierCours.nbResultats());
        assertEquals(43.0, premierCours.ponderationCumuleePubliee().valeur());
        assertEquals(42.16, premierCours.noteCumuleePubliee().valeur());
        assertEquals("A_PLUS", premierCours.coteProjetee());

        ListeCours.Element deuxiemeCours = listeCours.elements().get(1);
        assertEquals("qhrddla256", deuxiemeCours.idSite());
        assertEquals("GLO-2004", deuxiemeCours.codeCours());
        assertEquals(43.0, deuxiemeCours.ponderationCumuleePubliee().valeur());
        assertEquals(38.68, deuxiemeCours.noteCumuleePubliee().valeur());
        assertEquals("A", deuxiemeCours.coteProjetee());
    }
}