package app.liegestuetze.reminder;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import app.liegestuetze.data.SessionRepository;
import app.liegestuetze.stats.Stats;

/** Feuert zur eingestellten Zeit, zeigt die Benachrichtigung und plant den nächsten Termin. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Context ctx = context.getApplicationContext();
        ReminderSettings s = ReminderSettings.load(ctx);
        boolean trained = false;
        if (s.skipIfTrainedToday) {
            try {
                trained = Stats.pushupsToday(SessionRepository.get(ctx).getSessions(), System.currentTimeMillis()) > 0;
            } catch (RuntimeException e) { trained = false; }
        }
        if (s.enabled && !trained && trainingDay(ctx)) notify(ctx);
        ReminderScheduler.scheduleNext(ctx, s);
    }

    /** Nur an Trainingstagen des aktiven Plans erinnern (Plan ohne feste Tage: immer). */
    private static boolean trainingDay(Context ctx) {
        try {
            String ex = new app.liegestuetze.data.Settings(ctx).exercise();
            app.liegestuetze.data.Schedule sch = app.liegestuetze.data.ProgramStore.get(ctx).active(ex).schedule;
            if (sch.mode == app.liegestuetze.data.Schedule.FREE) return true;
            java.util.List<app.liegestuetze.data.Session> sessions =
                    app.liegestuetze.data.Exercise.filter(SessionRepository.get(ctx).getSessions(), ex);
            return sch.status(java.time.LocalDate.now(), app.liegestuetze.data.Schedule.trainedDays(sessions))
                    == app.liegestuetze.data.Schedule.TRAIN;
        } catch (RuntimeException e) {
            return true;
        }
    }

    @SuppressWarnings("deprecation")
    private static void notify(Context ctx) {
        ReminderScheduler.ensureChannel(ctx);
        Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        PendingIntent tap = null;
        if (launch != null) {
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            tap = PendingIntent.getActivity(ctx, 0, launch, flags);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, ReminderScheduler.CHANNEL_ID)
                : new Notification.Builder(ctx);
        b.setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(app.liegestuetze.L.t("Zeit für deine Session", "Time for your session"))
                .setContentText(app.liegestuetze.L.t("Heute noch keine Session. Deine Sets warten.", "No session yet today. Your sets are waiting."))
                .setAutoCancel(true);
        if (tap != null) b.setContentIntent(tap);
        try {
            ((NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE)).notify(1, b.build());
        } catch (SecurityException ignored) { /* Benachrichtigungen nicht erlaubt */ }
    }
}
