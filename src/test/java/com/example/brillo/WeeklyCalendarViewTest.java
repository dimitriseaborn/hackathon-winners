package com.example.brillo;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeeklyCalendarViewTest {
    @Test
    void opensBrowserLinksAsynchronously() throws Exception {
        URI link = URI.create("https://www.brioeducation.ca/sites/site-123/modules/");
        Thread callingThread = Thread.currentThread();
        AtomicReference<Thread> openerThread = new AtomicReference<>();
        AtomicReference<URI> openedLink = new AtomicReference<>();
        CountDownLatch openerStarted = new CountDownLatch(1);
        CountDownLatch releaseOpener = new CountDownLatch(1);

        CompletableFuture<Void> opening = WeeklyCalendarView.openInBrowserAsync(link, requestedLink -> {
            openerThread.set(Thread.currentThread());
            openedLink.set(requestedLink);
            openerStarted.countDown();
            try {
                if (!releaseOpener.await(2, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Test did not release the browser opener");
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(exception);
            }
        });

        try {
            assertTrue(openerStarted.await(2, TimeUnit.SECONDS));
            assertNotSame(callingThread, openerThread.get());
            assertEquals(link, openedLink.get());
            assertFalse(opening.isDone());
        } finally {
            releaseOpener.countDown();
        }
        opening.get(2, TimeUnit.SECONDS);
    }

    @Test
    void createsClassLinkFromSiteId() {
        assertEquals(URI.create("https://www.brioeducation.ca/sites/site-123/modules/"),
                WeeklyCalendarView.courseLink("site-123"));
    }

    @Test
    void createsEvaluationLinkFromSiteAndExamIds() {
        assertEquals(URI.create("https://www.brioeducation.ca/sites/site-123/evaluations/exam-456/a-propos"),
                WeeklyCalendarView.evaluationLink("site-123", "exam-456"));
    }

    @Test
    void doesNotCreateLinksWhenRequiredIdsAreMissing() {
        assertNull(WeeklyCalendarView.courseLink(" "));
        assertNull(WeeklyCalendarView.evaluationLink("site-123", null));
    }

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