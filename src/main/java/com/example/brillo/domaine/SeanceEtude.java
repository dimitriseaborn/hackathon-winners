
package com.example.brillo.domaine;

import java.time.LocalDate;

public class SeanceEtude {

    private final Cours cours;
    private final Evaluation evaluation;
    private final LocalDate date;
    private final int duree;

    // Constructeur
    public SeanceEtude(Cours cours, Evaluation evaluation,
                       LocalDate date, int duree) {

        if (cours == null || evaluation == null || date == null) {
            throw new IllegalArgumentException(
                    "Les informations de la séance sont invalides.");
        }

        if (duree <= 0) {
            throw new IllegalArgumentException(
                    "La durée doit être supérieure à 0.");
        }

        if (!cours.getEvaluations().contains(evaluation)) {
            throw new IllegalArgumentException(
                    "La remise n'appartient pas au cours.");
        }

        this.cours = cours;
        this.evaluation = evaluation;
        this.date = date;
        this.duree = duree;
    }

    // Getters
    public Cours getCours() {
        return cours;
    }

    public Evaluation getRemise() {
        return evaluation;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getDuree() {
        return duree;
    }
}
