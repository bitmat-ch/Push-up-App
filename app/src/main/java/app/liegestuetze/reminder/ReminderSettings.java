package app.liegestuetze.reminder;

import android.content.Context;
import android.content.SharedPreferences;

/** Einstellungen der täglichen Erinnerung (SharedPreferences "reminder"). */
public class ReminderSettings {
    public boolean enabled = false;
    public int hour = 18;          // ANNAHME: Standard 18:00 Uhr
    public int minute = 0;
    /** Bit 0 = Montag ... Bit 6 = Sonntag. ANNAHME: Standard jeden Tag. */
    public int dayMask = 0x7F;
    public boolean skipIfTrainedToday = true;

    public static ReminderSettings load(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences("reminder", Context.MODE_PRIVATE);
        ReminderSettings s = new ReminderSettings();
        s.enabled = p.getBoolean("enabled", false);
        s.hour = p.getInt("hour", 18);
        s.minute = p.getInt("minute", 0);
        s.dayMask = p.getInt("days", 0x7F);
        s.skipIfTrainedToday = p.getBoolean("skip", true);
        return s;
    }

    public void save(Context ctx) {
        ctx.getSharedPreferences("reminder", Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", enabled).putInt("hour", hour).putInt("minute", minute)
                .putInt("days", dayMask).putBoolean("skip", skipIfTrainedToday).apply();
    }

    /** dayIndex: 0 = Montag ... 6 = Sonntag. */
    public boolean isDayOn(int dayIndex) { return (dayMask & (1 << dayIndex)) != 0; }
    public void setDay(int dayIndex, boolean on) {
        dayMask = on ? (dayMask | (1 << dayIndex)) : (dayMask & ~(1 << dayIndex));
    }
}
