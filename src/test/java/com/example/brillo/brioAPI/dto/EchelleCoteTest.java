package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EchelleCoteTest {
    @Test
    void deserializesGradeScaleAndBounds() throws Exception {
        String json = """
                {
                  "position": 0,
                  "nbResultatsCourant": 1,
                  "nbResultatsTotal": 1,
                  "positionPageSuivante": -1,
                  "positionMaximale": -1,
                  "elements": [{
                    "idBareme": "pnhrvbk153",
                    "codeCours": "GLO-2100",
                    "modeNotation": "LETTRE",
                    "cotes": [{
                      "cote": "A_PLUS",
                      "noteMinimale": {"valeur": 90.0},
                      "noteMaximale": {"valeur": 100.0}
                    }, {
                      "cote": "E",
                      "noteMinimale": {"valeur": 0.0},
                      "noteMaximale": {"valeur": 59.99}
                    }]
                  }]
                }
                """;

        EchelleCote echelleCote = JsonMapper.builder()
                .findAndAddModules()
                .build()
                .readValue(json, EchelleCote.class);

        assertEquals(1, echelleCote.nbResultatsTotal());
        assertEquals(-1, echelleCote.positionPageSuivante());
        EchelleCote.Element echelle = echelleCote.elements().getFirst();
        assertEquals("pnhrvbk153", echelle.idBareme());
        assertEquals("GLO-2100", echelle.codeCours());
        assertEquals("LETTRE", echelle.modeNotation());
        assertEquals("A_PLUS", echelle.cotes().getFirst().cote());
        assertEquals(90.0, echelle.cotes().getFirst().noteMinimale().valeur());
        assertEquals(100.0, echelle.cotes().getFirst().noteMaximale().valeur());
        EchelleCote.Cote derniereCote = echelle.cotes().getLast();
        assertEquals("E", derniereCote.cote());
        assertEquals(0.0, derniereCote.noteMinimale().valeur());
        assertEquals(59.99, derniereCote.noteMaximale().valeur());
    }
}