package com.example.brillo.domaine;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PreferencesUtilisateurTest {
    @Test
    void storesAvailabilityPeriodsAsAnImmutableList() {
        PreferencesUtilisateur preferences = new PreferencesUtilisateur(2);
        PeriodeDisponibilite period = new PeriodeDisponibilite(
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0));
        List<PeriodeDisponibilite> selectedPeriods = new ArrayList<>(List.of(period));

        preferences.setDisponibilites(selectedPeriods);
        selectedPeriods.clear();

        assertEquals(List.of(period), preferences.getDisponibilites());
        assertThrows(UnsupportedOperationException.class,
                () -> preferences.getDisponibilites().add(period));
    }
}