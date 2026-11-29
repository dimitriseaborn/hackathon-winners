package com.example.brillo;

import com.example.brillo.algorithme.Planificateur;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.CreneauEtude;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PeriodeDisponibilite;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HelloControllerTest {
    @Test
    void convertsDecimalHoursToMinutes() {
        assertEquals(90, HelloController.parseEstimatedMinutes("1.5"));
    }

    @Test
    void acceptsFrenchDecimalSeparator() {
        assertEquals(75, HelloController.parseEstimatedMinutes("1,25"));
    }

    @Test
    void acceptsMinimumAndEstimatesAboveTheFormerLimit() {
        assertEquals(15, HelloController.parseEstimatedMinutes("0,25"));
        assertEquals(600, HelloController.parseEstimatedMinutes("10"));
        assertEquals(7200, HelloController.parseEstimatedMinutes("120"));
    }

    @Test
    void rejectsEstimatesOutsideAllowedRange() {
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes("0,24"));
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes("100000000"));
    }

    @Test
    void rejectsBlankEstimate() {
        assertThrows(IllegalArgumentException.class,
                () -> HelloController.parseEstimatedMinutes(" "));
    }

    @Test
    void metAJourLaDureeAfficheeDuCreneauSuivantApresUneInsertion() {
        LocalDateTime debut = LocalDate.now().plusDays(1).atTime(9, 0);
        Cours cours = new Cours("MAT", "Mathématiques", 70, 90);
        Evaluation evaluation = new Evaluation("MAT1", "Examen", debut.plusDays(1), 30);
        evaluation.configurer(60, 0);
        cours.ajouterRemise(evaluation);

        CreneauEtude matin = new CreneauEtude(debut, debut.plusMinutes(15));
        CreneauEtude insertion = new CreneauEtude(debut.plusMinutes(30), debut.plusMinutes(60));
        CreneauEtude suivant = new CreneauEtude(debut.plusHours(4), debut.plusHours(5));
        Planificateur planificateur = new Planificateur();

        var avant = HelloController.creerLibellesPlanning(
                planificateur.genererPlanningParCreneaux(List.of(cours), List.of(matin, suivant)));
        var apres = HelloController.creerLibellesPlanning(
                planificateur.genererPlanningParCreneaux(List.of(cours), List.of(matin, insertion, suivant)));

        PeriodeDisponibilite periodeSuivante = new PeriodeDisponibilite(suivant.debut(), suivant.fin());
        assertEquals(45, avant.get(periodeSuivante).minutesPlanifiees());
        assertEquals(15, apres.get(periodeSuivante).minutesPlanifiees());
        assertEquals("15 min", apres.get(periodeSuivante).cours().getFirst().remises().getFirst().duree());
    }
}
