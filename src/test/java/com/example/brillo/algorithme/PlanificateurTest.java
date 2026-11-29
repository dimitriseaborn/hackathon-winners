package com.example.brillo.algorithme;

import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.CreneauEtude;
import com.example.brillo.domaine.Evaluation;
import com.example.brillo.domaine.PreferencesUtilisateur;
import com.example.brillo.domaine.SeanceEtude;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanificateurTest {
    private final LocalDateTime debut = LocalDate.now().plusDays(1).atTime(9, 0);
    private final Planificateur planificateur = new Planificateur();

    @Test
    void prioriseLaRemiseLaPlusUrgenteAvantUneRemisePlusPonderee() {
        Cours cours = creerCours("LOG", 15, debut.plusDays(10));
        Evaluation partiel = cours.getEvaluations().getFirst();
        partiel.setPonderation(35);
        Evaluation labo = new Evaluation("LAB8", "Labo 8", debut.plusMinutes(45), 5);
        labo.configurer(15, 0);
        cours.ajouterRemise(labo);
        CreneauEtude creneau = creneau(0, 30);

        var blocs = planificateur.genererPlanningParCreneaux(List.of(cours), List.of(creneau)).get(creneau);

        assertEquals(List.of(labo, partiel), blocs.stream().map(SeanceEtude::getRemise).toList());
    }

    @Test
    void departageLesRemisesDeMemePonderationSelonLaNoteVisee() {
        LocalDateTime echeance = debut.plusDays(2);
        Cours maths = creerCours("MAT", 30, echeance);
        Cours biologie = creerCours("BIO", 30, echeance);
        maths.setNoteEsperee(80);
        biologie.setNoteEsperee(75);
        CreneauEtude creneau = creneau(0, 15);
        List<Cours> cours = List.of(maths, biologie);

        var avant = planificateur.genererPlanningParCreneaux(cours, List.of(creneau));
        biologie.setNoteEsperee(90);
        var apres = planificateur.genererPlanningParCreneaux(cours, List.of(creneau));

        assertEquals(maths, avant.get(creneau).getFirst().getCours());
        assertEquals(biologie, apres.get(creneau).getFirst().getCours());
    }

    @Test
    void insertionRecalculeLesCreneauxSuivantsSansModifierLaProgression() {
        Cours cours = creerCours("MAT", 60, debut.plusDays(1));
        CreneauEtude matin = creneau(0, 15);
        CreneauEtude insertion = creneau(30, 30);
        CreneauEtude apresMidi = creneau(240, 60);

        var avant = planificateur.genererPlanningParCreneaux(List.of(cours), List.of(matin, apresMidi));
        var apres = planificateur.genererPlanningParCreneaux(List.of(cours), List.of(apresMidi, insertion, matin));

        assertEquals(List.of(matin, insertion, apresMidi), List.copyOf(apres.keySet()));
        assertEquals(15, duree(apres.get(matin)));
        assertEquals(45, duree(avant.get(apresMidi)));
        assertEquals(30, duree(apres.get(insertion)));
        assertEquals(15, duree(apres.get(apresMidi)));
        assertEquals(60, cours.getEvaluations().getFirst().calculerTempsRestant());
    }

    @Test
    void reserveLesBlocsCourtsAuDernierReste() {
        CreneauEtude court = creneau(0, 10);
        CreneauEtude suivant = creneau(30, 25);
        Cours cours = creerCours("MAT", 20, debut.plusDays(1));

        var resultat = planificateur.genererPlanningParCreneaux(List.of(cours), List.of(court, suivant));

        assertTrue(resultat.get(court).isEmpty());
        assertEquals(List.of(15, 5), resultat.get(suivant).stream().map(SeanceEtude::getDuree).toList());
    }

    @Test
    void choisitPlusieursMatieresSansLimiteConfiguree() {
        Cours maths = creerCours("MAT", 15, debut.plusDays(1));
        Cours biologie = creerCours("BIO", 15, debut.plusDays(1));
        CreneauEtude creneau = creneau(0, 30);

        var blocs = planificateur.genererPlanningParCreneaux(List.of(maths, biologie), List.of(creneau)).get(creneau);

        assertEquals(30, duree(blocs));
        assertEquals(2, blocs.stream().map(SeanceEtude::getCours).distinct().count());
    }

    @Test
    void respecteLHeureDeLEcheance() {
        Cours cours = creerCours("MAT", 45, debut.plusMinutes(20));
        CreneauEtude creneau = creneau(0, 60);

        var blocs = planificateur.genererPlanningParCreneaux(List.of(cours), List.of(creneau)).get(creneau);

        assertEquals(15, duree(blocs));
    }

    @Test
    void refuseLesCreneauxQuiSeChevauchent() {
        assertThrows(IllegalArgumentException.class, () ->
                planificateur.genererPlanningParCreneaux(List.of(), List.of(creneau(0, 30), creneau(15, 30))));
    }

    @Test
    void appliqueLaMemeTailleMinimaleAuPlanningJournalier() {
        Cours cours = creerCours("MAT", 45, debut.plusDays(1));
        LocalDate jour = debut.toLocalDate();
        PreferencesUtilisateur preferences = new PreferencesUtilisateur();
        preferences.setTempsDisponible(jour.getDayOfWeek(), 25);

        var planning = planificateur.genererPlanning(List.of(cours), preferences, jour, jour);

        assertEquals(15, planning.calculerTempsTotal());
    }

    private CreneauEtude creneau(int decalage, int minutes) {
        LocalDateTime debutCreneau = debut.plusMinutes(decalage);
        return new CreneauEtude(debutCreneau, debutCreneau.plusMinutes(minutes));
    }

    private static Cours creerCours(String id, int minutes, LocalDateTime echeance) {
        Cours cours = new Cours(id, id, 70, 90);
        Evaluation evaluation = new Evaluation(id, "Remise", echeance, 30);
        evaluation.configurer(minutes, 0);
        cours.ajouterRemise(evaluation);
        return cours;
    }

    private static int duree(List<SeanceEtude> blocs) {
        return blocs.stream().mapToInt(SeanceEtude::getDuree).sum();
    }
}
