package com.example.brillo.domaine;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PreferencesUtilisateurTest {
    @Test
    void returnsAnImmutableSnapshotOfWeeklyAvailability() {
        PreferencesUtilisateur preferences = new PreferencesUtilisateur();
        preferences.setTempsDisponible(DayOfWeek.MONDAY, 60);
        var disponibilites = preferences.getDisponibilites();

        preferences.setTempsDisponible(DayOfWeek.MONDAY, 90);

        assertEquals(60, disponibilites.get(DayOfWeek.MONDAY));
        assertEquals(90, preferences.getTempsDisponible(DayOfWeek.MONDAY));
        assertThrows(UnsupportedOperationException.class,
                () -> disponibilites.put(DayOfWeek.MONDAY, 120));
    }
}
