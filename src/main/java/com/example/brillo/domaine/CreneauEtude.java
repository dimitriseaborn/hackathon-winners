package com.example.brillo.domaine;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

public record CreneauEtude(LocalDateTime debut, LocalDateTime fin) {

    public CreneauEtude {
        Objects.requireNonNull(debut, "Le début du créneau est requis.");
        Objects.requireNonNull(fin, "La fin du créneau est requise.");
        if (Duration.between(debut, fin).toMinutes() < 1) {
            throw new IllegalArgumentException("Un créneau d’étude doit durer au moins une minute.");
        }
    }
}
