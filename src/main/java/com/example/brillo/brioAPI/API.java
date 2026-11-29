package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.*;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PlageHoraire;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.MessageFormat;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class API implements BrioAPI {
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
        for (Cours cour : cours) {
            if (cour.getId() == null || cour.getId().isBlank()) {
                continue;
            }
            cour.ajouterRemises(getListeEvaluations(cour.getId(), cour.getNom(), warnings));
            try {
                String idGroupe = getIdGroupeCourant(cour.getId());
                if (idGroupe == null || idGroupe.isBlank()) {
                    throw new IllegalStateException("groupe apprenant courant introuvable");
                }
                ajouterPlagesHoraires(cour, getListePlagesHoraires(cour.getId(), idGroupe), warnings);
            } catch (RuntimeException exception) {
                if (warnings != null) {
                    String reason = exception.getMessage();
                    if (reason == null || reason.isBlank()) {
                        reason = exception.getClass().getSimpleName();
                    }
                    warnings.accept("Cours « " + cour.getNom()
                            + " » : horaires de cours indisponibles (" + reason + ").");
                }
            }
        }
        return cours;
    }

    private String getIdGroupeCourant(String idCour) {
        SommaireSite sommaire = sendRequest(HttpRequest.newBuilder()
                        .uri(URI.create(MessageFormat.format(
                                "https://apis.brioeducation.ca/sites/sommairessites/{0}/", idCour))),
                SommaireSite.class);
        return idGroupeCourant(sommaire);
    }

    static String idGroupeCourant(SommaireSite sommaire) {
        if (sommaire == null || sommaire.element() == null) {
            return null;
        }
        SommaireSite.Element element = sommaire.element();
        if (element.infosApprenant() != null
                && element.infosApprenant().idGroupeApprenantsCourant() != null
                && !element.infosApprenant().idGroupeApprenantsCourant().isBlank()) {
            return element.infosApprenant().idGroupeApprenantsCourant();
        }
        return element.idGroupeApprenantParDefaut();
    }

    private ListePlagesHoraires getListePlagesHoraires(String idCour, String idGroupe) {
        ListePlagesHoraires response = sendRequest(HttpRequest.newBuilder()
                        .uri(URI.create(MessageFormat.format(
                                "https://apis.brioeducation.ca/sites/sites/{0}/plageshoraires?idgroupe={1}",
                                idCour, idGroupe))),
                ListePlagesHoraires.class);
        if (response == null || response.element() == null) {
            throw new IllegalStateException("réponse d'horaires absente");
        }
        return response;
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

    static void ajouterPlagesHoraires(Cours cours, ListePlagesHoraires response, Consumer<String> warnings) {
        if (cours == null || response == null || response.element() == null) {
            return;
        }

        List<ListePlagesHoraires.PlageHoraire> plages = new ArrayList<>();
        ListePlagesHoraires.Element element = response.element();
        if (element.plagesHoraires() != null) {
            plages.addAll(element.plagesHoraires());
        }
        if (element.plagesHorairesConnexes() != null) {
            element.plagesHorairesConnexes().stream()
                    .filter(Objects::nonNull)
                    .map(ListePlagesHoraires.PlagesHorairesConnexes::plagesHoraires)
                    .filter(Objects::nonNull)
                    .forEach(plages::addAll);
        }
        if (plages.isEmpty()) {
            if (warnings != null) {
                warnings.accept("Cours « " + cours.getNom() + " » : aucun horaire reçu de l'API.");
            }
            return;
        }

        List<PlageHoraire> mapped = new ArrayList<>();
        for (ListePlagesHoraires.PlageHoraire plage : plages) {
            if (plage == null) {
                continue;
            }
            try {
                if (plage.periode() == null || plage.periode().horodateDebut() == null
                        || plage.periode().horodateFin() == null) {
                    throw new IllegalArgumentException("période absente");
                }
                mapped.add(new PlageHoraire(plage.type(), plage.periode().horodateDebut(),
                        plage.periode().horodateFin(), toDayOfWeek(plage.jour()),
                        LocalTime.parse(plage.heureDebut()), LocalTime.parse(plage.heureFin()),
                        plage.lieu(), plage.local(), plage.adresseComplete()));
            } catch (RuntimeException exception) {
                if (warnings != null) {
                    warnings.accept("Cours « " + cours.getNom() + " » : une plage horaire invalide a été ignorée.");
                }
            }
        }
        cours.ajouterPlagesHoraires(mapped);
    }

    private static DayOfWeek toDayOfWeek(String jour) {
        if (jour == null) {
            throw new IllegalArgumentException("jour absent");
        }
        return switch (jour.trim().toUpperCase(Locale.ROOT)) {
            case "LUNDI", "MONDAY" -> DayOfWeek.MONDAY;
            case "MARDI", "TUESDAY" -> DayOfWeek.TUESDAY;
            case "MERCREDI", "WEDNESDAY" -> DayOfWeek.WEDNESDAY;
            case "JEUDI", "THURSDAY" -> DayOfWeek.THURSDAY;
            case "VENDREDI", "FRIDAY" -> DayOfWeek.FRIDAY;
            case "SAMEDI", "SATURDAY" -> DayOfWeek.SATURDAY;
            case "DIMANCHE", "SUNDAY" -> DayOfWeek.SUNDAY;
            default -> throw new IllegalArgumentException("jour inconnu");
        };
    }

    static List<Evaluation> mapEvaluations(List<ListeEvaluations.Element> elements, String nomCours,
                                           Consumer<String> warnings) {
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
        Evaluation evaluation = new Evaluation(element.idEvaluation(), element.titre(),
                dates.start() == null ? null : dates.start().toLocalDateTime(),
                dates.end() == null ? null : dates.end().toLocalDateTime(), ponderation,
                element.sommativePonderation());
        evaluation.configurer(defaultEstimatedMinutes(evaluation.getPonderation()), 0);
        return evaluation;
    }

    private static int defaultEstimatedMinutes(double ponderation) {
        double normalizedWeight = Math.max(0, ponderation) / 10.0;
        return Math.max(180, (int) Math.round(180 * Math.sqrt(normalizedWeight)));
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


    public ResultatsCours getResultatsCours(String idCours) {
        if (idCours == null || idCours.isBlank()) {
            return null;
        }
        return sendRequest(
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                MessageFormat.format("https://apis.brioeducation.ca/sites/sites/{0}/resultats/{1}", idCours, this.userID)))
                        .GET(),
                ResultatsCours.class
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
