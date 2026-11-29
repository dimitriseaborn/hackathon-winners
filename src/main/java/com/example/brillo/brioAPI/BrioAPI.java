package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.brioAPI.dto.UserInfo;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;

import java.util.List;
import java.util.function.Consumer;

public interface BrioAPI {
    UserInfo getUserInfo();

    EchelleCote getEchelleCote(String idCour);

    ListeSession getSessions();

    List<Cours> getListeCours(String session, Consumer<String> warnings);

    List<Evaluation> getListeEvaluations(String idCour, String nomCours, Consumer<String> warnings);

    ResultatsCours getResultatsCours(String idCours);
}