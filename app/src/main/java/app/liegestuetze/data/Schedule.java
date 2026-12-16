package app.liegestuetze.data;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import app.liegestuetze.L;

/**
 * Trainingstage eines Plans: feste Wochentage, eine Anzahl Tage pro Woche oder pro Monat, oder frei.
 * Bei "pro Woche/Monat" wird ein Ruhetag empfohlen, wenn gestern trainiert wurde und die restlichen
 * Tage der Periode trotzdem reichen (Muskeln brauchen ca. 48 h, ACSM-Empfehlung 2-3 Tage pro Woche).
 */
public final class Schedule {
    public static final int FREE = 0, FIXED = 1, PER_WEEK = 2, PER_MONTH = 3;

    /** Ergebnis für einen Tag. */
    public static final int TRAIN = 0, REST = 1, DONE = 2;

    public final int mode;
    /** FIXED: Bit 0 = Montag ... Bit 6 = Sonntag. */
    public final int mask;
    /** PER_WEEK / PER_MONTH: Anzahl Trainingstage. */
    public final int count;

    public Schedule(int mode, int mask, int count) {
        this.mode = mode;
        this.mask = mask & 0x7F;
        this.count = Math.max(1, count);
    }

    public static Schedule free() { return new Schedule(FREE, 0, 3); }

    /** Standard für neue Pläne: Mo, Mi, Fr (wie das 100-Pushups-Programm). */
    public static Schedule standard() { return new Schedule(FIXED, 1 | 4 | 16, 3); }

    public static int monday(LocalDate d) { return d.getDayOfWeek().getValue() - 1; }

    public boolean dayOn(int monIndex) { return (mask & (1 << monIndex)) != 0; }

    /** Ungefähre Trainingstage pro Woche, für die Planberechnung. */
    public int perWeek() {
        switch (mode) {
            case FIXED: return Math.max(1, Integer.bitCount(mask));
            case PER_WEEK: return Math.min(7, count);
            case PER_MONTH: return Math.max(1, Math.min(7, Math.round(count * 7f / 30f)));
            default: return 3;
        }
    }

    /** Tage mit einer Session (Training oder Max-Check). */
    public static Set<LocalDate> trainedDays(List<Session> sessions) {
        Set<LocalDate> out = new HashSet<LocalDate>();
        for (Session s : sessions) {
            if (Session.PRAXIS.equals(s.type)) continue;
            out.add(java.time.Instant.ofEpochMilli(s.startedAt).atZone(ZoneId.systemDefault()).toLocalDate());
        }
        return out;
    }

    /** Status eines Tages: Trainingstag, Ruhetag oder (bei Woche/Monat) Soll schon erfüllt. */
    public int status(LocalDate day, Set<LocalDate> trained) {
        switch (mode) {
            case FIXED:
                return dayOn(monday(day)) ? TRAIN : REST;
            case PER_WEEK: {
                LocalDate start = day.minusDays(monday(day));
                return periodStatus(day, start, start.plusDays(6), trained);
            }
            case PER_MONTH: {
                LocalDate start = day.withDayOfMonth(1);
                return periodStatus(day, start, day.withDayOfMonth(day.lengthOfMonth()), trained);
            }
            default:
                return TRAIN;
        }
    }

    private int periodStatus(LocalDate day, LocalDate start, LocalDate end, Set<LocalDate> trained) {
        int done = 0;
        for (LocalDate d = start; d.isBefore(day); d = d.plusDays(1)) if (trained.contains(d)) done++;
        if (done >= count) return DONE;
        int needed = count - done;
        int left = (int) (end.toEpochDay() - day.toEpochDay()) + 1; // inkl. heute
        if (needed >= left) return TRAIN;
        // Ruhetag empfehlen, wenn gestern trainiert wurde und danach noch genug Tage bleiben.
        if (trained.contains(day.minusDays(1))) {
            // Mit Pause dazwischen braucht man für n Einheiten 2n-1 Tage; morgen geht es frühestens weiter.
            return 2 * needed - 1 <= left - 1 ? REST : TRAIN;
        }
        // Gleichmäßig verteilen: trainieren, sobald der Rückstand gegenüber dem Soll da ist.
        double share = count * ((day.toEpochDay() - start.toEpochDay() + 1) / (double) (end.toEpochDay() - start.toEpochDay() + 1));
        return done < Math.ceil(share - 1e-9) || 2 * needed - 1 >= left ? TRAIN : REST;
    }

    /** Nächster Trainingstag ab morgen (Annahme: heute wird so trainiert wie empfohlen). */
    public LocalDate nextTrainingDay(LocalDate today, Set<LocalDate> trained) {
        if (mode == FREE) return today.plusDays(1);
        Set<LocalDate> sim = new HashSet<LocalDate>(trained);
        if (status(today, sim) == TRAIN || sim.contains(today)) sim.add(today);
        for (int i = 1; i <= 62; i++) {
            LocalDate d = today.plusDays(i);
            if (status(d, sim) == TRAIN) return d;
        }
        return null;
    }

    public String describe() {
        switch (mode) {
            case FIXED: {
                String[] n = dayNames();
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < 7; i++) {
                    if (!dayOn(i)) continue;
                    if (b.length() > 0) b.append(", ");
                    b.append(n[i]);
                }
                return b.length() == 0 ? L.t("keine Tage gewählt", "no days chosen") : b.toString();
            }
            case PER_WEEK: return L.t(count + "× pro Woche", count + "× per week");
            case PER_MONTH: return L.t(count + "× pro Monat", count + "× per month");
            default: return L.t("ohne feste Tage", "no fixed days");
        }
    }

    public static String[] dayNames() {
        return L.en() ? new String[]{"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"}
                : new String[]{"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
    }

    public static String dayLabel(LocalDate d, LocalDate today) {
        long diff = d.toEpochDay() - today.toEpochDay();
        if (diff == 0) return L.t("heute", "today");
        if (diff == 1) return L.t("morgen", "tomorrow");
        String name = dayNames()[monday(d)];
        if (diff < 7) return name;
        return name + " " + d.getDayOfMonth() + "." + d.getMonthValue() + ".";
    }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("mode", mode);
        o.put("mask", mask);
        o.put("count", count);
        return o;
    }

    static Schedule fromJson(JSONObject o, Schedule def) {
        if (o == null) return def;
        return new Schedule(o.optInt("mode", def.mode), o.optInt("mask", def.mask), o.optInt("count", def.count));
    }
}
