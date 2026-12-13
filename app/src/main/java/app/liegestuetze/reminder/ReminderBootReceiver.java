package app.liegestuetze.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Nach Neustart, App-Update oder Zeitänderung den Alarm neu setzen. */
public class ReminderBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Context ctx = context.getApplicationContext();
        ReminderScheduler.cancel(ctx);
        ReminderScheduler.scheduleNext(ctx, ReminderSettings.load(ctx));
    }
}
