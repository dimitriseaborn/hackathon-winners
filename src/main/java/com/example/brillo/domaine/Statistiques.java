package com.example.brillo.domaine;


import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Objects;
import java.util.LinkedHashMap;
import com.example.brillo.brioAPI.dto.EvaluationsDetails;

public class Statistiques {
    public record PointCourbe(LocalDate date, double toi, Double moyenneClasse) {}
    private List<Cours> cours;
    private LocalDate dateFinSession;
    private final Map<String, List<PointCourbe>> historique = new HashMap<>();
    private final Map<String, Double> objectifs = new HashMap<>();
    private final Map<String, EvaluationsDetails> detailsEvaluations;

    public Statistiques(List<Cours> cours, LocalDate dateFinSession) {
        this(cours, dateFinSession, Map.of());
    }

    public Statistiques(List<Cours> cours, LocalDate dateFinSession, Map<String, EvaluationsDetails> detailsEvaluations) {
        this.cours = new ArrayList<>(Objects.requireNonNull(cours));
        this.dateFinSession = Objects.requireNonNull(dateFinSession);
        this.detailsEvaluations = new HashMap<>(Objects.requireNonNull(detailsEvaluations));
    }

    public void setCours(List<Cours> cours){
        this.cours = new ArrayList<>(Objects.requireNonNull(cours, "La liste des cours ne peut pas être nulle.")
        );
    }

    public List<Cours> getCours() {
        return List.copyOf(cours);
    }

    public void setDateFinSession(LocalDate dateFinSession){
        this.dateFinSession = Objects.requireNonNull(dateFinSession, "La date de fin de session ne peut pas être nulle.");
    }

    public void setObjectif(String coursId, double objectif){
        getCours(coursId);
        validerNote(objectif);
        objectifs.put(coursId, objectif);
    }

    public boolean objectifDefini(String coursId) {
        return objectifDe(getCours(coursId)) >= 0;
    }

    public double objectif(String coursId) {
        return objectifDe(getCours(coursId));
    }


    public double moyenneCours(String coursId){
            Cours cours = getCours(coursId);
            double somme = 0;
            double poids = 0;
            for (Evaluation evaluation : evaluationsUniques(cours)) {
                Double note = notePubliee(evaluation.getId());
                if (note != null) {
                    somme += note* evaluation.getPonderation();
                    poids += evaluation.getPonderation();
                    double ponderation = evaluation.getPonderation();
                }
            }
            if (poids == 0) {
                return cours.getNoteActuelle();
            }
            return somme / poids;
    }

    public double moyenneTotale() {
        if (cours.isEmpty()) {
            return 0;
        }
        return cours.stream().mapToDouble(c -> moyenneCours(c.getId())).average().orElse(0);
    }

    public List<Evaluation> evaluationsNonNotees(String coursId) {
        return evaluationsUniques(getCours(coursId)).stream().filter(e -> notePubliee(e.getId()) == null).toList();
    }

    public long evaluationRestante() {
        return cours.stream().flatMap(c -> evaluationsUniques(c).stream()).filter(e -> !estFaite(e)).count();
    }

    public List<Cours> coursARisque() {
        return cours.stream().filter(c -> objectifDe(c) >= 0 && noteNecessaire(c.getId()).isEmpty()).toList();
    }

