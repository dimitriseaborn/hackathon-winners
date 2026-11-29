package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.brioAPI.dto.UserInfo;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class APIWithDummyEvaluation implements BrioAPI {
    private static final String DUMMY_EVALUATION_ID = "dummy-evaluation-today";
    private final BrioAPI delegate;

    public APIWithDummyEvaluation(BrioAPI delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public UserInfo getUserInfo() {
        return delegate.getUserInfo();
    }

    @Override
    public EchelleCote getEchelleCote(String idCour) {
        return delegate.getEchelleCote(idCour);
    }

    @Override
    public ListeSession getSessions() {
        return delegate.getSessions();
    }

    @Override
    public List<Cours> getListeCours(String session, Consumer<String> warnings) {
        List<Cours> courses = delegate.getListeCours(session, warnings);
        if (courses != null && !courses.isEmpty() && courses.get(0) != null) {
            Cours course = courses.get(0);
            boolean alreadyAdded = course.getEvaluations().stream()
                    .anyMatch(evaluation -> DUMMY_EVALUATION_ID.equals(evaluation.getId()));
            if (!alreadyAdded) {
                course.ajouterRemise(new Evaluation(DUMMY_EVALUATION_ID,
                        "Évaluation de démonstration", LocalDate.now().atTime(23, 59), 0, false));
            }
        }
        return courses;
    }

    @Override
    public List<Evaluation> getListeEvaluations(String idCour, String nomCours, Consumer<String> warnings) {
        return delegate.getListeEvaluations(idCour, nomCours, warnings);
    }

    @Override
    public ResultatsCours getResultatsCours(String idCours) {
        return delegate.getResultatsCours(idCours);
    }
}