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
import com.example.brillo.brioAPI.dto.ResultatsCours;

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

    public Statistiques(List<Cours> cours, LocalDate dateFinSession,
                        Map<String, ResultatsCours.Element> resultatsCours) {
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
            Cours cours = getCours(coursId);
            ResultatsCours.Element resultats = resultatsCours.get(coursId);
            if (resultats != null && resultats.ponderationCumulee() != null
                    && resultats.ponderationCumulee().valeur() > 0) {
                return resultats.moyenneEnPourcentage();
            }
            double sommePonderee = 0;
            double poidsNotes = 0;
            for (Evaluation evaluation : evaluationsUniques(cours)) {
                Double note = notePubliee(cours, evaluation.getId());
                if (note != null) {
                    double ponderation = evaluation.getPonderation();
                    sommePonderee += note * ponderation;
                    poidsNotes += ponderation;
                }
            }
            if (poidsNotes == 0) {
                return 0;
            }
            return sommePonderee / poidsNotes;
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
                double ponderation = evaluation.getPonderation();
                poidsTotal += ponderation;
                Double note = notePubliee(cours, evaluation.getId());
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
        return evaluationsUniques(cours).stream().mapToDouble(Evaluation::getPonderation).sum();
    }

    private double poidsAcquis(Cours cours) {
        return evaluationsUniques(cours).stream().filter(Evaluation::estTerminee).mapToDouble(Evaluation::getPonderation).sum();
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

    private Double notePubliee(Cours cours, String evaluationId) {
        ResultatsCours.Element resultats = resultatsCours.get(cours.getId());
        if (resultats == null || resultats.resultatsEvaluationsApprenantAbrege() == null) {
            return null;
        }
        return resultats.resultatsEvaluationsApprenantAbrege().stream()
                .filter(Objects::nonNull)
                .filter(resultat -> Objects.equals(resultat.idEvaluation(), evaluationId))
                .map(resultat -> resultat.notePourcentageAjustee() != null
                        ? resultat.notePourcentageAjustee() : resultat.notePourcentage())
                .filter(Objects::nonNull)
                .mapToDouble(ResultatsCours.ValeurNote::valeur)
                .boxed()
                .findFirst()
                .orElse(null);
    }


}
