package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.*;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.MessageFormat;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public class API {
    private HttpClient client;
    private Config config;
    private AtomicReference<String> token;
    private String ulavalID;
    private UserInfo userInfo;
    private String userID;

    public API(AtomicReference<String> token) {
        this.client = HttpClient.newHttpClient();
        this.token = token;
        this.config = sendRequest(HttpRequest.newBuilder().uri(URI.create("https://www.brioeducation.ca/config.json")).GET(), Config.class);
        this.ulavalID = config.idPartenaireParSlug().get("universite-laval");
        this.userInfo = sendRequest(HttpRequest.newBuilder().uri(URI.create("https://identites.brioeducation.ca/auth/oauth2/userinfo/")).GET(), UserInfo.class);
        this.userID = userInfo.identite().idUtilisateur();
    }

    public UserInfo getUserInfo() {
        return userInfo;
    }

    public List<Cours> getListeCours(String session) {
        ListeCours listeCours =  sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sites/-/resultats?idutilisateur={0}&codesession={2}&idorganisation={1}", userID, ulavalID, session))),
                ListeCours.class
        );
        //todo dimitri modifier noteActuelle par element.noteCumuleePubliee().valeur()
        List<Cours> cours = creerCours(listeCours);
        cours.stream()
                .filter(cour -> cour.getId() != null && !cour.getId().isBlank())
                .forEach(cour -> cour.ajouterRemises(getListeEvaluations(cour.getId())));
        return cours;
    }

    public List<Evaluation> getListeEvaluations(String idCour) {
        if (idCour == null || idCour.isBlank()) {
            return List.of();
        }

        ListeEvaluations evaluations = sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sites/{0}/evaluations/?sommativesPonderation=false", idCour))),
                ListeEvaluations.class
        );

        return creerEvaluations(evaluations);
    }

    static List<Cours> creerCours(ListeCours listeCours) {
        if (listeCours == null || listeCours.elements() == null) {
            return List.of();
        }

        return listeCours.elements().stream()
                .filter(Objects::nonNull)
                .map(element -> new Cours(element.idSite(), element.nomSite(), 0, 0))
                .toList();
    }

    static List<Evaluation> creerEvaluations(ListeEvaluations evaluations) {
        if (evaluations == null || evaluations.elements() == null) {
            return List.of();
        }

        return evaluations.elements().stream()
                .filter(Objects::nonNull)
                .map(element -> {
                    var periode = element.periodeDisponibiliteEffective();
                    var horodateFin = periode == null ? null : periode.horodateFin();
                    var ponderation = element.ponderation();
                    return new Evaluation(
                            element.idEvaluation(),
                            element.titre(),
                            horodateFin == null ? null : horodateFin.toLocalDateTime(),
                            ponderation == null ? 0 : ponderation.valeur());
                })
                .toList();
    }


    public EvaluationsDetails getEvaluationDetails(String idEvaluation) {
        return sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sites/-/evaluations/{0}/{1}/obtenirresultatevaluationapprenant", idEvaluation, this.userID))),
                EvaluationsDetails.class
        );
    }



    private <T> T sendRequest(HttpRequest.Builder requestBuilder, Class<T> targetType) {
        HttpRequest request = requestBuilder.setHeader("Authorization", token.get()).build();
        try {
            HttpResponse<T> response = client.send(request, new JsonBodyHandler<>(targetType));
            return response.body();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }


}
