package com.example.brillo.domaine;

import java.time.Duration;
import java.time.LocalDateTime;

public record PeriodeDisponibilite(LocalDateTime debut, LocalDateTime fin) {
    public PeriodeDisponibilite {
        if (debut == null || fin == null || !debut.isBefore(fin)) {
            throw new IllegalArgumentException("La période de disponibilité est invalide.");
        }
    }

    public int getDureeMinutes() {
        return Math.toIntExact(Duration.between(debut, fin).toMinutes());
    }
}