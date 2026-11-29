package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;
@JsonIgnoreProperties(ignoreUnknown = true)
public record EvaluationsDetails(
        @JsonProperty("element") Element element,
        @JsonProperty("idUtilisateur") String idUtilisateur,
        @JsonProperty("notes") List<NoteEvaluation> notes,
        @JsonProperty("notePourcentage") ValeurNote notePourcentage,
        @JsonProperty("notePourcentageAjustee") ValeurNote notePourcentageAjustee,
        @JsonProperty("statutPublication") String statutPublication,
        @JsonProperty("datePublication") OffsetDateTime datePublication,
        @JsonProperty("prenomUtilisateurPublication") String prenomUtilisateurPublication,
        @JsonProperty("nomUtilisateurPublication") String nomUtilisateurPublication,
        @JsonProperty("nombreFichiersRetroaction") int nombreFichiersRetroaction,
        @JsonProperty("hasFichiersRetroaction") boolean hasFichiersRetroaction,
        @JsonProperty("nombreFichiersRemis") int nombreFichiersRemis,
        @JsonProperty("noteCalculStatistiqueExclus") boolean noteCalculStatistiqueExclus,
        @JsonProperty("autorisations") Autorisations autorisations,
        @JsonProperty("hasCommentaireRetroaction") boolean hasCommentaireRetroaction,
        @JsonProperty("resultatEquipeApprenant") ResultatEquipeApprenant resultatEquipeApprenant
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Element(
            @JsonProperty("utilisateur") Utilisateur utilisateur
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Utilisateur(
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("prenom") String prenom,
            @JsonProperty("nom") String nom,
            @JsonProperty("courriel") String courriel,
            @JsonProperty("numeroDossier") String numeroDossier,
            @JsonProperty("typeUtilisateurSite") String typeUtilisateurSite
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NoteEvaluation(
            @JsonProperty("idResultatMethodeCorrection") String idResultatMethodeCorrection,
            @JsonProperty("idMethodeCorrection") String idMethodeCorrection,
            @JsonProperty("idApprenant") String idApprenant,
            @JsonProperty("note") ValeurNote note,
            @JsonProperty("notePourcentage") ValeurNote notePourcentage,
            @JsonProperty("notePonderee") ValeurNote notePonderee,
            @JsonProperty("noteAjustee") ValeurNote noteAjustee,
            @JsonProperty("typeMethodeCorrection") String typeMethodeCorrection,
            @JsonProperty("resultatsCriteresMethodeCorrectionEvaluation") List<CritereEvaluation> resultatsCriteresMethodeCorrectionEvaluation
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CritereEvaluation(
            @JsonProperty("idResultatMethodeCorrectionApprenant") String idResultatMethodeCorrectionApprenant,
            @JsonProperty("idCritereMethodeCorrectionEvaluation") String idCritereMethodeCorrectionEvaluation,
            @JsonProperty("critere") String critere,
            @JsonProperty("ordre") Integer ordre,
            @JsonProperty("note") ValeurNote note
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ValeurNote(@JsonProperty("valeur") double valeur) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Autorisations(
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("actionsAutorisees") List<String> actionsAutorisees
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResultatEquipeApprenant(
            @JsonProperty("idEquipe") String idEquipe,
            @JsonProperty("nom") String nom
    ) {
    }
}