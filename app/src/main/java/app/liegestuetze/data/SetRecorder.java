package app.liegestuetze.data;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet während eines Trainings Satzbeginn, Satzende und Zeitstempel jeder Wiederholung auf. */
public final class SetRecorder {
    private final long startedAt = System.currentTimeMillis();
    private final List<Long> starts = new ArrayList<Long>();
    private final List<Long> ends = new ArrayList<Long>();
    private final List<List<Long>> reps = new ArrayList<List<Long>>();

    public long startedAt() { return startedAt; }

    /** Neuen Satz beginnen (Index = Anzahl bisheriger Sätze). */
    public void startSet() {
        starts.add(System.currentTimeMillis());
        ends.add(0L);
        reps.add(new ArrayList<Long>());
    }

    public void rep() {
        if (reps.isEmpty()) startSet();
        reps.get(reps.size() - 1).add(System.currentTimeMillis());
    }

    /** Korrektur -1: letzten Zeitstempel des laufenden Satzes entfernen. */
    public void undoRep() {
        if (reps.isEmpty()) return;
        List<Long> r = reps.get(reps.size() - 1);
        if (!r.isEmpty()) r.remove(r.size() - 1);
    }

    public void endSet() {
        if (ends.isEmpty()) return;
        int i = ends.size() - 1;
        if (ends.get(i) == 0L) ends.set(i, System.currentTimeMillis());
    }

    public int setCount() { return starts.size(); }

    /** Baut die Session; nur die ersten n Sätze werden übernommen. */
    public Session build(String type, String planId, int[] sets, int[] targets, String exercise) {
        endSet();
        int n = Math.min(sets.length, starts.size());
        long[] s = new long[n], e = new long[n];
        long[][] r = new long[n][];
        for (int i = 0; i < n; i++) {
            s[i] = starts.get(i);
            e[i] = ends.get(i);
            List<Long> l = reps.get(i);
            r[i] = new long[l.size()];
            for (int k = 0; k < r[i].length; k++) r[i][k] = l.get(k);
        }
        return new Session(startedAt, startedAt, type, planId, sets, targets, exercise,
                System.currentTimeMillis(), s, e, r);
    }
}
