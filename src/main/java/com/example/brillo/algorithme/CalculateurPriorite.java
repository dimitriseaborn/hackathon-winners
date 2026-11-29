
package com.example.brillo.algorithme;

import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;

import java.time.LocalDateTime;

public class CalculateurPriorite {

    private static final double COEFF_PRESSION = 0.35;
    private static final double COEFF_URGENCE = 0.30;
    private static final double COEFF_ECART_NOTE = 0.15;
    private static final double COEFF_PONDERATION = 0.10;

    // Calcul du score global
    public double calculerPriorite(
            Cours cours,
            Evaluation Evaluation,
            LocalDateTime dateReference,
            int tempsRestant,
            int tempsDisponible) {

        if (!Evaluation.estConfiguree() ||
                Evaluation.estTerminee() ||
                !dateReference.isBefore(Evaluation.getDateEvaluation()) ||
                tempsRestant <= 0) {

            return 0;
        }

        double pression = calculerPression(
                tempsRestant, tempsDisponible);

        double urgence = calculerUrgence(
                Evaluation, dateReference);

        double ecartNote = calculerEcartNote(cours);

        double ponderation = calculerPonderation(Evaluation);

        return COEFF_PRESSION * pression
                + COEFF_URGENCE * urgence
                + COEFF_ECART_NOTE * ecartNote
                + COEFF_PONDERATION * ponderation;
    }

    // Pression temporelle
    private double calculerPression(int tempsRestant,
                                    int tempsDisponible) {

        if (tempsDisponible <= 0) {
            return 1;
        }

        return Math.min(1.0,
                (double) tempsRestant / tempsDisponible);
    }

    // Urgence de la Evaluation
    private double calculerUrgence(
            Evaluation Evaluation,
            LocalDateTime dateReference) {

        double joursRestants =
                Evaluation.calculerJoursRestants(dateReference);

        return 1.0 / (1.0 + joursRestants);
    }

    // Écart entre la note actuelle et la note espérée
    private double calculerEcartNote(Cours cours) {

        return Math.min(1.0,
                cours.calculerEcartNote() / 20.0);
    }

    // Importance de la Evaluation dans le cours
    private double calculerPonderation(Evaluation Evaluation) {

        return Evaluation.getPonderation() / 100.0;
    }
}
