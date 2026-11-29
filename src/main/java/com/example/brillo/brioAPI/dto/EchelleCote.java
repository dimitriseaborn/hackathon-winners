package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record EchelleCote(
        @JsonProperty("position") int position,
        @JsonProperty("nbResultatsCourant") int nbResultatsCourant,
        @JsonProperty("nbResultatsTotal") int nbResultatsTotal,
        @JsonProperty("positionPageSuivante") int positionPageSuivante,
        @JsonProperty("positionMaximale") int positionMaximale,
        @JsonProperty("elements") List<Element> elements
) {
    public record Element(
            @JsonProperty("idBareme") String idBareme,
            @JsonProperty("codeCours") String codeCours,
            @JsonProperty("modeNotation") String modeNotation,
            @JsonProperty("cotes") List<Cote> cotes
    ) {
    }

    public record Cote(
            @JsonProperty("cote") String cote,
            @JsonProperty("noteMinimale") ValeurNote noteMinimale,
            @JsonProperty("noteMaximale") ValeurNote noteMaximale
    ) {
    }

    public record ValeurNote(@JsonProperty("valeur") double valeur) {
    }
}