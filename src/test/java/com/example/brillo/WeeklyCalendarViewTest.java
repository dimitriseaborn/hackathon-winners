package com.example.brillo;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeeklyCalendarViewTest {
    @Test
    void conserveTouteLaPlageQuandAucuneEvaluationNestPlanifiee() {
        WeeklyCalendarView.LibellePlanning planning = new WeeklyCalendarView.LibellePlanning(
                List.of(), "Pas d'évaluation configurée", 0, 60);

        assertEquals(60, planning.minutesSansEvaluation());
    }

    @Test
    void calculeLeTempsDisponibleSansEvaluationApresLesSeancesPlanifiees() {
        WeeklyCalendarView.LibellePlanning planning = new WeeklyCalendarView.LibellePlanning(
                List.of(), "45 min à étudier", 15, 60);

        assertEquals(45, planning.minutesSansEvaluation());
    }

    @Test
    void neCreePasDeTempsSansEvaluationQuandLaPlageEstEntierementPlanifiee() {
        WeeklyCalendarView.LibellePlanning planning = new WeeklyCalendarView.LibellePlanning(
                List.of(), "1 h à étudier", 60, 60);

        assertEquals(0, planning.minutesSansEvaluation());
    }

    @Test
    void eviteUnTempsRestantNegatifSiLaDureePlanifieeDepasseLaPlage() {
        WeeklyCalendarView.LibellePlanning planning = new WeeklyCalendarView.LibellePlanning(
                List.of(), "1 h 15 à étudier", 75, 60);

        assertEquals(0, planning.minutesSansEvaluation());
    }
}