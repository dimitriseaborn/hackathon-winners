
package com.example.brillo.algorithme;

import com.example.brillo.domaine.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.IntFunction;
import java.util.function.ToIntBiFunction;

public class Planificateur {

    private static final int TAILLE_BLOC = 15;

    private final CalculateurPriorite calculateurPriorite;

    // Constructeur
    public Planificateur() {
        this.calculateurPriorite = new CalculateurPriorite();
    }

    // Génération du planning
    public Planning genererPlanning(
            List<Cours> cours,
            PreferencesUtilisateur preferences,
            LocalDate dateDebut,
            LocalDate dateFin) {

        Planning planning = new Planning(dateDebut, dateFin);

        Map<Evaluation, Cours> coursParEvaluation = indexerEvaluations(cours);
        Map<Evaluation, Integer> tempsRestants = initialiserTempsRestants(coursParEvaluation);

        for (LocalDate jour = dateDebut; !jour.isAfter(dateFin); jour = jour.plusDays(1)) {
            LocalDate date = jour;
            int minutes = preferences.getTempsDisponible(date.getDayOfWeek());
            List<SeanceEtude> blocs = allouer(
                    minutes, tempsRestants, coursParEvaluation,
                    ecoulees -> date.atStartOfDay(),
                    (evaluation, ecoulees) -> date.isBefore(evaluation.getDateEvaluation().toLocalDate())
                            ? minutes - ecoulees : 0,
                    (evaluation, disponibles) -> calculerDisponibiliteAvantEcheance(
                            date, evaluation, preferences, disponibles));

            Map<Evaluation, Integer> durees = new LinkedHashMap<>();
            for (SeanceEtude bloc : blocs) {
                durees.merge(bloc.getRemise(), bloc.getDuree(), Integer::sum);
            }
            durees.forEach((evaluation, duree) -> planning.ajouterSeance(
                    new SeanceEtude(coursParEvaluation.get(evaluation), evaluation, date, duree)));
        }

        return planning;
    }

    /**
     * Attribue du travail aux créneaux dans l'ordre chronologique.
     * Après une insertion, repasser la liste complète conserve les attributions précédentes
     * si leurs créneaux et les évaluations sont inchangés.
     */
    public Map<CreneauEtude, List<SeanceEtude>> genererPlanningParCreneaux(
            List<Cours> cours, List<CreneauEtude> creneaux) {

        List<CreneauEtude> ordreChronologique = creneaux.stream()
                .sorted(Comparator.comparing(CreneauEtude::debut))
                .toList();
        Map<Evaluation, Cours> coursParEvaluation = indexerEvaluations(cours);
        Map<Evaluation, Integer> tempsRestants = initialiserTempsRestants(coursParEvaluation);
        Map<CreneauEtude, List<SeanceEtude>> resultat = new LinkedHashMap<>();

        CreneauEtude precedent = null;
        for (CreneauEtude creneau : ordreChronologique) {
            if (precedent != null && creneau.debut().isBefore(precedent.fin())) {
                throw new IllegalArgumentException("Les créneaux d’étude se chevauchent.");
            }

            List<SeanceEtude> blocs = allouer(
                    minutesEntre(creneau.debut(), creneau.fin()),
                    tempsRestants, coursParEvaluation, creneau.debut()::plusMinutes,
                    (evaluation, ecoulees) -> minutesEntre(creneau.debut().plusMinutes(ecoulees),
                            evaluation.getDateEvaluation().isBefore(creneau.fin())
                                    ? evaluation.getDateEvaluation() : creneau.fin()),
                    (evaluation, disponibles) -> disponibles);
            resultat.put(creneau, List.copyOf(blocs));
            precedent = creneau;
        }

        return Collections.unmodifiableMap(resultat);
    }

    private static int minutesEntre(LocalDateTime debut, LocalDateTime fin) {
        return (int) Math.clamp(Duration.between(debut, fin).toMinutes(), 0, Integer.MAX_VALUE);
    }

