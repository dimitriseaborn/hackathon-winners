package com.example.brillo.domaine;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlageHoraireTest {
    @Test
    void createsWeeklyOccurrencesOnlyOnTheScheduledWeekdayWithinPeriod() {
        PlageHoraire schedule = new PlageHoraire("CLAS",
                OffsetDateTime.parse("2026-08-31T00:00:00-04:00"),
                OffsetDateTime.parse("2026-12-11T18:20:00-05:00"),
                DayOfWeek.THURSDAY, LocalTime.parse("15:30"), LocalTime.parse("18:20"),
                "Alexandre-Vachon", "VCH-3880", null);

        var occurrences = schedule.occurrences();

        assertEquals(15, occurrences.size());
        assertEquals("2026-09-03T15:30", occurrences.getFirst().debut().toString());
        assertEquals("2026-09-03T18:20", occurrences.getFirst().fin().toString());
        assertEquals("2026-12-10T15:30", occurrences.getLast().debut().toString());
    }

    @Test
    void excludesMeetingsThatWouldFallOutsidePeriodTimeBoundaries() {
        PlageHoraire schedule = new PlageHoraire("CLAS",
                OffsetDateTime.parse("2026-09-03T16:00:00-04:00"),
                OffsetDateTime.parse("2026-09-03T18:00:00-04:00"),
                DayOfWeek.THURSDAY, LocalTime.parse("15:30"), LocalTime.parse("18:20"),
                null, null, null);

        assertEquals(0, schedule.occurrences().size());
    }
}