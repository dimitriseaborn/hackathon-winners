package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ResultatsCours(
        @JsonProperty("element") Element element
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Element(
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("nombreResultatsObtenus") int nombreResultatsObtenus,
            @JsonProperty("nombreResultatsPonderesAVenir") int nombreResultatsPonderesAVenir,
            @JsonProperty("noteCumulee") ValeurNote noteCumulee,
            @JsonProperty("ponderationCumulee") ValeurNote ponderationCumulee,
            @JsonProperty("resultatsEvaluationsApprenantAbrege") List<ResultatEvaluation> resultatsEvaluationsApprenantAbrege
    ) {
        public double moyenneEnPourcentage() {
            if (noteCumulee == null || ponderationCumulee == null || ponderationCumulee.valeur() <= 0) {
                return 0;
            }
            return noteCumulee.valeur() / ponderationCumulee.valeur() * 100;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResultatEvaluation(
            @JsonProperty("idEvaluation") String idEvaluation,
            @JsonProperty("notePonderee") ValeurNote notePonderee,
            @JsonProperty("sommativePonderation") boolean sommativePonderation,
            @JsonProperty("formative") boolean formative,
            @JsonProperty("notePourcentage") ValeurNote notePourcentage,
            @JsonProperty("notePourcentageAjustee") ValeurNote notePourcentageAjustee,
            @JsonProperty("ponderation") ValeurNote ponderation,
            @JsonProperty("noteCalculStatistiqueExclus") boolean noteCalculStatistiqueExclus
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ValeurNote(@JsonProperty("valeur") double valeur) {
    }
}