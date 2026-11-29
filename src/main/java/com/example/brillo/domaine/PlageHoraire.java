package com.example.brillo.domaine;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

public record PlageHoraire(String type, OffsetDateTime periodeDebut, OffsetDateTime periodeFin,
                           DayOfWeek jour, LocalTime heureDebut, LocalTime heureFin,
                           String lieu, String local, String adresseComplete) {
    public List<Occurrence> occurrences() {
        if (periodeDebut == null || periodeFin == null || jour == null
                || heureDebut == null || heureFin == null || periodeFin.isBefore(periodeDebut)) {
            return List.of();
        }

        LocalDateTime debutPeriode = periodeDebut.toLocalDateTime();
        LocalDateTime finPeriode = periodeFin.toLocalDateTime();
        LocalDate premiereDate = periodeDebut.toLocalDate()
                .with(TemporalAdjusters.nextOrSame(jour));
        LocalDate derniereDate = periodeFin.toLocalDate();
        List<Occurrence> occurrences = new ArrayList<>();
        for (LocalDate date = premiereDate; !date.isAfter(derniereDate); date = date.plusWeeks(1)) {
            LocalDateTime debut = date.atTime(heureDebut);
            LocalDateTime fin = date.atTime(heureFin);
            if (!fin.isAfter(debut)) {
                fin = fin.plusDays(1);
            }
            if (!debut.isBefore(debutPeriode) && !fin.isAfter(finPeriode)) {
                occurrences.add(new Occurrence(debut, fin));
            }
        }
        return List.copyOf(occurrences);
    }

    public record Occurrence(LocalDateTime debut, LocalDateTime fin) {
    }
}