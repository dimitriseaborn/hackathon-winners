
package com.example.brillo.domaine;

import java.time.LocalDate;

public class SeanceEtude {

    private final Cours cours;
    private final Remise remise;
    private final LocalDate date;
    private final int duree;

    // Constructeur
    public SeanceEtude(Cours cours, Remise remise,
                       LocalDate date, int duree) {

        if (cours == null || remise == null || date == null) {
            throw new IllegalArgumentException(
                    "Les informations de la séance sont invalides.");
        }

        if (duree <= 0) {
            throw new IllegalArgumentException(
                    "La durée doit être supérieure à 0.");
        }

        if (!cours.getRemises().contains(remise)) {
            throw new IllegalArgumentException(
                    "La remise n'appartient pas au cours.");
        }

        this.cours = cours;
        this.remise = remise;
        this.date = date;
        this.duree = duree;
    }

    // Getters
    public Cours getCours() {
        return cours;
    }

    public Remise getRemise() {
        return remise;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getDuree() {
        return duree;
    }
}