    private static Map<Evaluation, Cours> indexerEvaluations(List<Cours> cours) {
        Map<Evaluation, Cours> coursParEvaluation = new LinkedHashMap<>();
        for (Cours matiere : cours) {
            for (Evaluation evaluation : matiere.getEvaluationsRestantes()) {
                coursParEvaluation.put(evaluation, matiere);
            }
        }
        return coursParEvaluation;
    }

    private static Map<Evaluation, Integer> initialiserTempsRestants(Map<Evaluation, Cours> coursParEvaluation) {
        Map<Evaluation, Integer> tempsRestants = new LinkedHashMap<>();
        for (Evaluation evaluation : coursParEvaluation.keySet()) {
            tempsRestants.put(evaluation, evaluation.calculerTempsRestant());
        }
        return tempsRestants;
    }

    private List<SeanceEtude> allouer(
            int minutes,
            Map<Evaluation, Integer> tempsRestants,
            Map<Evaluation, Cours> coursParEvaluation,
            IntFunction<LocalDateTime> dateReference,
            ToIntBiFunction<Evaluation, Integer> minutesAdmissibles,
            ToIntBiFunction<Evaluation, Integer> disponibiliteAvantEcheance) {
        List<SeanceEtude> blocs = new ArrayList<>();

        int minutesEcoulees = 0;
        while (minutesEcoulees < minutes) {
            Evaluation meilleureEvaluation = null;
            double meilleurePonderation = -1;
            double meilleurePriorite = -1;
            int meilleureDuree = 0;
            LocalDateTime reference = dateReference.apply(minutesEcoulees);

            for (var entree : tempsRestants.entrySet()) {
                Evaluation evaluation = entree.getKey();
                int tempsRestant = entree.getValue();
                Cours cours = coursParEvaluation.get(evaluation);
                if (tempsRestant <= 0) {
                    continue;
                }

                int disponibles = minutesAdmissibles.applyAsInt(evaluation, minutesEcoulees);
                int duree = Math.min(TAILLE_BLOC, tempsRestant);
                if (disponibles < duree) {
                    continue;
                }

                double priorite = calculateurPriorite.calculerPriorite(
                        cours, evaluation, reference, tempsRestant,
                        disponibiliteAvantEcheance.applyAsInt(evaluation, disponibles));
                double ponderation = evaluation.getPonderation();
                if (ponderation > meilleurePonderation
                        || (ponderation == meilleurePonderation && priorite > meilleurePriorite)) {
                    meilleurePonderation = ponderation;
                    meilleurePriorite = priorite;
                    meilleureEvaluation = evaluation;
                    meilleureDuree = duree;
                }
            }

            if (meilleureEvaluation == null) {
                break;
            }

            Cours cours = coursParEvaluation.get(meilleureEvaluation);
            tempsRestants.put(meilleureEvaluation, tempsRestants.get(meilleureEvaluation) - meilleureDuree);
            blocs.add(new SeanceEtude(cours, meilleureEvaluation, reference.toLocalDate(), meilleureDuree));
            minutesEcoulees += meilleureDuree;
        }

        return blocs;
    }

    // Calcul des disponibilités avant une échéance
    private int calculerDisponibiliteAvantEcheance(
            LocalDate jour,
            Evaluation evaluation,
            PreferencesUtilisateur preferences,
            int tempsDisponibleAujourdHui) {

        LocalDate dateEcheance =
                evaluation.getDateEvaluation().toLocalDate();

        if (!jour.isBefore(dateEcheance)) {
            return 0;
        }

        int tempsTotal = tempsDisponibleAujourdHui;

        LocalDate date = jour.plusDays(1);

        while (date.isBefore(dateEcheance)) {

            tempsTotal += preferences.getTempsDisponible(
                    date.getDayOfWeek());

            date = date.plusDays(1);
        }

        return tempsTotal;
    }
}
