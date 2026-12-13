package app.liegestuetze.data;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Fortschritt zu Monats- und Jahreszielen und der nötige Tagesschnitt bis zum Periodenende. */
public final class Goals {
    public static final class Progress {
        public final int goal, done, daysLeft, perDay, expected;

        Progress(int goal, int done, int daysLeft, int expected) {
            this.goal = goal;
            this.done = done;
            this.daysLeft = daysLeft;
            this.expected = expected;
            int remaining = Math.max(0, goal - done);
            this.perDay = daysLeft <= 0 ? remaining : (int) Math.ceil(remaining / (double) daysLeft);
        }

        /** Vorsprung (+) oder Rückstand (-) gegenüber gleichmäßigem Verlauf bis einschließlich heute. */
        public int delta() { return done - expected; }

        public int percent() { return goal <= 0 ? 0 : Math.min(999, Math.round(done * 100f / goal)); }
    }

    private static LocalDate day(Session s) {
        return java.time.Instant.ofEpochMilli(s.startedAt).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** daysLeft zählt heute mit. */
    public static Progress month(List<Session> sessions, int goal, LocalDate today) {
        int done = 0;
        for (Session s : sessions) {
            LocalDate d = day(s);
            if (d.getYear() == today.getYear() && d.getMonthValue() == today.getMonthValue()) done += s.total();
        }
        int len = today.lengthOfMonth();
        int left = len - today.getDayOfMonth() + 1;
        int expected = Math.round(goal * today.getDayOfMonth() / (float) len);
        return new Progress(goal, done, left, expected);
    }

    public static Progress year(List<Session> sessions, int goal, LocalDate today) {
        int done = 0;
        for (Session s : sessions) if (day(s).getYear() == today.getYear()) done += s.total();
        int len = today.lengthOfYear();
        int left = len - today.getDayOfYear() + 1;
        int expected = Math.round(goal * today.getDayOfYear() / (float) len);
        return new Progress(goal, done, left, expected);
    }

    private Goals() {}
}
