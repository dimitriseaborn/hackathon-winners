
package com.example.brillo.domaine;

import java.time.LocalDateTime;
import java.time.Duration;

public class Evaluation {

    private final String id;
    private String nom;
    private LocalDateTime dateEvaluation;
    private double ponderation;
    private int tempsPrevu;
    private double progression;
    private boolean configuree;

    // Constructeur
    public Evaluation(String id, String nom, LocalDateTime dateEvaluation,
                      double ponderation) {

        this.id = id;
        this.nom = nom;
        this.dateEvaluation = dateEvaluation;
        setPonderation(ponderation);

        this.tempsPrevu = 0;
        this.progression = 0;
        this.configuree = false;
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public LocalDateTime getDateEvaluation() {
        return dateEvaluation;
    }

    public double getPonderation() {
        return ponderation;
    }

    public int getTempsPrevu() {
        return tempsPrevu;
    }

    public double getProgression() {
        return progression;
    }

    public boolean estConfiguree() {
        return configuree;
    }

    // Setters
    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setDateEvaluation(LocalDateTime dateEvaluation) {
        this.dateEvaluation = dateEvaluation;
    }

    public void setPonderation(double ponderation) {
        if (!Double.isFinite(ponderation) ||
                ponderation < 0 || ponderation > 100) {

            throw new IllegalArgumentException(
                    "La pondération doit être comprise entre 0 et 100.");
        }

        this.ponderation = ponderation;
    }

    public void setTempsPrevu(int tempsPrevu) {
        if (!estConfiguree()) {
            throw new IllegalStateException(
                    "La Evaluation n'est pas configurée.");
        }

        if (tempsPrevu <= 0) {
            throw new IllegalArgumentException(
                    "Le temps prévu doit être supérieur à 0.");
        }

        this.tempsPrevu = tempsPrevu;
    }

    public void setProgression(double progression) {
        if (!estConfiguree()) {
            throw new IllegalStateException(
                    "La Evaluation n'est pas configurée.");
        }

        if (!Double.isFinite(progression) ||
                progression < 0 || progression > 100) {

            throw new IllegalArgumentException(
                    "La progression doit être comprise entre 0 et 100.");
        }

        this.progression = progression;
    }

    // Configuration de la Evaluation
    public void configurer(int tempsPrevu, double progression) {

        if (tempsPrevu <= 0) {
            throw new IllegalArgumentException(
                    "Le temps prévu doit être supérieur à 0.");
        }

        if (!Double.isFinite(progression) ||
                progression < 0 || progression > 100) {

            throw new IllegalArgumentException(
                    "La progression doit être comprise entre 0 et 100.");
        }

        this.tempsPrevu = tempsPrevu;
        this.progression = progression;
        this.configuree = true;
    }

    // Méthodes métier
    public int calculerTempsRestant() {

        if (!estConfiguree()) {
            throw new IllegalStateException(
                    "La Evaluation n'est pas configurée.");
        }

        return (int) Math.ceil(
                tempsPrevu * (100 - progression) / 100);
    }

    public double calculerJoursRestants(LocalDateTime dateReference) {
        if (dateReference == null || dateEvaluation == null) {
            return 0;
        }

        long minutesRestantes = Duration.between(
                dateReference, dateEvaluation).toMinutes();

        return Math.max(0, minutesRestantes / 1440.0);
    }

    public String calculerJoursRestantsFormatee(LocalDateTime dateReference) {
        if (dateReference == null || dateEvaluation == null) {
            return "Date inconnue";
        }

        double nbJours = calculerJoursRestants(dateReference);
        int joursRestants = (int) Math.floor(nbJours);

        if (joursRestants == 0) {
            return "Aujourd'hui";
        }
        if (joursRestants == 1) {
            return "Demain";
        }

        return "Dans " + joursRestants + " jours";
    }
    public boolean estTerminee() {
        return estConfiguree() && progression == 100;
    }

    public boolean estEnRetard() {
        return !estTerminee() &&
                LocalDateTime.now().isAfter(dateEvaluation);
    }


}
