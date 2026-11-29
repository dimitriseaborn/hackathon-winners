package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public record SommaireSite(
        @JsonProperty("element") Element element
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Element(
            @JsonProperty("idGroupeApprenantParDefaut") String idGroupeApprenantParDefaut,
            @JsonProperty("infosApprenant") InfosApprenant infosApprenant
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record InfosApprenant(
            @JsonProperty("idGroupeApprenantsCourant") String idGroupeApprenantsCourant
    ) {
    }
}