package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserInfo(
        @JsonProperty("sub") String sub,
        @JsonProperty("name") String name,
        @JsonProperty("preferred_username") String preferredUsername,
        @JsonProperty("zoneInfo") String zoneInfo,
        @JsonProperty("locale") String locale,
        @JsonProperty("updated_at") OffsetDateTime updatedAt,
        @JsonProperty("aud") List<String> aud,
        @JsonProperty("identite") Identite identite
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Identite(
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("identifiantConnexion") String identifiantConnexion,
            @JsonProperty("idCompte") String idCompte,
            @JsonProperty("nomAffichage") String nomAffichage,
            @JsonProperty("utilisateur") Utilisateur utilisateur,
            @JsonProperty("affectationsEffectives") List<AffectationEffective> affectationsEffectives,
            @JsonProperty("sommaireUnitesLiees") List<SommaireUniteLiee> sommaireUnitesLiees
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Utilisateur(
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("typeUtilisateur") String typeUtilisateur,
            @JsonProperty("comptes") List<Compte> comptes,
            @JsonProperty("infoPersonne") InfoPersonne infoPersonne,
            @JsonProperty("langue") String langue,
            @JsonProperty("locale") String locale,
            @JsonProperty("fuseauHoraire") String fuseauHoraire,
            @JsonProperty("idsUnitesOrganisationsLiees") List<String> idsUnitesOrganisationsLiees,
            @JsonProperty("utilisateurOrganisations") List<UtilisateurOrganisation> utilisateurOrganisations,
            @JsonProperty("suiviModifications") SuiviModifications suiviModifications
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Compte(
            @JsonProperty("idCompte") String idCompte,
            @JsonProperty("typeCompte") String typeCompte,
            @JsonProperty("idFournisseurConnexion") String idFournisseurConnexion,
            @JsonProperty("identifiantsConnexion") List<IdentifiantConnexion> identifiantsConnexion,
            @JsonProperty("actif") Boolean actif,
            @JsonProperty("suspendu") Boolean suspendu,
            @JsonProperty("horodateActivation") OffsetDateTime horodateActivation
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IdentifiantConnexion(@JsonProperty("identifiant") String identifiant) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record InfoPersonne(
            @JsonProperty("certifie") Boolean certifie,
            @JsonProperty("prenom") String prenom,
            @JsonProperty("nom") String nom,
            @JsonProperty("courrielPrincipal") String courrielPrincipal,
            @JsonProperty("consentement") Boolean consentement
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UtilisateurOrganisation(
            @JsonProperty("idUtilisateurOrganisation") String idUtilisateurOrganisation,
            @JsonProperty("idUtilisateur") String idUtilisateur,
            @JsonProperty("idUniteOrganisation") String idUniteOrganisation,
            @JsonProperty("idExterne") String idExterne,
            @JsonProperty("numeroDossier") String numeroDossier,
            @JsonProperty("nom") String nom,
            @JsonProperty("prenom") String prenom,
            @JsonProperty("courriel") String courriel,
            @JsonProperty("employe") Boolean employe,
            @JsonProperty("suiviModifications") SuiviModifications suiviModifications
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SuiviModifications(
            @JsonProperty("horodateCreation") OffsetDateTime horodateCreation,
            @JsonProperty("horodateModification") OffsetDateTime horodateModification,
            @JsonProperty("idCreateur") String idCreateur,
            @JsonProperty("idDernierAuteur") String idDernierAuteur,
            @JsonProperty("numeroChangement") Long numeroChangement
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AffectationEffective(
            @JsonProperty("idRole") String idRole,
            @JsonProperty("typeRessource") String typeRessource,
            @JsonProperty("idRessource") String idRessource
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SommaireUniteLiee(
            @JsonProperty("id") String id,
            @JsonProperty("nom") String nom,
            @JsonProperty("nomAbrege") String nomAbrege,
            @JsonProperty("logoUnite") Fichier logoUnite,
            @JsonProperty("logoMatricielUnite") Fichier logoMatricielUnite
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Fichier(
            @JsonProperty("idFichier") String idFichier,
            @JsonProperty("urlFichier") String urlFichier
    ) {
    }
}