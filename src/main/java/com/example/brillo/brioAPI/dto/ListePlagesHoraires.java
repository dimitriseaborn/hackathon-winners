package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;

public record ListePlagesHoraires(
        @JsonProperty("element") Element element
) {
    public record Element(
            @JsonProperty("plagesHoraires") List<PlageHoraire> plagesHoraires,
            @JsonProperty("plagesHorairesConnexes") List<PlagesHorairesConnexes> plagesHorairesConnexes
    ) {
    }

    public record PlageHoraire(
            @JsonProperty("type") String type,
            @JsonProperty("periode") Periode periode,
            @JsonProperty("jour") String jour,
            @JsonProperty("heureDebut") String heureDebut,
            @JsonProperty("heureFin") String heureFin,
            @JsonProperty("lieu") String lieu,
            @JsonProperty("local") String local,
            @JsonProperty("adresseComplete") String adresseComplete
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Periode(
            @JsonProperty("horodateDebut") OffsetDateTime horodateDebut,
            @JsonProperty("horodateFin") OffsetDateTime horodateFin
    ) {
    }

    public record PlagesHorairesConnexes(
            @JsonProperty("codeGroupeExterne") String codeGroupeExterne,
            @JsonProperty("plagesHoraires") List<PlageHoraire> plagesHoraires
    ) {
    }
}