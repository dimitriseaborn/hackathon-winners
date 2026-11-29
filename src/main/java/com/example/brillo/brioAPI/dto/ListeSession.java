package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record ListeSession(
        @JsonProperty("position") int position,
        @JsonProperty("nbResultatsCourant") int nbResultatsCourant,
        @JsonProperty("nbResultatsTotal") int nbResultatsTotal,
        @JsonProperty("positionPageSuivante") int positionPageSuivante,
        @JsonProperty("positionMaximale") int positionMaximale,
        @JsonProperty("elements") List<Element> elements
) {
    public record Element(
            @JsonProperty("nomSession") String nomSession,
            @JsonProperty("codeSession") String codeSession
    ) {
    }
}