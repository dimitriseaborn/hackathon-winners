package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListeSessionTest {
    @Test
    void deserializesSessionsAndPagination() throws Exception {
        String json = """
                {
                  "position": 0,
                  "nbResultatsCourant": 4,
                  "nbResultatsTotal": 4,
                  "positionPageSuivante": -1,
                  "positionMaximale": -1,
                  "elements": [{
                    "nomSession": "Hiver 2027",
                    "codeSession": "H27"
                  }, {
                    "nomSession": "Automne 2026",
                    "codeSession": "A26"
                  }, {
                    "nomSession": "Hiver 2026",
                    "codeSession": "H26"
                  }, {
                    "nomSession": "Automne 2025",
                    "codeSession": "A25"
                  }]
                }
                """;

        ListeSession listeSession = JsonMapper.builder()
                .findAndAddModules()
                .build()
                .readValue(json, ListeSession.class);

        assertEquals(4, listeSession.nbResultatsTotal());
        assertEquals(-1, listeSession.positionPageSuivante());
        assertEquals(4, listeSession.elements().size());
        ListeSession.Element premiereSession = listeSession.elements().getFirst();
        assertEquals("Hiver 2027", premiereSession.nomSession());
        assertEquals("H27", premiereSession.codeSession());
        ListeSession.Element derniereSession = listeSession.elements().getLast();
        assertEquals("Automne 2025", derniereSession.nomSession());
        assertEquals("A25", derniereSession.codeSession());
    }
}