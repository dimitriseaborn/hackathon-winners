package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.brioAPI.dto.UserInfo;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class APIWithDummyEvaluationTest {
    @Test
    void delegatesAllApiMethodsAndAddsOneNonSummativeEvaluationForToday() {
        Cours course = new Cours("course-1", "Algorithms", "CS-101", 0, 0);
        RecordingAPI delegate = new RecordingAPI(List.of(course));
        APIWithDummyEvaluation decoratedApi = new APIWithDummyEvaluation(delegate);

        assertNull(decoratedApi.getUserInfo());
        assertNull(decoratedApi.getEchelleCote("course-1"));
        assertNull(decoratedApi.getSessions());
        assertSame(delegate.courses, decoratedApi.getListeCours("A26", ignored -> { }));
        assertNull(decoratedApi.getListeEvaluations("course-1", "Algorithms", ignored -> { }));
        assertNull(decoratedApi.getResultatsCours("course-1"));

        assertEquals(List.of("getUserInfo", "getEchelleCote", "getSessions", "getListeCours",
                "getListeEvaluations", "getResultatsCours"), delegate.calls);
        List<Evaluation> evaluations = course.getEvaluations();
        assertEquals(1, evaluations.size());
        assertEquals("dummy-evaluation-today", evaluations.get(0).getId());
        assertEquals(LocalDate.now(), evaluations.get(0).getDateEvaluation().toLocalDate());
        assertFalse(evaluations.get(0).isSommativePonderation());
    }

    @Test
    void doesNotAddAnotherDummyEvaluationWhenTheSameCourseIsReturnedAgain() {
        Cours course = new Cours("course-1", "Algorithms", "CS-101", 0, 0);
        RecordingAPI delegate = new RecordingAPI(List.of(course));
        APIWithDummyEvaluation decoratedApi = new APIWithDummyEvaluation(delegate);

        decoratedApi.getListeCours("A26", null);
        decoratedApi.getListeCours("A26", null);

        assertEquals(1, course.getEvaluations().size());
    }

    @Test
    void handlesAnEmptyCourseList() {
        APIWithDummyEvaluation decoratedApi = new APIWithDummyEvaluation(new RecordingAPI(List.of()));

        assertTrue(decoratedApi.getListeCours("A26", null).isEmpty());
    }

    private static final class RecordingAPI implements BrioAPI {
        private final List<Cours> courses;
        private final List<String> calls = new ArrayList<>();

        private RecordingAPI(List<Cours> courses) {
            this.courses = courses;
        }

        @Override
        public UserInfo getUserInfo() {
            calls.add("getUserInfo");
            return null;
        }

        @Override
        public EchelleCote getEchelleCote(String idCour) {
            calls.add("getEchelleCote");
            return null;
        }

        @Override
        public ListeSession getSessions() {
            calls.add("getSessions");
            return null;
        }

        @Override
        public List<Cours> getListeCours(String session, Consumer<String> warnings) {
            calls.add("getListeCours");
            return courses;
        }

        @Override
        public List<Evaluation> getListeEvaluations(String idCour, String nomCours, Consumer<String> warnings) {
            calls.add("getListeEvaluations");
            return null;
        }

        @Override
        public ResultatsCours getResultatsCours(String idCours) {
            calls.add("getResultatsCours");
            return null;
        }
    }
}