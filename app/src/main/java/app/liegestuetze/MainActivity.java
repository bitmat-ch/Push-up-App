package app.liegestuetze;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.liegestuetze.data.Exercise;
import app.liegestuetze.data.Settings;
import app.liegestuetze.reminder.ReminderDialog;
import app.liegestuetze.stats.HomeHeaderView;
import app.liegestuetze.stats.StatsActivity;

/** Startseite: Kopfzeile mit Rekord/Gesamt/Durchschnitt, Buttons Training, Praxis, Rekord. */
public class MainActivity extends Activity {
    private HomeHeaderView header;
    private Settings settings;
    private TextView tabPush, tabPull, bigTitle, subTitle, goalView;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        settings = new Settings(this);
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);

        // Kopfzeile (Rekord/Gesamt/Durchschnitt, Glocke, Zahnrad)
        header = new HomeHeaderView(this);
        header.setOnReminderClick(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ReminderDialog.show(MainActivity.this, new Runnable() {
                    @Override public void run() { header.refresh(); }
                });
            }
        });
        header.setOnSettingsClick(open(SettingsActivity.class));
        root.addView(header);

        // Übungswahl
        LinearLayout tabs = Ui.horizontal(this);
        tabs.setPadding(Ui.dp(this, 32), Ui.dp(this, 20), Ui.dp(this, 32), 0);
        tabPush = tab(Exercise.PUSHUP);
        tabPull = tab(Exercise.PULLUP);
        LinearLayout.LayoutParams t1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
        t1.rightMargin = Ui.dp(this, 6);
        LinearLayout.LayoutParams t2 = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
        t2.leftMargin = Ui.dp(this, 6);
        tabs.addView(tabPush, t1);
        tabs.addView(tabPull, t2);
        root.addView(tabs);

        // Titel
        FrameLayout hero = new FrameLayout(this);
        LinearLayout titles = Ui.vertical(this);
        titles.setGravity(Gravity.CENTER);
        bigTitle = Ui.text(this, "", 34, Ui.YELLOW, true);
        bigTitle.setGravity(Gravity.CENTER);
        titles.addView(bigTitle);
        subTitle = Ui.text(this, "", 16, Ui.MUTED, false);
        subTitle.setGravity(Gravity.CENTER);
        titles.addView(subTitle);
        goalView = Ui.text(this, "", 15, Ui.TEXT, false);
        goalView.setGravity(Gravity.CENTER);
        goalView.setBackground(Ui.rounded(this, 0xFF2A2A2A, 10));
        goalView.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        goalView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editGoals(); }
        });
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gl.topMargin = Ui.dp(this, 14);
        titles.addView(goalView, gl);
        hero.addView(titles, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(hero, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Buttons
        LinearLayout buttons = Ui.vertical(this);
        int pad = Ui.dp(this, 32);
        buttons.setPadding(pad, 0, pad, Ui.dp(this, 40));
        Button training = Ui.yellow(this, L.t("TRAINING", "WORKOUT"));
        training.setTextSize(24);
        training.setOnClickListener(open(TrainingActivity.class));
        buttons.addView(training, Ui.fillWidth(this, 64, 0));
        LinearLayout row = Ui.horizontal(this);
        Button praxis = Ui.yellow(this, L.t("PRAXIS", "PRACTICE"));
        praxis.setOnClickListener(open(PracticeActivity.class));
        Button rekord = Ui.grey(this, L.t("REKORD", "STATS"));
        rekord.setOnClickListener(open(StatsActivity.class));
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1);
        l1.rightMargin = Ui.dp(this, 8);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1);
        l2.leftMargin = Ui.dp(this, 8);
        row.addView(praxis, l1);
        row.addView(rekord, l2);
        buttons.addView(row, Ui.fillWidth(this, 0, 16));
        Button maxTest = Ui.dark(this, L.t("MAXIMALTEST", "MAX TEST"));
        maxTest.setOnClickListener(open(MaxTestActivity.class));
        buttons.addView(maxTest, Ui.fillWidth(this, 56, 16));
        root.addView(buttons);

        setContentView(root);
    }

    private View.OnClickListener open(final Class<?> cls) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, cls)); }
        };
    }

    private TextView tab(final String ex) {
        TextView t = Ui.text(this, Exercise.name(ex), 17, Ui.YELLOW, true);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { settings.setExercise(ex); refresh(); }
        });
        return t;
    }

    private void refresh() {
        String ex = settings.exercise();
        boolean push = Exercise.PUSHUP.equals(ex);
        tabPush.setBackground(Ui.rounded(this, push ? Ui.YELLOW : Ui.ROW, 10));
        tabPush.setTextColor(push ? Ui.DARK : Ui.YELLOW);
        tabPull.setBackground(Ui.rounded(this, !push ? Ui.YELLOW : Ui.ROW, 10));
        tabPull.setTextColor(!push ? Ui.DARK : Ui.YELLOW);
        bigTitle.setText(Exercise.name(ex).toUpperCase(L.locale()));
        int max = settings.maxReps(ex);
        String maxLine = max > 0
                ? "\nMaximum: " + max + " (" + new java.text.SimpleDateFormat(L.en() ? "MM/dd/yyyy" : "dd.MM.yyyy", L.locale()).format(new java.util.Date(settings.maxDate(ex))) + ")"
                : L.t("\nNoch kein Maximaltest", "\nNo max test yet");
        subTitle.setText((push ? L.t("Sätze \u00b7 Pause \u00b7 Nase tippt mit", "Sets \u00b7 rest \u00b7 count with your nose")
                : L.t("Sätze \u00b7 Pause \u00b7 Wiederholungen eintragen", "Sets \u00b7 rest \u00b7 enter your reps")) + maxLine);
        renderGoals(ex);
        header.refresh();
    }

    private void renderGoals(String ex) {
        int mg = settings.monthGoal(ex), yg = settings.yearGoal(ex);
        if (mg <= 0 && yg <= 0) {
            goalView.setText(L.t("\uD83C\uDFAF Ziel setzen (Monat / Jahr)", "\uD83C\uDFAF Set a goal (month / year)"));
            goalView.setTextColor(Ui.YELLOW);
            return;
        }
        goalView.setTextColor(Ui.TEXT);
        java.util.List<app.liegestuetze.data.Session> s = Exercise.filter(app.liegestuetze.data.SessionRepository.get(this).getSessions(), ex);
        java.time.LocalDate today = java.time.LocalDate.now();
        StringBuilder b = new StringBuilder();
        if (mg > 0) b.append(goalLine(L.t("Monatsziel", "Month goal"), app.liegestuetze.data.Goals.month(s, mg, today)));
        if (yg > 0) {
            if (b.length() > 0) b.append("\n");
            b.append(goalLine(L.t("Jahresziel", "Year goal"), app.liegestuetze.data.Goals.year(s, yg, today)));
        }
        goalView.setText(b.toString());
    }

    private String goalLine(String label, app.liegestuetze.data.Goals.Progress p) {
        String line = "\uD83C\uDFAF " + label + ": " + p.done + " / " + p.goal + " (" + p.percent() + " %)";
        if (p.done >= p.goal) return line + L.t("  \u2713 erreicht", "  \u2713 reached");
        int d = p.delta();
        return line + "\n" + L.t("noch ", "") + p.perDay + L.t(" pro Tag", " per day to go") + "  \u00b7  "
                + (d >= 0 ? "+" + d + L.t(" vor Plan", " ahead") : d + L.t(" hinter Plan", " behind"));
    }

    private void editGoals() {
        final String ex = settings.exercise();
        LinearLayout box = Ui.vertical(this);
        int p = Ui.dp(this, 20);
        box.setPadding(p, p / 2, p, 0);
        final android.widget.EditText month = number(settings.monthGoal(ex));
        final android.widget.EditText year = number(settings.yearGoal(ex));
        box.addView(Ui.text(this, L.t("Monatsziel (0 = keins)", "Monthly goal (0 = none)"), 14, Ui.MUTED, false));
        box.addView(month);
        box.addView(Ui.text(this, L.t("Jahresziel (0 = keins)", "Yearly goal (0 = none)"), 14, Ui.MUTED, false));
        box.addView(year);
        new android.app.AlertDialog.Builder(this)
                .setTitle(L.t("Ziele: ", "Goals: ") + Exercise.name(ex))
                .setView(box)
                .setPositiveButton(L.t("Speichern", "Save"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        settings.setGoals(ex, parse(month), parse(year));
                        refresh();
                    }
                })
                .setNegativeButton(L.t("Abbrechen", "Cancel"), null)
                .show();
    }

    private android.widget.EditText number(int v) {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setText(v > 0 ? String.valueOf(v) : "");
        e.setTextColor(Ui.TEXT);
        return e;
    }

    private static int parse(android.widget.EditText e) {
        try { return Math.max(0, Integer.parseInt(e.getText().toString().trim())); } catch (NumberFormatException x) { return 0; }
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }
}
