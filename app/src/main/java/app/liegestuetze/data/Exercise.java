package app.liegestuetze.data;

import java.util.ArrayList;
import java.util.List;

/** Übungen: Liegestütze (Zählen per Sensor/Tipp) und Klimmzüge (manuelle Eingabe). */
public final class Exercise {
    public static final String PUSHUP = "PUSHUP";
    public static final String PULLUP = "PULLUP";

    public static String name(String ex) { return PULLUP.equals(ex) ? app.liegestuetze.L.t("Klimmzüge", "Pull-ups") : app.liegestuetze.L.t("Liegestütze", "Push-ups"); }

    public static String singular(String ex) { return PULLUP.equals(ex) ? app.liegestuetze.L.t("Klimmzug", "Pull-up") : app.liegestuetze.L.t("Liegestütz", "Push-up"); }

    /** Manuelle Eingabe statt Sensor/Tipp-Zählung. */
    public static boolean manual(String ex) { return PULLUP.equals(ex); }

    /**
     * ANNAHME: ca. 0,4 kcal pro Liegestütz und ca. 1 kcal pro Klimmzug
     * (grobe Schätzwerte, abhängig vom Körpergewicht).
     */
    public static float kcal(String ex) { return PULLUP.equals(ex) ? 1.0f : 0.4f; }

    public static List<Session> filter(List<Session> all, String ex) {
        List<Session> out = new ArrayList<Session>();
        for (Session s : all) if (ex.equals(s.exercise)) out.add(s);
        return out;
    }

    private Exercise() {}
}
