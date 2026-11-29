package com.example.brillo.brioAPI.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;
@JsonIgnoreProperties(ignoreUnknown = true)
public record Config(
        @JsonProperty("AIDE_ACCUEIL_URL") String aideAccueilUrl,
        @JsonProperty("UI_URL") String uiUrl,
        @JsonProperty("COOKIES") Cookies cookies,
        @JsonProperty("DOMAINES_AUTORISES_PRODUCTION_WEB") List<String> domainesAutorisesProductionWeb,
        @JsonProperty("EPIC_AFFICHER_DEFAUT") String epicAfficherDefaut,
        @JsonProperty("EPIC_AFFICHER_ENA2-32312") String epicAfficherEna232312,
        @JsonProperty("EPIC_AFFICHER_ENA2-47790") String epicAfficherEna247790,
        @JsonProperty("EPIC_AFFICHER_P446-210-consultation") String epicAfficherP446210Consultation,
        @JsonProperty("EPIC_AFFICHER_P446-458") String epicAfficherP446458,
        @JsonProperty("EPIC_AFFICHER_P503-149") String epicAfficherP503149,
        @JsonProperty("EPIC_AFFICHER_P508-117") String epicAfficherP508117,
        @JsonProperty("EPIC_AFFICHER_P508-133") String epicAfficherP508133,
        @JsonProperty("EPIC_AFFICHER_P508-141") String epicAfficherP508141,
        @JsonProperty("EPIC_AFFICHER_P508-154") String epicAfficherP508154,
        @JsonProperty("EPIC_AFFICHER_P508-157") String epicAfficherP508157,
        @JsonProperty("EPIC_AFFICHER_P508-161") String epicAfficherP508161,
        @JsonProperty("EPIC_AFFICHER_P508-164") String epicAfficherP508164,
        @JsonProperty("EPIC_AFFICHER_P551-82") String epicAfficherP55182,
        @JsonProperty("EPIC_AFFICHER_P554-66") String epicAfficherP55466,
        @JsonProperty("EPIC_AFFICHER_P565-4") String epicAfficherP5654,
        @JsonProperty("EPIC_AFFICHER_P565-12") String epicAfficherP56512,
        @JsonProperty("EPIC_AFFICHER_P565-15") String epicAfficherP56515,
        @JsonProperty("EPIC_AFFICHER_P565-18") String epicAfficherP56518,
        @JsonProperty("EPIC_AFFICHER_P565-19") String epicAfficherP56519,
        @JsonProperty("EPIC_AFFICHER_P565-39") String epicAfficherP56539,
        @JsonProperty("EPIC_AFFICHER_P565-40") String epicAfficherP56540,
        @JsonProperty("EPIC_AFFICHER_P565-61") String epicAfficherP56561,
        @JsonProperty("EPIC_AFFICHER_P565-66") String epicAfficherP56566,
        @JsonProperty("EPIC_AFFICHER_P565-77") String epicAfficherP56577,
        @JsonProperty("EPIC_AFFICHER_P565-80") String epicAfficherP56580,
        @JsonProperty("EPIC_AFFICHER_P565-81") String epicAfficherP56581,
        @JsonProperty("EPIC_AFFICHER_P565-83") String epicAfficherP56583,
        @JsonProperty("EPIC_AFFICHER_P580-18") String epicAfficherP58018,
        @JsonProperty("EPIC_AFFICHER_P580-62") String epicAfficherP58062,
        @JsonProperty("EPIC_AFFICHER_P580-79") String epicAfficherP58079,
        @JsonProperty("EPIC_AFFICHER_P580-88") String epicAfficherP58088,
        @JsonProperty("EPIC_AFFICHER_P580-106") String epicAfficherP580106,
        @JsonProperty("EPIC_AFFICHER_P580-107") String epicAfficherP580107,
        @JsonProperty("EPIC_AFFICHER_P580-132") String epicAfficherP580132,
        @JsonProperty("EPIC_AFFICHER_P580-133") String epicAfficherP580133,
        @JsonProperty("EPIC_AFFICHER_P580-175") String epicAfficherP580175,
        @JsonProperty("EPIC_AFFICHER_P580-180") String epicAfficherP580180,
        @JsonProperty("EPIC_AFFICHER_P580-198") String epicAfficherP580198,
        @JsonProperty("EPIC_AFFICHER_P580-211") String epicAfficherP580211,
        @JsonProperty("EPIC_AFFICHER_P580-212") String epicAfficherP580212,
        @JsonProperty("EPIC_AFFICHER_P580-229") String epicAfficherP580229,
        @JsonProperty("EPIC_AFFICHER_P580-232") String epicAfficherP580232,
        @JsonProperty("EPIC_AFFICHER_P580-242") String epicAfficherP580242,
        @JsonProperty("EPIC_AFFICHER_P580-253") String epicAfficherP580253,
        @JsonProperty("EPIC_AFFICHER_P580-256") String epicAfficherP580256,
        @JsonProperty("EPIC_AFFICHER_P580-260") String epicAfficherP580260,
        @JsonProperty("EPIC_AFFICHER_P580-268") String epicAfficherP580268,
        @JsonProperty("EPIC_AFFICHER_P580-271") String epicAfficherP580271,
        @JsonProperty("EPIC_AFFICHER_P580-274") String epicAfficherP580274,
        @JsonProperty("EPIC_AFFICHER_P580-375") String epicAfficherP580375,
        @JsonProperty("EPIC_AFFICHER_P584-2") String epicAfficherP5842,
        @JsonProperty("EPIC_AFFICHER_P629-5") String epicAfficherP6295,
        @JsonProperty("EPIC_AFFICHER_R10-70") String epicAfficherR1070,
        @JsonProperty("EPIC_AFFICHER_R10-116") String epicAfficherR10116,
        @JsonProperty("EST_PALIER_PROD") String estPalierProd,
        @JsonProperty("GTM_TRACKING_ID") String gtmTrackingId,
        @JsonProperty("GTM_EXTRA") String gtmExtra,
        @JsonProperty("ID_BACK_END") String idBackEnd,
        @JsonProperty("ID_PARTENAIRE_PAR_SLUG") Map<String, String> idPartenaireParSlug,
        @JsonProperty("INTERVAL_POLLING_MESSAGES_SYSTEME") int intervalPollingMessagesSysteme,
        @JsonProperty("OAUTH_CLIENT_ID") String oauthClientId,
        @JsonProperty("PARAMETRES_PAYSAFE") ParametresPaysafe parametresPaysafe,
        @JsonProperty("PARAMETRES_MATHJAX") ParametresMathjax parametresMathjax,
        @JsonProperty("REDIRECTIONS") List<Redirection> redirections,
        @JsonProperty("SERVICE_AUDIT_URL") String serviceAuditUrl,
        @JsonProperty("SERVICE_COMMUNICATIONS_URL") String serviceCommunicationsUrl,
        @JsonProperty("SERVICE_ENA1_URL") String serviceEna1Url,
        @JsonProperty("SERVICE_FICHIER_URL") String serviceFichierUrl,
        @JsonProperty("SERVICE_FORMATION_URL") String serviceFormationUrl,
        @JsonProperty("SERVICE_FORMATION_OPERATION_LONGUE_URL") String serviceFormationOperationLongueUrl,
        @JsonProperty("SERVICE_FORUM_URL") String serviceForumUrl,
        @JsonProperty("SERVICE_IDENTITE_URL") String serviceIdentiteUrl,
        @JsonProperty("SERVICE_PAIEMENT_URL") String servicePaiementUrl,
        @JsonProperty("SERVICE_QUESTIONNAIRE_URL") String serviceQuestionnaireUrl,
        @JsonProperty("SERVICE_RECHERCHE_URL") String serviceRechercheUrl,
        @JsonProperty("SERVICE_SITE_PROMO_URL") String serviceSitePromoUrl,
        @JsonProperty("SERVICE_SITE_URL") String serviceSiteUrl,
        @JsonProperty("SERVICE_LTI_URL") String serviceLtiUrl,
        @JsonProperty("SERVICE_UI_URL") String serviceUiUrl,
        @JsonProperty("SITE_ENA1_URL") String siteEna1Url,
        @JsonProperty("SERVICE_NOTIFICATIONS_EN_DIRECT_URL") String serviceNotificationsEnDirectUrl
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Cookies(
            @JsonProperty("sameSite") String sameSite,
            @JsonProperty("secure") boolean secure,
            @JsonProperty("dureeEnJoursPreferenceRgpd") int dureeEnJoursPreferenceRgpd
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParametresPaysafe(
            @JsonProperty("URL") String url,
            @JsonProperty("ENVIRONNEMENT") String environnement
    ) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParametresMathjax(@JsonProperty("URL") String url) {
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Redirection(
            @JsonProperty("avant") String avant,
            @JsonProperty("apres") String apres
    ) {
    }
}