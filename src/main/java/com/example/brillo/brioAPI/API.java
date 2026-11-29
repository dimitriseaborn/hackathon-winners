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
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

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

    public  EchelleCote getEchelleCote(String idCour) {
        return sendRequest(HttpRequest.newBuilder()
                .uri(URI.create(MessageFormat.format("https://apis.brioeducation.ca/sites/sites/{0}/baremesnotation:rechercher", idCour))).GET(), EchelleCote.class);
    }

    public ListeSession getSessions() {
        return sendRequest(HttpRequest.newBuilder()
                .uri(URI.create(MessageFormat.format("https://apis.brioeducation.ca/sites/sessions?idutilisateur={0}&idorganisation={1}", userID, ulavalID)))
                        .GET(),
                ListeSession.class
        );
    }

    public List<Cours> getListeCours(String session, Consumer<String> warnings) {
        ListeCours listeCours =  sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sites/-/resultats?idutilisateur={0}&codesession={2}&idorganisation={1}", userID, ulavalID, session))),
                ListeCours.class
        );
        List<Cours> cours = creerCours(listeCours);
        cours.stream()
                .filter(cour -> cour.getId() != null && !cour.getId().isBlank())
                .forEach(cour -> cour.ajouterRemises(getListeEvaluations(cour.getId(), cour.getNom(), warnings)));
        return cours;
    }

    static List<Cours> creerCours(ListeCours reponse) {
        if (reponse == null || reponse.elements() == null) {
            return List.of();
        }
        return reponse.elements().stream()
                .filter(Objects::nonNull)
                .map(element -> new Cours(element.idSite(), element.nomSite(),
                        element.noteCumuleePubliee() == null ? 0 : element.noteCumuleePubliee().valeur(), 0))
                .toList();
    }

    public List<Evaluation> getListeEvaluations(String idCour, String nomCours, Consumer<String> warnings) {
        if (idCour == null || idCour.isBlank()) {
            return List.of();
        }

        ListeEvaluations evaluations = sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sites/{0}/evaluations/?sommativesPonderation=false", idCour))),
                ListeEvaluations.class
        );
        if (evaluations == null || evaluations.elements() == null) {
            return List.of();
        }
        return mapEvaluations(evaluations.elements(), nomCours, warnings);
    }

    static List<Cours> creerCours(ListeCours listeCours) {
        if (listeCours == null || listeCours.elements() == null) {
            return List.of();
        }

        return listeCours.elements().stream()
                .filter(Objects::nonNull)
                .map(element -> new Cours(
                        element.idSite(),
                        element.nomSite(),
                        element.codeCours(),
                        element.noteCumuleePubliee() == null ? 0 : element.noteCumuleePubliee().valeur(),
                        0))
                .toList();
    }

    static List<Evaluation> creerEvaluations(ListeEvaluations evaluations) {
        if (evaluations == null || evaluations.elements() == null) {
            return List.of();
        }

        return evaluations.elements().stream()
                .filter(Objects::nonNull)
                .map(API::toEvaluation)
                .toList();
    }

    static List<Evaluation> mapEvaluations(List<ListeEvaluations.Element> elements, String nomCours,
                                           Consumer<String> warnings) {
        if (elements == null) {
            return List.of();
        }
        List<Evaluation> evaluations = new ArrayList<>();
        if (elements == null) {
            return evaluations;
        }
        for (ListeEvaluations.Element element : elements) {
            if (element == null) {
                continue;
            }
            try {
                if (evaluationDates(element).end() == null) {
                    throw new IllegalArgumentException("L'évaluation « " + element.titre()
                            + " » ne possède aucune date de fin.");
                }
                evaluations.add(toEvaluation(element));
            } catch (RuntimeException exception) {
                String nomEvaluation = element == null || element.titre() == null ? "sans nom" : element.titre();
                String raison = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
                if (warnings != null) {
                    warnings.accept("Cours « " + nomCours + " », évaluation « " + nomEvaluation
                            + " » ignorée : " + raison);
                }
            }
        }
        return evaluations;
    }

    static Evaluation toEvaluation(ListeEvaluations.Element element) {
        if (element == null) {
            throw new IllegalArgumentException("L'évaluation ne peut pas être nulle.");
        }
        EvaluationDates dates = evaluationDates(element);
        double ponderation = element.ponderation() == null ? 0 : element.ponderation().valeur();
        return new Evaluation(element.idEvaluation(), element.titre(),
                dates.start() == null ? null : dates.start().toLocalDateTime(),
                dates.end() == null ? null : dates.end().toLocalDateTime(), ponderation);
    }

    private static EvaluationDates evaluationDates(ListeEvaluations.Element element) {
        ListeEvaluations.PeriodeEvaluation periode = element.periodeDisponibiliteEffective();
        if (periode != null && periode.horodateFin() != null) {
            return new EvaluationDates(periode.horodateDebut(), periode.horodateFin());
        }

        if (element.parametresEvaluationGroupe() != null) {
            for (ListeEvaluations.ParametresEvaluationGroupe groupe : element.parametresEvaluationGroupe()) {
                if (groupe == null) {
                    continue;
                }
                ListeEvaluations.PeriodeEvaluation periodeGroupe = groupe.periodeEvaluation();
                if (periodeGroupe != null && periodeGroupe.horodateFin() != null) {
                    return new EvaluationDates(periodeGroupe.horodateDebut(), periodeGroupe.horodateFin());
                }
                if (groupe.horodateRemise() != null) {
                    return new EvaluationDates(null, groupe.horodateRemise());
                }
            }
        }

        return new EvaluationDates(null, null);
    }

    private record EvaluationDates(OffsetDateTime start, OffsetDateTime end) {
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
