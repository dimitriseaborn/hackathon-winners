
package com.example.brillo.domaine;

import java.time.LocalDateTime;
import java.time.Duration;

public class Evaluation {

    private final String id;
    private String nom;
    private LocalDateTime dateRemise;
    private double ponderation;
    private int tempsPrevu;
    private double progression;
    private boolean configuree;

    // Constructeur
    public Evaluation(String id, String nom, LocalDateTime dateRemise,
                      double ponderation) {

        this.id = id;
        this.nom = nom;
        this.dateRemise = dateRemise;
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

    public LocalDateTime getDateRemise() {
        return dateRemise;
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

    public void setDateRemise(LocalDateTime dateRemise) {
        this.dateRemise = dateRemise;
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
                    "La remise n'est pas configurée.");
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
                    "La remise n'est pas configurée.");
        }

        if (!Double.isFinite(progression) ||
                progression < 0 || progression > 100) {

            throw new IllegalArgumentException(
                    "La progression doit être comprise entre 0 et 100.");
        }

        this.progression = progression;
    }

    // Configuration de la remise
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
                    "La remise n'est pas configurée.");
        }

        return (int) Math.ceil(
                tempsPrevu * (100 - progression) / 100);
    }

    public double calculerJoursRestants(LocalDateTime dateReference) {

        long minutesRestantes = Duration.between(
                dateReference, dateRemise).toMinutes();

        return Math.max(0, minutesRestantes / 1440.0);
    }

    public boolean estTerminee() {
        return estConfiguree() && progression == 100;
    }

    public boolean estEnRetard() {
        return !estTerminee() &&
                LocalDateTime.now().isAfter(dateRemise);
    }
}
