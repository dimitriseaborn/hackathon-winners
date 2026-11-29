package com.example.brillo.domaine;

import com.example.brillo.brioAPI.dto.ResultatsCours;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Objects;
import java.util.LinkedHashMap;

public class Statistiques {
    public record PointCourbe(LocalDate date, double toi, Double moyenneClasse) {}
    private List<Cours> cours;
    private LocalDate dateFinSession;
    private final Map<String, List<PointCourbe>> historique = new HashMap<>();
    private final Map<String, Double> objectifs = new HashMap<>();
    private final Map<String, ResultatsCours.Element> resultatsCours;

    public Statistiques(List<Cours> cours, LocalDate dateFinSession) {
        this(cours, dateFinSession, Map.of());
    }

    public Statistiques(List<Cours> cours, LocalDate dateFinSession, Map<String, ResultatsCours.Element> resultatsCours) {
        this.cours = new ArrayList<>(Objects.requireNonNull(cours));
        this.dateFinSession = Objects.requireNonNull(dateFinSession);
        this.resultatsCours = new HashMap<>(Objects.requireNonNull(resultatsCours));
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
        ResultatsCours.Element resultats = resultatsCours.get(coursId);
        if (resultats == null || resultats.noteCumulee() == null || resultats.ponderationCumulee() == null
                || resultats.ponderationCumulee().valeur() <= 0) {
            return 0;
        }
        return resultats.noteCumulee().valeur() / resultats.ponderationCumulee().valeur() * 100;
    }

    public double moyenneTotale() {
        if (cours.isEmpty()) {
            return 0;
        }
        return cours.stream().mapToDouble(c -> moyenneCours(c.getId())).average().orElse(0);
    }

    public long evaluationRestante(){
        return cours.stream().flatMap(c -> evaluationsUniques(c).stream()).filter(e -> !e.estTerminee()).count();
    }

    public List<Cours> coursARisque() {
        return cours.stream().filter(c -> noteNecessaire(c.getId()).isEmpty()).toList();
    }

    public long joursRestants() {
        return Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), dateFinSession));
    }

    public List<Evaluation> evaluationsRestantes(String coursId) {
        return evaluationsUniques(getCours(coursId)).stream().filter(e -> !e.estTerminee()).toList();
    }

    public long evaluationsTerminees(String coursId) {
        return evaluationsUniques(getCours(coursId)).stream().filter(Evaluation::estTerminee).count();
    }

    public double simuler(String coursId, Map<String, Double> hypotheses) {
            Cours cours = getCours(coursId);
            Objects.requireNonNull(hypotheses, "Les hypothèses ne peuvent pas être nulles.");
            double sommePonderee = 0;
            double poidsTotal = 0;
            for (Evaluation evaluation : evaluationsUniques(cours)) {
                if (!evaluation.isSommativePonderation()) {
                    continue;
                }
                double ponderation = evaluation.getPonderation();
                poidsTotal += ponderation;
                Double note = notePubliee(evaluation.getId());
                if (note == null) {
                    note = hypotheses.getOrDefault(evaluation.getId(), 75.0);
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
        Cours cours = getCours(coursId);
        if (cours.getNoteActuelle() >= objectifDe(cours)) {
            return OptionalDouble.of(0);
        }
        double poidsTotal = poidsTotal(cours);
        double poidsRestant = poidsTotal - poidsAcquis(cours);
        if (poidsRestant <= 0) {
            return OptionalDouble.empty();
        }
        double requis = (objectifDe(cours) * poidsTotal - cours.getNoteActuelle() * poidsAcquis(cours)) / poidsRestant;
        if (!Double.isFinite(requis)) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(Math.max(0, requis));
    }

    public void enregistrerPoint(String coursId, Double moyenneClasse) {
        Cours cours = getCours(coursId);
        if (moyenneClasse != null) {
            validerNote(moyenneClasse);
        }
        historique.computeIfAbsent(coursId, k -> new ArrayList<>()).add(new PointCourbe(LocalDate.now(), cours.getNoteActuelle(), moyenneClasse));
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
        return evaluationsUniques(cours).stream()
                .filter(Evaluation::isSommativePonderation)
                .mapToDouble(Evaluation::getPonderation)
                .sum();
    }

    private double poidsAcquis(Cours cours) {
        return evaluationsUniques(cours).stream()
                .filter(Evaluation::isSommativePonderation)
                .filter(Evaluation::estTerminee)
                .mapToDouble(Evaluation::getPonderation)
                .sum();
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
        ResultatsCours.ResultatEvaluation result = resultatsCours.values().stream()
                .filter(Objects::nonNull)
                .map(ResultatsCours.Element::resultatsEvaluationsApprenantAbrege)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(Objects::nonNull)
                .filter(evaluation -> Objects.equals(evaluation.idEvaluation(), evaluationId))
                .findFirst()
                .orElse(null);
        if (result == null || !result.sommativePonderation() || result.formative()
                || result.noteCalculStatistiqueExclus()) {
            return null;
        }
        if (result.notePourcentageAjustee() != null) {
            return result.notePourcentageAjustee().valeur();
        }
        if (result.notePourcentage() != null) {
            return result.notePourcentage().valeur();
        }
        return null;
    }


}
