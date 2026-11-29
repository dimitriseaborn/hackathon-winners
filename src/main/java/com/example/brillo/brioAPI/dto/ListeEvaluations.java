package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;
@JsonIgnoreProperties(ignoreUnknown = true)
public record ListeEvaluations(
        @JsonProperty("position") int position,
        @JsonProperty("nbResultatsCourant") int nbResultatsCourant,
        @JsonProperty("nbResultatsTotal") int nbResultatsTotal,
        @JsonProperty("positionPageSuivante") int positionPageSuivante,
        @JsonProperty("positionMaximale") int positionMaximale,
        @JsonProperty("elements") List<Element> elements
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Element(
            @JsonProperty("idEvaluation") String idEvaluation,
            @JsonProperty("idSite") String idSite,
            @JsonProperty("titre") String titre,
            @JsonProperty("ponderation") Ponderation ponderation,
            @JsonProperty("titreAbrege") String titreAbrege,
            @JsonProperty("modeTravail") String modeTravail,
            @JsonProperty("gestionEquipes") boolean gestionEquipes,
            @JsonProperty("sommativePonderation") boolean sommativePonderation,
            @JsonProperty("sommativeNotePassage") boolean sommativeNotePassage,
            @JsonProperty("formative") boolean formative,
            @JsonProperty("typePeriodeEvaluation") String typePeriodeEvaluation,
            @JsonProperty("parametresEvaluationGroupe") List<ParametresEvaluationGroupe> parametresEvaluationGroupe,
            @JsonProperty("periodeDisponibiliteEffective") PeriodeEvaluation periodeDisponibiliteEffective,
            @JsonProperty("resultatsSaisis") boolean resultatsSaisis,
            @JsonProperty("estLieQuestionnaire") boolean estLieQuestionnaire,
            @JsonProperty("nbQuestions") int nbQuestions,
            @JsonProperty("aucuneQuestionNotee") boolean aucuneQuestionNotee,
            @JsonProperty("idListeElementsARemettre") String idListeElementsARemettre,
            @JsonProperty("possedeFichierRemis") boolean possedeFichierRemis,
            @JsonProperty("contribueSucces") boolean contribueSucces,
            @JsonProperty("contribueParticipation") boolean contribueParticipation,
            @JsonProperty("idEnsembleEquipes") String idEnsembleEquipes,
            @JsonProperty("nbMembresMinimum") Integer nbMembresMinimum,
            @JsonProperty("nbMembresMaximum") Integer nbMembresMaximum,
            @JsonProperty("typeCreationEquipe") String typeCreationEquipe
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Ponderation(@JsonProperty("valeur") double valeur) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParametresEvaluationGroupe(
            @JsonProperty("idEvaluation") String idEvaluation,
            @JsonProperty("idGroupe") String idGroupe,
            @JsonProperty("nomGroupe") String nomGroupe,
            @JsonProperty("periodeEvaluation") PeriodeEvaluation periodeEvaluation,
            @JsonProperty("horodateRemise") OffsetDateTime horodateRemise,
            @JsonProperty("lieu") String lieu
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PeriodeEvaluation(
            @JsonProperty("horodateDebut") OffsetDateTime horodateDebut,
            @JsonProperty("horodateFin") OffsetDateTime horodateFin,
            @JsonProperty("statut") String statut,
            @JsonProperty("enToutTemps") boolean enToutTemps
    ) {
    }
}