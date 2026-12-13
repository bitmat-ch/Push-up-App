package app.liegestuetze.reminder;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TimePicker;

import java.util.Locale;

/**
 * Dialog hinter der Glocke: an/aus, Uhrzeit, Wochentage, "nicht erinnern wenn schon trainiert".
 * Aufruf: ReminderDialog.show(activity, onSaved) – onSaved darf null sein.
 */
public final class ReminderDialog {
    private static final String[] DAYS_DE = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
    private static final String[] DAYS_EN = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};
    public static final int PERMISSION_REQUEST = 4712;

    private ReminderDialog() {}

    public static void show(final Activity a, final Runnable onSaved) {
        final ReminderSettings s = ReminderSettings.load(a);
        final float dp = a.getResources().getDisplayMetrics().density;
        int pad = Math.round(20 * dp);

        final LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad / 2, pad, 0);

        final Switch enabled = new Switch(a);
        enabled.setText(app.liegestuetze.L.t("Erinnerung aktiv", "Reminder on"));
        enabled.setChecked(s.enabled);
        col.addView(enabled);

        final LinearLayout details = new LinearLayout(a);
        details.setOrientation(LinearLayout.VERTICAL);
        col.addView(details);

        final Button time = new Button(a);
        time.setAllCaps(false);
        time.setText(fmtTime(s));
        time.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new TimePickerDialog(a, new TimePickerDialog.OnTimeSetListener() {
                    @Override public void onTimeSet(TimePicker p, int h, int m) {
                        s.hour = h; s.minute = m; time.setText(fmtTime(s));
                    }
                }, s.hour, s.minute, true).show();
            }
        });
        details.addView(time);

        LinearLayout days = new LinearLayout(a);
        days.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout days2 = new LinearLayout(a);
        days2.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            CheckBox cb = new CheckBox(a);
            cb.setText((app.liegestuetze.L.en() ? DAYS_EN : DAYS_DE)[i]);
            cb.setChecked(s.isDayOn(i));
            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton b, boolean on) { s.setDay(idx, on); }
            });
            (i < 4 ? days : days2).addView(cb);
        }
        details.addView(days);
        details.addView(days2);

        final Switch skip = new Switch(a);
        skip.setText(app.liegestuetze.L.t("Nicht erinnern, wenn heute schon trainiert", "Skip if I already trained today"));
        skip.setChecked(s.skipIfTrainedToday);
        details.addView(skip);

        details.setVisibility(s.enabled ? View.VISIBLE : View.GONE);
        enabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                details.setVisibility(on ? View.VISIBLE : View.GONE);
                if (on) requestNotificationPermission(a);
            }
        });

        ScrollView scroll = new ScrollView(a);
        scroll.addView(col);

        new AlertDialog.Builder(a)
                .setTitle(app.liegestuetze.L.t("Tägliche Erinnerung", "Daily reminder"))
                .setView(scroll)
                .setNegativeButton(app.liegestuetze.L.t("Abbrechen", "Cancel"), null)
                .setPositiveButton(app.liegestuetze.L.t("Speichern", "Save"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        s.enabled = enabled.isChecked();
                        s.skipIfTrainedToday = skip.isChecked();
                        ReminderScheduler.apply(a, s);
                        if (onSaved != null) onSaved.run();
                    }
                })
                .show();
    }

    private static void requestNotificationPermission(Activity a) {
        if (Build.VERSION.SDK_INT >= 33
                && a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST);
        }
    }

    private static String fmtTime(ReminderSettings s) {
        return String.format(Locale.GERMANY, app.liegestuetze.L.t("Uhrzeit: %02d:%02d", "Time: %02d:%02d"), s.hour, s.minute);
    }
}
