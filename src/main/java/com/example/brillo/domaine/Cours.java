
package com.example.brillo.domaine;

import java.util.ArrayList;
import java.util.List;

public class Cours {

    private final String id;
    private String nom;
    private double noteActuelle;
    private double noteEsperee;
    private final List<Remise> remises;

    // Constructeur
    public Cours(String id, String nom, double noteActuelle,
                 double noteEsperee) {

        this.id = id;
        this.nom = nom;
        setNoteActuelle(noteActuelle);
        setNoteEsperee(noteEsperee);
        this.remises = new ArrayList<>();
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public double getNoteActuelle() {
        return noteActuelle;
    }

    public double getNoteEsperee() {
        return noteEsperee;
    }

    public List<Remise> getRemises() {
        return List.copyOf(remises);
    }

    // Setters
    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setNoteActuelle(double noteActuelle) {
        if (!Double.isFinite(noteActuelle) ||
                noteActuelle < 0 || noteActuelle > 100) {
            throw new IllegalArgumentException(
                    "La note actuelle doit être comprise entre 0 et 100.");
        }

        this.noteActuelle = noteActuelle;
    }

    public void setNoteEsperee(double noteEsperee) {
        if (!Double.isFinite(noteEsperee) ||
                noteEsperee < 0 || noteEsperee > 100) {
            throw new IllegalArgumentException(
                    "La note espérée doit être comprise entre 0 et 100.");
        }

        this.noteEsperee = noteEsperee;
    }

    // Gestion des remises
    public void ajouterRemise(Remise remise) {
        if (remise == null) {
            throw new IllegalArgumentException(
                    "La remise ne peut pas être nulle.");
        }

        remises.add(remise);
    }

    public void supprimerRemise(Remise remise) {
        remises.remove(remise);
    }

    // Méthodes métier
    public double calculerEcartNote() {
        return Math.max(0, noteEsperee - noteActuelle);
    }

    public boolean objectifAtteint() {
        return noteActuelle >= noteEsperee;
    }

    public List<Remise> getRemisesRestantes() {
        List<Remise> remisesRestantes = new ArrayList<>();

        for (Remise remise : remises) {
            if (remise.estConfiguree() &&
                    !remise.estTerminee() &&
                    !remise.estEnRetard()) {

                remisesRestantes.add(remise);
            }
        }

        return remisesRestantes;
    }

    public int calculerTempsTravailRestant() {
        int tempsTotal = 0;

        for (Remise remise : getRemisesRestantes()) {
            tempsTotal += remise.calculerTempsRestant();
        }

        return tempsTotal;
    }

    public double calculerPonderationRestante() {
        double ponderationTotale = 0;

        for (Remise remise : getRemisesRestantes()) {
            ponderationTotale += remise.getPonderation();
        }

        return ponderationTotale;
    }
}
