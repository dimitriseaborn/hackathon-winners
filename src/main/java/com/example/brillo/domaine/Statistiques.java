package com.example.brillo.domaine;


import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Objects;

public class Statistiques {
    public record PointCourbe(LocalDate date, double toi, Double moyenneClasse) {}
    private List<Cours> cours;
    private LocalDate dateFinSession;
    private final Map<String, List<PointCourbe>> historique = new HashMap<>();

    public Statistiques(List<Cours> cours, LocalDate dateFinSession){
        this.cours = cours;
        this.dateFinSession = dateFinSession;
    }

    public void setCours(List<Cours> cours){
        this.cours = new ArrayList<>(Objects.requireNonNull(cours, "La liste des cours ne peut pas être nulle.")
        );
    }

    public void setDateFinSession(LocalDate dateFinSession){
        this.dateFinSession = Objects.requireNonNull(dateFinSession, "La date de fin de session ne peut pas être nulle.");
    }

    public double moyenneCours(String coursID){
        return getCours(coursID).getNoteActuelle();
    }

    public double moyenneTotale() {
        return cours.stream().mapToDouble(Cours::getNoteActuelle).average().orElse(0);
    }

    public long evaluationRestante(){
        return cours.stream().flatMap(c -> c.getEvaluations().stream()).filter(r -> r.estConfiguree() && !r.estTerminee() && !r.estEnRetard()).count();
    }

    public List<Cours> coursARisque() {
        return cours.stream().filter(c -> noteNecessaire(c.getId()).isEmpty()).toList();
    }

    public long joursRestants() {
        return Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), dateFinSession));
    }

    public List<Evaluation> evaluationsRestantes(String coursId) {
        return getCours(coursId).getEvaluations().stream().filter(r -> r.estConfiguree() && !r.estTerminee() && !r.estEnRetard()).toList();
    }

    public double simuler(String coursId, Map<String, Double> hypotheses) {
        Cours cours = getCours(coursId);
        Objects.requireNonNull(hypotheses, "Les hypothèses ne peuvent pas être nulles.");
        double poidsTotal = poidsTotal(cours);
        if (poidsTotal == 0) {
            return cours.getNoteActuelle();
        }
        double somme = cours.getNoteActuelle() * poidsAcquis(cours);
        for (Evaluation r : cours.getEvaluations()) {
            if (!r.estTerminee()) {
                double note;
                if (hypotheses.containsKey(r.getId())) {
                    Double hypothese = hypotheses.get(r.getId());
                    if (hypothese == null) {
                        throw new IllegalArgumentException(
                                "Une hypothèse ne peut pas être nulle."
                        );
                    }
                    note = hypothese;
                } else {
                    note = cours.getNoteActuelle();
                }
                validerNote(note);
                somme += note * r.getPonderation();
            }
        }
        return somme / poidsTotal;
    }

    public OptionalDouble noteNecessaire(String coursId) {
        Cours cours = getCours(coursId);
        if (cours.objectifAtteint()) {
            return OptionalDouble.of(0);
        }
        double poidsTotal = poidsTotal(cours);
        double poidsRestant = poidsTotal - poidsAcquis(cours);
        if (poidsRestant <= 0) {
            return OptionalDouble.empty();
        }
        double requis = (cours.getNoteEsperee() * poidsTotal - cours.getNoteActuelle() * poidsAcquis(cours)) / poidsRestant;
        if (!Double.isFinite(requis) || requis > 100) {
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

    private double poidsTotal(Cours c) {
        return c.getEvaluations().stream().mapToDouble(Evaluation::getPonderation).sum();
    }

    private double poidsAcquis(Cours c) {
        return c.getEvaluations().stream().filter(Evaluation::estTerminee).mapToDouble(Evaluation::getPonderation).sum();
    }

    private void validerNote(double note) {
        if (!Double.isFinite(note) || note < 0 || note > 100) {
            throw new IllegalArgumentException(
                    "La note doit être comprise entre 0 et 100."
            );
        }
    }

}
