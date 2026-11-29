package com.example.brillo;

import com.example.brillo.domaine.Cours;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatisticsControllerTest {
    @Test
    void goalStatusIncludesTheUserEnteredTarget() {
        Cours cours = new Cours("course-1", "Algorithmes", 80, 92.5);

        assertEquals("En voie d'atteindre l'objectif · objectif : 92,5 %",
                StatisticsController.goalStatusText(cours, false));
        assertEquals("Pas en voie d'atteindre l'objectif · objectif : 92,5 %",
                StatisticsController.goalStatusText(cours, true));
    }
}