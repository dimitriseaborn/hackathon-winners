package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.brioAPI.dto.UserInfo;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CachedAPITest {
    @Test
    void cachesResponsesByMethodAndArgumentsForFiveMinutes() {
        AtomicLong nanoTime = new AtomicLong();
        RecordingAPI delegate = new RecordingAPI();
        CachedAPI cachedAPI = new CachedAPI(delegate, nanoTime::get);

        cachedAPI.getResultatsCours("course-1");
        cachedAPI.getResultatsCours("course-1");
        cachedAPI.getResultatsCours("course-2");
        assertEquals(2, delegate.resultCalls);

        nanoTime.addAndGet(Duration.ofMinutes(5).toNanos());
        cachedAPI.getResultatsCours("course-1");

        assertEquals(3, delegate.resultCalls);
    }

    @Test
    void replaysWarningsWhenReturningCachedResponses() {
        RecordingAPI delegate = new RecordingAPI();
        CachedAPI cachedAPI = new CachedAPI(delegate);
        List<String> firstWarnings = new ArrayList<>();
        List<String> secondWarnings = new ArrayList<>();

        cachedAPI.getListeEvaluations("course-1", "Algorithms", firstWarnings::add);
        cachedAPI.getListeEvaluations("course-1", "Algorithms", secondWarnings::add);

        assertEquals(1, delegate.evaluationCalls);
        assertEquals(List.of("warning"), firstWarnings);
        assertEquals(List.of("warning"), secondWarnings);
    }

    private static final class RecordingAPI implements BrioAPI {
        private int resultCalls;
        private int evaluationCalls;

        @Override
        public UserInfo getUserInfo() {
            return null;
        }

        @Override
        public EchelleCote getEchelleCote(String idCour) {
            return null;
        }

        @Override
        public ListeSession getSessions() {
            return null;
        }

        @Override
        public List<Cours> getListeCours(String session, Consumer<String> warnings) {
            return List.of();
        }

        @Override
        public List<Evaluation> getListeEvaluations(String idCour, String nomCours, Consumer<String> warnings) {
            evaluationCalls++;
            if (warnings != null) {
                warnings.accept("warning");
            }
            return List.of();
        }

        @Override
        public ResultatsCours getResultatsCours(String idCours) {
            resultCalls++;
            return null;
        }
    }
}