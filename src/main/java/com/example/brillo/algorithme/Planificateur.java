
package com.example.brillo.algorithme;

import com.example.brillo.domaine.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class Planificateur {

    private static final int TAILLE_BLOC = 15;

    private final CalculateurPriorite calculateurPriorite;

    // Constructeur
    public Planificateur() {
        this.calculateurPriorite = new CalculateurPriorite();
    }

    // Génération du planning
    public Planning genererPlanning(
            List<Cours> cours,
            PreferencesUtilisateur preferences,
            LocalDate dateDebut,
            LocalDate dateFin) {

        Planning planning = new Planning(dateDebut, dateFin);

        Map<Evaluation, Integer> tempsRestants =
                new LinkedHashMap<>();

        Map<Evaluation, Cours> coursParEvaluation =
                new LinkedHashMap<>();

        // Initialisation des évaluations admissibles
        for (Cours matiere : cours) {

            for (Evaluation evaluation : matiere.getEvaluationsRestantes()) {

                tempsRestants.put(
                        evaluation,
                        evaluation.calculerTempsRestant());

                coursParEvaluation.put(evaluation, matiere);
            }
        }

        // Parcours des journées
        LocalDate jour = dateDebut;

        while (!jour.isAfter(dateFin)) {

            planifierJournee(
                    jour,
                    preferences,
                    tempsRestants,
                    coursParEvaluation,
                    planning);

            jour = jour.plusDays(1);
        }

        return planning;
    }

    // Planification d'une journée
    private void planifierJournee(
            LocalDate jour,
            PreferencesUtilisateur preferences,
            Map<Evaluation, Integer> tempsRestants,
            Map<Evaluation, Cours> coursParEvaluation,
            Planning planning) {

        int tempsDisponible =
                preferences.getTempsDisponible(jour.getDayOfWeek());

        Set<Cours> coursSelectionnes = new HashSet<>();

        Map<Evaluation, Integer> tempsAttribues =
                new LinkedHashMap<>();

        while (tempsDisponible > 0) {

            Evaluation meilleureEvaluation = null;
            double meilleurePriorite = -1;
            int meilleureDuree = 0;

            LocalDateTime dateReference = jour.atStartOfDay();

            // Recherche de la meilleure évaluation
            for (Evaluation evaluation : tempsRestants.keySet()) {

                Cours cours = coursParEvaluation.get(evaluation);

                int tempsRestant = tempsRestants.get(evaluation);

                // Vérification de l'admissibilité
                if (tempsRestant <= 0) {
                    continue;
                }

                // On ne planifie pas le jour de l'échéance
                if (!jour.isBefore(
                        evaluation.getDateEvaluation().toLocalDate())) {
                    continue;
                }

                // Respect du nombre maximal de matières
                if (!coursSelectionnes.contains(cours) &&
                        coursSelectionnes.size() >=
                                preferences.getNombreMaxMatieres()) {
                    continue;
                }

                // Calcul du temps disponible avant l'échéance
                int disponibiliteAvantEcheance =
                        calculerDisponibiliteAvantEcheance(
                                jour,
                                evaluation,
                                preferences,
                                tempsDisponible);

                // Calcul du score
                double priorite =
                        calculateurPriorite.calculerPriorite(
                                cours,
                                evaluation,
                                dateReference,
                                tempsRestant,
                                disponibiliteAvantEcheance);

                // Sélection de la meilleure évaluation
                if (priorite > meilleurePriorite) {

                    meilleurePriorite = priorite;
                    meilleureEvaluation = evaluation;

                    meilleureDuree = Math.min(
                            TAILLE_BLOC,
                            Math.min(tempsDisponible, tempsRestant));
                }
            }

            // Aucune évaluation admissible
            if (meilleureEvaluation == null) {
                break;
            }

            // Ajout du cours aux matières sélectionnées
            coursSelectionnes.add(
                    coursParEvaluation.get(meilleureEvaluation));

            // Actualisation du temps restant prévisionnel
            tempsRestants.put(
                    meilleureEvaluation,
                    tempsRestants.get(meilleureEvaluation)
                            - meilleureDuree);

            // Accumulation du temps attribué
            tempsAttribues.put(
                    meilleureEvaluation,
                    tempsAttribues.getOrDefault(
                            meilleureEvaluation, 0)
                            + meilleureDuree);

            // Actualisation du temps disponible
            tempsDisponible -= meilleureDuree;
        }

        // Création des séances définitives
        for (Evaluation evaluation : tempsAttribues.keySet()) {

            SeanceEtude seance = new SeanceEtude(
                    coursParEvaluation.get(evaluation),
                    evaluation,
                    jour,
                    tempsAttribues.get(evaluation));

            planning.ajouterSeance(seance);
        }
    }

    // Calcul des disponibilités avant une échéance
    private int calculerDisponibiliteAvantEcheance(
            LocalDate jour,
            Evaluation evaluation,
            PreferencesUtilisateur preferences,
            int tempsDisponibleAujourdHui) {

        LocalDate dateEcheance =
                evaluation.getDateEvaluation().toLocalDate();

        if (!jour.isBefore(dateEcheance)) {
            return 0;
        }

        int tempsTotal = tempsDisponibleAujourdHui;

        LocalDate date = jour.plusDays(1);

        while (date.isBefore(dateEcheance)) {

            tempsTotal += preferences.getTempsDisponible(
                    date.getDayOfWeek());

            date = date.plusDays(1);
        }

        return tempsTotal;
    }
}
