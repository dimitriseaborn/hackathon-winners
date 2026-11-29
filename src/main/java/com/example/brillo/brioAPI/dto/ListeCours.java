package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ListeCours(
        @JsonProperty("position") int position,
        @JsonProperty("nbResultatsCourant") int nbResultatsCourant,
        @JsonProperty("nbResultatsTotal") int nbResultatsTotal,
        @JsonProperty("positionPageSuivante") int positionPageSuivante,
        @JsonProperty("positionMaximale") int positionMaximale,
        @JsonProperty("elements") List<Element> elements
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Element(
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("typeUtilisateurSite") String typeUtilisateurSite,
            @JsonProperty("idSite") String idSite,
            @JsonProperty("nomSite") String nomSite,
            @JsonProperty("codeCours") String codeCours,
            @JsonProperty("siteAccessible") boolean siteAccessible,
            @JsonProperty("hasFonctionnalitePublierResultatsSite") boolean hasFonctionnalitePublierResultatsSite,
            @JsonProperty("nbResultatsPublies") int nbResultatsPublies,
            @JsonProperty("nbResultats") int nbResultats,
            @JsonProperty("ponderationCumuleePubliee") ValeurNote ponderationCumuleePubliee,
            @JsonProperty("noteCumuleePubliee") ValeurNote noteCumuleePubliee,
            @JsonProperty("coteProjetee") String coteProjetee
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ValeurNote(@JsonProperty("valeur") double valeur) {
    }
}