
package com.example.brillo.domaine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Planning {

    private final LocalDate dateDebut;
    private final LocalDate dateFin;
    private final List<SeanceEtude> seances;

    // Constructeur
    public Planning(LocalDate dateDebut, LocalDate dateFin) {

        if (dateDebut == null || dateFin == null) {
            throw new IllegalArgumentException(
                    "Les dates ne peuvent pas être nulles.");
        }

        if (dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException(
                    "La date de fin doit être après ou égale à la date de début.");
        }

        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.seances = new ArrayList<>();
    }

    // Getters
    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public List<SeanceEtude> getSeances() {
        return List.copyOf(seances);
    }

    // Gestion des séances
    public void ajouterSeance(SeanceEtude seance) {

        if (seance == null) {
            throw new IllegalArgumentException(
                    "La séance ne peut pas être nulle.");
        }

        if (seance.getDate().isBefore(dateDebut) ||
                seance.getDate().isAfter(dateFin)) {

            throw new IllegalArgumentException(
                    "La séance est en dehors de la période du planning.");
        }

        seances.add(seance);
    }

    // Méthodes métier
    public List<SeanceEtude> getSeancesParJour(LocalDate date) {

        List<SeanceEtude> resultat = new ArrayList<>();

        for (SeanceEtude seance : seances) {
            if (seance.getDate().equals(date)) {
                resultat.add(seance);
            }
        }

        return resultat;
    }

    public List<SeanceEtude> getSeancesParCours(Cours cours) {

        List<SeanceEtude> resultat = new ArrayList<>();

        for (SeanceEtude seance : seances) {
            if (seance.getCours().getId().equals(cours.getId())) {
                resultat.add(seance);
            }
        }

        return resultat;
    }

    public int calculerTempsTotal() {

        int tempsTotal = 0;

        for (SeanceEtude seance : seances) {
            tempsTotal += seance.getDuree();
        }

        return tempsTotal;
    }

    public int calculerTempsParJour(LocalDate date) {

        int tempsTotal = 0;

        for (SeanceEtude seance : getSeancesParJour(date)) {
            tempsTotal += seance.getDuree();
        }

        return tempsTotal;
    }

    public int calculerTempsParCours(Cours cours) {

        int tempsTotal = 0;

        for (SeanceEtude seance : getSeancesParCours(cours)) {
            tempsTotal += seance.getDuree();
        }

        return tempsTotal;
    }

    public boolean estVide() {
        return seances.isEmpty();
    }
}
