import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

public class Statistiques {
    private Session session;

    public Statistiques(Session session) {
        this.session = session;
    }

    public void setSession(Session session){
        this.session = session;
    }

    public double moyenneCours(String coursID){
        return moyenneDe(getCours(coursID));
    }

    public double moyenneTotale(){
        return (session.cours().stream().mapToDouble(this::moyenneDe).filter(m -> m > 0).average().orElse(0);
    }


    public long evaluationRestante(){
        return session.cours().stream().flatMap(c -> c.evaluations().stream()).filter(e -> !e.estFaite()).count();
    }

    public List<Cours> courARisque(){
        return session.cours().stream().filter(c -> moyenneDe(c) < c.objectif()).toList();
    }

    public long jourRestant(){
        return Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), session.dateFin()));
    }

    public double simuler(String coursID, map<String, double> hyp){
        Cours cours = getCours(coursID);
        double poidsTotal = poidsTotal(cours);
        int somme = 0;
        for (Evaluation eval : cours.evaluation()){
            double note = eval.estFaite();
            ?eval.note(): hypotheses.getOrDefault(eval.id(), 0.0);
            somme += note * eval.poids();
        }
        return somme / poidsTotal;
    }

    public List<Evaluation> evaluationsNonFaites(String coursId) {
        return getCours(coursId).evaluations().stream().filter(eval -> !eval.estFaite()).toList();
    }

    public OptionalDouble noteNecessaire(String coursId) {
        Cours cours = getCours(coursId);
        double poidsTotal = poidsTotal(cours);
        double acquis = 0;
        double poidsRestant = 0;

        for (Evaluation eval : c.evaluations()) {
            if (eval.estFaite()) acquis += eval.note() * eval.poids();
            else poidsRestant += eval.poids();
        }
        if (poidsRestant == 0) return OptionalDouble.empty();

        double requis = (cours.objectif() * poidsTotal - acquis) / poidsRestant;
        return requis > 100 ? OptionalDouble.empty() : OptionalDouble.of(Math.max(0, requis));
    }

    public List<PointCourbe> courbeAvancement(String coursId) {
        List<Evaluation> faites = getCours(coursId).evaluations().stream()
                .filter(Evaluation::estFaite)
                .sorted(Comparator.comparing(Evaluation::date))
                .toList();

        List<PointCourbe> points = new ArrayList<>();
        double poidsCumul = 0, sommeToi = 0, sommeClasse = 0, poidsClasse = 0;



}
