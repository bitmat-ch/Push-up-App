package app.liegestuetze.data;

import java.util.List;

/**
 * Empfiehlt nach einem Maximaltest einen eingebauten Pegel.
 * Faustregel (hundredpushups.com, StrongFirst): Trainingssätze liegen bei etwa 50 bis 75 % des Maximums.
 * Gewählt wird darum der Einstiegspegel (Stufe x-1) mit dem meisten Gesamtvolumen,
 * dessen größter Satz höchstens 70 % des Maximums beträgt.
 */
public final class Recommender {
    public static final double MAX_SHARE = 0.7;

    public static Plan recommend(List<Plan> plans, int max) {
        double limit = max * MAX_SHARE;
        Plan best = null, easiest = null;
        for (Plan p : plans) {
            if (!p.builtin() || p.step != 1) continue;
            if (easiest == null || p.total() < easiest.total()) easiest = p;
            int biggest = 0;
            for (int t : p.targets) biggest = Math.max(biggest, t);
            if (biggest > limit) continue;
            if (best == null || p.total() > best.total()) best = p;
        }
        return best != null ? best : easiest;
    }

    private Recommender() {}
}
