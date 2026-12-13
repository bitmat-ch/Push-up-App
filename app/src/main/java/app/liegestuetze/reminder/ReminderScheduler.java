package app.liegestuetze.reminder;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** Plant den nächsten Erinnerungstermin per AlarmManager (ohne Exakt-Alarm-Berechtigung). */
public final class ReminderScheduler {
    public static final String CHANNEL_ID = "daily_reminder";
    private static final int REQUEST = 4711;

    private ReminderScheduler() {}

    public static void apply(Context ctx, ReminderSettings s) {
        s.save(ctx);
        cancel(ctx);
        scheduleNext(ctx, s);
    }

    public static void scheduleNext(Context ctx, ReminderSettings s) {
        if (!s.enabled || s.dayMask == 0) return;
        long at = nextTrigger(System.currentTimeMillis(), s);
        if (at < 0) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        // Inexakt: kann ein paar Minuten später kommen, reicht für eine Erinnerung.
        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx));
        else am.set(AlarmManager.RTC_WAKEUP, at, pending(ctx));
    }

    public static void cancel(Context ctx) {
        ((AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE)).cancel(pending(ctx));
    }

    /** Nächster Zeitpunkt nach nowMillis an einem eingeschalteten Wochentag, sonst -1. */
    static long nextTrigger(long nowMillis, ReminderSettings s) {
        for (int offset = 0; offset <= 7; offset++) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(nowMillis);
            c.add(Calendar.DAY_OF_MONTH, offset);
            c.set(Calendar.HOUR_OF_DAY, s.hour);
            c.set(Calendar.MINUTE, s.minute);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            if (c.getTimeInMillis() > nowMillis && s.isDayOn(mondayIndex(c))) return c.getTimeInMillis();
        }
        return -1;
    }

    /** Calendar-Wochentag zu 0 = Montag ... 6 = Sonntag. */
    static int mondayIndex(Calendar c) {
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
    }

    private static PendingIntent pending(Context ctx) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(ctx, REQUEST, new Intent(ctx, ReminderReceiver.class), flags);
    }

    static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, app.liegestuetze.L.t("Tägliche Erinnerung", "Daily reminder"), NotificationManager.IMPORTANCE_DEFAULT));
        }
    }
}
