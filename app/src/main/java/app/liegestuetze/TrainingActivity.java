package app.liegestuetze;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.List;

import app.liegestuetze.data.Exercise;
import app.liegestuetze.data.Plan;
import app.liegestuetze.data.PlanStore;
import app.liegestuetze.data.Session;
import app.liegestuetze.data.SessionRepository;
import app.liegestuetze.data.Settings;

/** Trainingsübersicht: aktueller Pegel, Niveau-Punkte, Fortschritt, heutige Sätze. */
public class TrainingActivity extends Activity {
    private Settings settings;
    private TextView planName, planTargets, today, todayTotal, note, progressLabel;
    private LinearLayout dots;
    private ProgressBar progress;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        settings = new Settings(this);
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, L.t("Training · ", "Workout · ") + Exercise.name(settings.exercise())));

        LinearLayout card = Ui.vertical(this);
        card.setBackground(Ui.rounded(this, Ui.CARD, 6));
        int p = Ui.dp(this, 20);
        card.setPadding(p, p, p, p);
        planName = Ui.text(this, "", 22, Ui.GREEN, true);
        card.addView(planName);
        planTargets = Ui.text(this, "", 16, 0xFF555555, false);
        card.addView(planTargets);

        dots = Ui.horizontal(this);
        card.addView(dots, Ui.fillWidth(this, 0, 16));
        progressLabel = Ui.text(this, "", 15, 0xFF333333, false);
        card.addView(progressLabel, Ui.fillWidth(this, 0, 16));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(3);
        progress.setProgressTintList(ColorStateList.valueOf(Ui.GREEN));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF999999));
        card.addView(progress, Ui.fillWidth(this, 20, 8));

        View line = new View(this);
        line.setBackgroundColor(0xFFAAAAAA);
        card.addView(line, Ui.fillWidth(this, 1, 16));
        LinearLayout row = Ui.horizontal(this);
        row.addView(Ui.text(this, L.t("Heute", "Today"), 15, 0xFF333333, false), Ui.weight(1));
        row.addView(Ui.text(this, L.t("Gesamt", "Total"), 15, 0xFF333333, false));
        card.addView(row, Ui.fillWidth(this, 0, 12));
        LinearLayout row2 = Ui.horizontal(this);
        today = Ui.text(this, "", 18, 0xFF333333, false);
        row2.addView(today, Ui.weight(1));
        todayTotal = Ui.text(this, "", 18, 0xFF222222, true);
        row2.addView(todayTotal);
        card.addView(row2, Ui.fillWidth(this, 0, 4));
        note = Ui.text(this, "", 13, 0xFF666666, false);
        card.addView(note, Ui.fillWidth(this, 0, 10));

        LinearLayout.LayoutParams cardLp = Ui.fillWidth(this, 0, 24);
        cardLp.leftMargin = cardLp.rightMargin = Ui.dp(this, 20);
        root.addView(card, cardLp);

        root.addView(new View(this), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout buttons = Ui.vertical(this);
        int pad = Ui.dp(this, 32);
        buttons.setPadding(pad, 0, pad, Ui.dp(this, 48));
        Button start = Ui.yellow(this, "START");
        start.setTextSize(24);
        start.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(TrainingActivity.this, WorkoutActivity.class)); }
        });
        buttons.addView(start, Ui.fillWidth(this, 60, 0));
        Button pick = Ui.yellow(this, L.t("Wähle Pegel", "Choose level"));
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(TrainingActivity.this, LevelActivity.class)); }
        });
        buttons.addView(pick, Ui.fillWidth(this, 60, 14));
        root.addView(buttons);
        setContentView(root);
    }

    static Plan currentPlan(Activity a, Settings s) {
        String ex = s.exercise();
        PlanStore store = PlanStore.get(a);
        Plan p = store.find(ex, s.planId(ex));
        if (p == null) p = store.plans(ex).get(0);
        return p;
    }

    @Override protected void onResume() {
        super.onResume();
        String ex = settings.exercise();
        Plan plan = currentPlan(this, settings);
        planName.setText(plan.name);
        planTargets.setText(L.t("Ziel: ", "Goal: ") + plan.targetsText() + "  (" + plan.total() + ")  ·  " + L.t("Pause ", "Rest ") + Plan.restText(plan.restSeconds)
                + (settings.guided() ? "  ·  Tempo " + plan.tempoText() : ""));

        dots.removeAllViews();
        boolean b = plan.builtin();
        dots.setVisibility(b ? View.VISIBLE : View.GONE);
        progress.setVisibility(b ? View.VISIBLE : View.GONE);
        progressLabel.setVisibility(b ? View.VISIBLE : View.GONE);
        if (b) {
            for (int l = 1; l <= PlanStore.LEVELS; l++) {
                View d = new View(this);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                boolean cur = l == plan.level;
                g.setColor(cur ? Ui.GREEN : (l < plan.level ? 0xFF8DB86B : 0xFFBBBBBB));
                g.setStroke(Ui.dp(this, 2), cur ? 0xFF2E6B00 : 0xFF999999);
                d.setBackground(g);
                int size = Ui.dp(this, cur ? 26 : 20);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                lp.rightMargin = Ui.dp(this, 10);
                lp.gravity = Gravity.CENTER_VERTICAL;
                dots.addView(d, lp);
            }
            progress.setProgress(plan.step);
            progressLabel.setText(L.t("Stufe " + plan.step + " von 3 auf Niveau " + plan.level, "Step " + plan.step + " of 3 on level " + plan.level));
        }

        List<Session> sessions = Exercise.filter(SessionRepository.get(this).getSessions(), ex);
        Session last = null;
        int sum = 0;
        LocalDate now = LocalDate.now();
        for (Session s : sessions) {
            if (!dayOf(s).equals(now)) continue;
            sum += s.total();
            if (Session.TRAINING.equals(s.type) && (last == null || s.startedAt > last.startedAt)) last = s;
        }
        if (last == null) {
            today.setText("–");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int v : last.sets) sb.append(v).append(' ');
            today.setText(sb.toString().trim());
        }
        todayTotal.setText(String.valueOf(sum));
        String n = "";
        if (plan.estimated) n = L.t("Die Zielwerte dieses Niveaus sind geschätzt. Du kannst sie unter „Wähle Pegel“ anpassen.", "This level's targets are estimated. You can adjust them under “Choose level”.");
        else if (plan.modified) n = L.t("Von dir angepasstes Niveau.", "Level modified by you.");
        note.setText(n);
        note.setVisibility(n.length() > 0 ? View.VISIBLE : View.GONE);
    }

    static LocalDate dayOf(Session s) {
        return java.time.Instant.ofEpochMilli(s.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
    }
}
