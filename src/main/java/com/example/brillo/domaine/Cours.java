
package com.example.brillo.domaine;

import java.util.ArrayList;
import java.util.List;

public class Cours {

    private final String id;
    private String nom;
    private final String codeCours;
    private double noteActuelle;
    private double noteEsperee;
    private final List<Evaluation> evaluations;
    private final List<PlageHoraire> plagesHoraires;

    // Constructeur
    public Cours(String id, String nom, double noteActuelle,
                 double noteEsperee) {
        this(id, nom, null, noteActuelle, noteEsperee);
    }

    public Cours(String id, String nom, String codeCours, double noteActuelle,
                 double noteEsperee) {

        this.id = id;
        this.nom = nom;
        this.codeCours = codeCours;
        setNoteActuelle(noteActuelle);
        setNoteEsperee(noteEsperee);
        this.evaluations = new ArrayList<>();
        this.plagesHoraires = new ArrayList<>();
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getCodeCours() {
        return codeCours;
    }

    public double getNoteActuelle() {
        return noteActuelle;
    }

    public double getNoteEsperee() {
        return noteEsperee;
    }

    public List<Evaluation> getEvaluations() {
        return List.copyOf(evaluations);
    }

    public List<PlageHoraire> getPlagesHoraires() {
        return List.copyOf(plagesHoraires);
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

    // Gestion des Evaluations
    public void ajouterRemise(Evaluation evaluation) {
        if (evaluation == null) {
            throw new IllegalArgumentException(
                    "La remise ne peut pas être nulle.");
        }

        evaluations.add(evaluation);
    }

    public void supprimerRemise(Evaluation evaluation) {
        evaluations.remove(evaluation);
    }

    // Méthodes métier
    public double calculerEcartNote() {
        return Math.max(0, noteEsperee - noteActuelle);
    }

    public boolean objectifAtteint() {
        return noteActuelle >= noteEsperee;
    }

    public List<Evaluation> getEvaluationsRestantes() {
        List<Evaluation> EvaluationsRestantes = new ArrayList<>();

        for (Evaluation evaluation : evaluations) {
            if (evaluation.estConfiguree() &&
                    !evaluation.estTerminee() &&
                    !evaluation.estEnRetard()) {

                EvaluationsRestantes.add(evaluation);
            }
        }

        return EvaluationsRestantes;
    }

    public int calculerTempsTravailRestant() {
        int tempsTotal = 0;

        for (Evaluation evaluation : getEvaluationsRestantes()) {
            tempsTotal += evaluation.calculerTempsRestant();
        }

        return tempsTotal;
    }

    public double calculerPonderationRestante() {
        double ponderationTotale = 0;

        for (Evaluation evaluation : getEvaluationsRestantes()) {
            ponderationTotale += evaluation.getPonderation();
        }

        return ponderationTotale;
    }

    public void ajouterRemises(List<Evaluation> listeEvaluations) {
        evaluations.addAll(listeEvaluations);
    }

    public void ajouterPlagesHoraires(List<PlageHoraire> plagesHoraires) {
        this.plagesHoraires.addAll(plagesHoraires);
    }
}
