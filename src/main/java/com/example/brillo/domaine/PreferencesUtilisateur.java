
package com.example.brillo.domaine;

import java.time.DayOfWeek;
import java.util.Map;
import java.util.EnumMap;

public class PreferencesUtilisateur {

    private final Map<DayOfWeek, Integer> disponibilites;
    private int nombreMaxMatieres;

    // Constructeur
    public PreferencesUtilisateur(int nombreMaxMatieres) {

        this.disponibilites = new EnumMap<>(DayOfWeek.class);
        setNombreMaxMatieres(nombreMaxMatieres);

        for (DayOfWeek jour : DayOfWeek.values()) {
            disponibilites.put(jour, 0);
        }
    }

    // Getters
    public int getNombreMaxMatieres() {
        return nombreMaxMatieres;
    }

    public Map<DayOfWeek, Integer> getDisponibilites() {
        return Map.copyOf(disponibilites);
    }

    public int getTempsDisponible(DayOfWeek jour) {
        return disponibilites.get(jour);
    }

    // Setters
    public void setNombreMaxMatieres(int nombreMaxMatieres) {
        if (nombreMaxMatieres <= 0) {
            throw new IllegalArgumentException(
                    "Le nombre de matières doit être supérieur à 0.");
        }

        this.nombreMaxMatieres = nombreMaxMatieres;
    }

    public void setTempsDisponible(DayOfWeek jour, int duree) {
        if (duree < 0 || duree > 1440) {
            throw new IllegalArgumentException(
                    "Le temps disponible doit être compris entre 0 et 1440 minutes.");
        }

        disponibilites.put(jour, duree);
    }

    // Méthodes métier
    public int calculerTempsDisponibleSemaine() {
        int tempsTotal = 0;

        for (int duree : disponibilites.values()) {
            tempsTotal += duree;
        }

        return tempsTotal;
    }

    public boolean estDisponible(DayOfWeek jour) {
        return getTempsDisponible(jour) > 0;
    }
}
