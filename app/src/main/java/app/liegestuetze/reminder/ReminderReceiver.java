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
        if (s.enabled && !trained) notify(ctx);
        ReminderScheduler.scheduleNext(ctx, s);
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
                .setContentTitle(app.liegestuetze.L.t("Zeit für dein Training", "Time for your workout"))
                .setContentText(app.liegestuetze.L.t("Heute noch kein Training. Deine Sätze warten.", "No workout yet today. Your sets are waiting."))
                .setAutoCancel(true);
        if (tap != null) b.setContentIntent(tap);
        try {
            ((NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE)).notify(1, b.build());
        } catch (SecurityException ignored) { /* Benachrichtigungen nicht erlaubt */ }
    }
}