    public long joursRestants() {
        return Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), dateFinSession));
    }

    public List<Evaluation> evaluationsRestantes(String coursId) {
        return evaluationsUniques(getCours(coursId)).stream().filter(e -> !estFaite(e)).toList();
    }

    public long evaluationsTerminees(String coursId) {
        return evaluationsUniques(getCours(coursId)).stream().filter(this::estFaite).count();
    }



    public double simuler(String coursId, Map<String, Double> hypotheses) {
            Cours cours = getCours(coursId);
            Objects.requireNonNull(hypotheses, "Les hypothèses ne peuvent pas être nulles.");
            double sommePonderee = 0;
            double poidsTotal = 0;
            for (Evaluation evaluation : evaluationsUniques(cours)) {
                double ponderation = evaluation.getPonderation();
                poidsTotal += ponderation;
                Double note = notePubliee(evaluation.getId());
                if (note == null) {
                    note = estFaite(evaluation)?moyenneCours(coursId): hypotheses.getOrDefault(evaluation.getId(), 75.0);
                }
                validerNote(note);
                sommePonderee += note * ponderation;
            }
            if (poidsTotal == 0) {
                return moyenneCours(coursId);
            }
            return sommePonderee / poidsTotal;
    }

    public OptionalDouble noteNecessaire(String coursId) {
        Cours c = getCours(coursId);
        double objectif = objectifDe(c);
        if (objectif < 0) {
            return OptionalDouble.empty();
        }
        double poidsTotal = 0;
        double poidsNotes = 0;
        double somme = 0;
        for (Evaluation e : evaluationsUniques(c)) {
            poidsTotal += e.getPonderation();
            Double note = notePubliee(e.getId());
            if (note != null) {
                poidsNotes += e.getPonderation();
                somme += note * e.getPonderation();
            }
        }
        if (poidsTotal == 0) {
            return OptionalDouble.empty();
        }
        double poidsRestant = poidsTotal - poidsNotes;
        if (poidsRestant <= 0) {
            return somme / poidsTotal >= objectif ? OptionalDouble.of(0) : OptionalDouble.empty();
        }
        double requis = (objectif * poidsTotal - somme) / poidsRestant;
        if (!Double.isFinite(requis) || requis > 100) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(Math.max(0, requis));
    }

    public void enregistrerPoint(String coursId, Double moyenneClasse) {
        getCours(coursId);
        if (moyenneClasse != null) {
            validerNote(moyenneClasse);
        }
        historique.computeIfAbsent(coursId, k -> new ArrayList<>()).add(new PointCourbe(LocalDate.now(), moyenneCours(coursId), moyenneClasse));
    }

    public List<PointCourbe> courbeAvancement(String coursId) {
        getCours(coursId);
        return List.copyOf(historique.getOrDefault(coursId, List.of()));
    }

    private Cours getCours(String id) {
        return cours.stream().filter(c -> c.getId().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Cours introuvable: " + id));
    }

    private double objectifDe(Cours c) {
        Double choisi = objectifs.get(c.getId());
        return choisi != null ? choisi : c.getNoteEsperee();
    }

    private double poidsTotal(Cours cours) {
        return evaluationsUniques(cours).stream().mapToDouble(Evaluation::getPonderation).sum();
    }

    private double poidsAcquis(Cours cours) {
        return evaluationsUniques(cours).stream().filter(Evaluation::estTerminee).mapToDouble(Evaluation::getPonderation).sum();
    }

    private boolean estFaite(Evaluation e) {
        if (detailsEvaluations.containsKey(e.getId())) {
            return notePubliee(e.getId()) != null;
        }
        return e.estTerminee() || e.estEnRetard();
    }



    private void validerNote(double note) {
        if (!Double.isFinite(note) || note < 0 || note > 100) {
            throw new IllegalArgumentException(
                    "La note doit être comprise entre 0 et 100."
            );
        }
    }

    private List<Evaluation> evaluationsUniques(Cours cours) {
        Map<String, Evaluation> uniques = new LinkedHashMap<>();
        for (Evaluation evaluation : cours.getEvaluations()) {
            Evaluation existante = uniques.get(evaluation.getId());
            if (existante == null || (!existante.estConfiguree() && evaluation.estConfiguree())) {
                uniques.put(evaluation.getId(), evaluation);
            }
        }
        return new ArrayList<>(uniques.values());
    }

    private Double notePubliee(String evaluationId) {
        EvaluationsDetails details = detailsEvaluations.get(evaluationId);
        if (details == null) {
            return null;
        }
        if (details.notePourcentageAjustee() != null) {
            return details.notePourcentageAjustee().valeur();
        }
        if (details.notePourcentage() != null) {
            return details.notePourcentage().valeur();
        }
        return null;
    }


}
