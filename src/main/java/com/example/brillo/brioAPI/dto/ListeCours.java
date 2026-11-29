package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record ListeCours(
        @JsonProperty("position") int position,
        @JsonProperty("nbResultatsCourant") int nbResultatsCourant,
        @JsonProperty("nbResultatsTotal") int nbResultatsTotal,
        @JsonProperty("positionPageSuivante") int positionPageSuivante,
        @JsonProperty("positionMaximale") int positionMaximale,
        @JsonProperty("elements") List<Element> elements,
        @JsonProperty("elementsLies") ElementsLies elementsLies
) {
    public record Element(
            @JsonProperty("idSite") String idSite,
            @JsonProperty("idUniteOrganisation") String idUniteOrganisation,
            @JsonProperty("nomSite") String nomSite,
            @JsonProperty("typeSite") String typeSite,
            @JsonProperty("urlBandeau") String urlBandeau,
            @JsonProperty("groupeApprenantsPersonnalises") List<GroupeApprenantsPersonnalise> groupeApprenantsPersonnalises,
            @JsonProperty("typeUtilisateurSite") String typeUtilisateurSite,
            @JsonProperty("periodeParticipationSite") PeriodeParticipationSite periodeParticipationSite,
            @JsonProperty("idUtilisateurEnseignants") List<String> idUtilisateurEnseignants,
            @JsonProperty("affectations") List<JsonNode> affectations,
            @JsonProperty("idUtilisateurPublication") String idUtilisateurPublication,
            @JsonProperty("horodatePublication") OffsetDateTime horodatePublication,
            @JsonProperty("suiviModifications") SuiviModifications suiviModifications
    ) {
    }

    public record GroupeApprenantsPersonnalise(
            @JsonProperty("codeCours") String codeCours,
            @JsonProperty("nomCours") String nomCours,
            @JsonProperty("codeGroupe") String codeGroupe,
            @JsonProperty("isEnseignant") boolean isEnseignant
    ) {
    }

    public record PeriodeParticipationSite(
            @JsonProperty("horodateDebut") OffsetDateTime horodateDebut,
            @JsonProperty("horodateFin") OffsetDateTime horodateFin,
            @JsonProperty("statut") String statut,
            @JsonProperty("enToutTemps") boolean enToutTemps
    ) {
    }

    public record SuiviModifications(
            @JsonProperty("horodateCreation") OffsetDateTime horodateCreation,
            @JsonProperty("horodateModification") OffsetDateTime horodateModification,
            @JsonProperty("idCreateur") String idCreateur,
            @JsonProperty("idDernierAuteur") String idDernierAuteur,
            @JsonProperty("numeroChangement") Long numeroChangement
    ) {
    }

    public record ElementsLies(
            @JsonProperty("sites.SommairePersonne") Map<String, SommairePersonne> sommairePersonnes
    ) {
    }

    public record SommairePersonne(
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("prenom") String prenom,
            @JsonProperty("nom") String nom,
            @JsonProperty("courriel") String courriel,
            @JsonProperty("urlPhotoProfil") String urlPhotoProfil
    ) {
    }
}