package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.*;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.MessageFormat;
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

    public ListeCours getListeCours(String session) {
        return sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sommairessitescredites?idutilisateur={0}&codesession={2}&idorganisation={1}&inclurerelations=relationEnseignants&incluresitestravail=true", userID, ulavalID, session))),
                ListeCours.class
        );
    }

    public ListeEvaluations getListeEvaluations(String idCour) {
        return sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sites/{0}/evaluations/?sommativesPonderation=false", idCour))),
                ListeEvaluations.class
        );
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
