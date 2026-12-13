package app.liegestuetze;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import app.liegestuetze.data.Exercise;
import app.liegestuetze.data.Plan;
import app.liegestuetze.data.PlanStore;
import app.liegestuetze.data.Session;
import app.liegestuetze.data.SessionRepository;
import app.liegestuetze.data.SetRecorder;
import app.liegestuetze.data.Settings;

/**
 * Das eigentliche Training: Sätze mit Pausentimer dazwischen.
 * Liegestütze: Zählen per Nasentipp und/oder Näherungssensor. Klimmzüge: Eingabe pro Satz.
 * Optional geführter Modus mit Tempo-Vorgabe. Zeichnet Zeitstempel jeder Wiederholung auf.
 */
public class WorkoutActivity extends Activity implements RepCounter.Callback, TempoGuide.Listener {
    private static final int COUNTING = 0, REST = 1, DONE = 2;

    private Settings settings;
    private RepCounter counter;
    private TempoGuide guide;
    private SetRecorder rec;
    private Plan plan;
    private String ex;
    private boolean manual;
    private int[] reps;
    private int setIndex;
    private int phase = COUNTING;
    private long restEnd;
    private boolean saved;
    private Session savedSession;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView title, hint, soundBtn, guideBtn, guideLabel;
    private LinearLayout setRow;
    private CircleCounterView circle;
    private Button primary, minus, plus15, plusOne;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (phase != REST) return;
            long left = restEnd - SystemClock.elapsedRealtime();
            if (left <= 0) {
                counter.beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600);
                counter.vibrate(500);
                startSet(setIndex + 1);
                return;
            }
            int secs = (int) Math.ceil(left / 1000.0);
            if (secs <= 3 && left % 1000 > 750) counter.beep(ToneGenerator.TONE_PROP_BEEP2, 120);
            circle.setMain(String.valueOf(secs));
            circle.setProgress(1f - left / (plan.restSeconds * 1000f));
            handler.postDelayed(this, 250);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        settings = new Settings(this);
        ex = settings.exercise();
        manual = Exercise.manual(ex);
        plan = TrainingActivity.currentPlan(this, settings);
        reps = new int[plan.targets.length];
        rec = new SetRecorder();
        counter = new RepCounter(this, settings, this);
        guide = new TempoGuide(handler, counter, this);

        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setBackgroundColor(Ui.BAR);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        title = Ui.text(this, "", 17, Ui.TEXT, true);
        bar.addView(title, Ui.weight(1));
        guideBtn = Ui.text(this, "", 15, Ui.TEXT, true);
        guideBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        guideBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                settings.setGuided(!settings.guided());
                updateGuide();
            }
        });
        bar.addView(guideBtn);
        soundBtn = Ui.text(this, "", 24, Ui.TEXT, false);
        soundBtn.setPadding(Ui.dp(this, 12), 0, 0, 0);
        soundBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { counter.setSoundOn(!counter.isSoundOn()); updateSoundIcon(); }
        });
        bar.addView(soundBtn);
        root.addView(bar);

        setRow = Ui.horizontal(this);
        setRow.setGravity(Gravity.CENTER);
        setRow.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), 0);
        root.addView(setRow);

        // Große Zählfläche: der ganze mittlere Bereich reagiert auf Berührung
        FrameLayout touchArea = new FrameLayout(this);
        circle = new CircleCounterView(this);
        int size = Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(this, 420)) * 3 / 4;
        touchArea.addView(circle, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        guideLabel = Ui.text(this, "", 30, Ui.YELLOW, true);
        guideLabel.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        glp.topMargin = Ui.dp(this, 8);
        touchArea.addView(guideLabel, glp);
        hint = Ui.text(this, "", 18, Ui.TEXT, false);
        hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        hlp.bottomMargin = Ui.dp(this, 16);
        touchArea.addView(hint, hlp);
        if (!manual) counter.attachTouch(touchArea);
        root.addView(touchArea, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bottom = Ui.horizontal(this);
        bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 20));
        minus = Ui.dark(this, "−1");
        minus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (phase == COUNTING && reps[setIndex] > 0) { reps[setIndex]--; rec.undoRep(); render(); }
            }
        });
        plusOne = Ui.dark(this, "+1");
        plusOne.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (phase == COUNTING) { reps[setIndex]++; circle.flash(); render(); }
            }
        });
        plus15 = Ui.dark(this, "+15 s");
        plus15.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (phase == REST) restEnd += 15000; }
        });
        primary = Ui.yellow(this, "");
        primary.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onPrimary(); }
        });
        LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 56));
        small.rightMargin = Ui.dp(this, 10);
        bottom.addView(minus, small);
        LinearLayout.LayoutParams small2 = new LinearLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 56));
        small2.rightMargin = Ui.dp(this, 10);
        bottom.addView(plus15, small2);
        LinearLayout.LayoutParams small3 = new LinearLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 56));
        small3.rightMargin = Ui.dp(this, 10);
        bottom.addView(plusOne, small3);
        bottom.addView(primary, new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1));
        root.addView(bottom);

        setContentView(root);
        updateSoundIcon();
        startSet(0);
    }

    private void updateSoundIcon() {
        soundBtn.setText(counter.isSoundOn() ? "🔊" : "🔇");
    }

    /** Geführten Modus je nach Einstellung und Phase starten/stoppen. */
    private void updateGuide() {
        boolean on = settings.guided() && TempoGuide.usable(plan.tempo);
        guideBtn.setText(L.t("Tempo ", "Tempo ") + plan.tempoText());
        guideBtn.setTextColor(on ? Ui.DARK : Ui.MUTED);
        guideBtn.setBackground(Ui.rounded(this, on ? Ui.YELLOW : 0xFF333333, 8));
        if (on && phase == COUNTING) {
            if (!guide.running()) guide.start(plan.tempo, Exercise.PULLUP.equals(ex));
        } else {
            guide.stop();
            guideLabel.setText("");
        }
    }

    @Override public void onGuide(String label, float progress, int cycle) {
        guideLabel.setText(label + "  ·  " + cycle);
    }

    private boolean isLastSet() { return setIndex == reps.length - 1; }

    private void startSet(int i) {
        setIndex = i;
        phase = COUNTING;
        rec.startSet();
        counter.setEnabled(!manual);
        // Manuelle Eingabe (Klimmzüge): mit dem Zielwert vorbelegen, dann mit -1/+1 korrigieren
        if (manual && reps[setIndex] == 0) reps[setIndex] = plan.targets[setIndex];
        circle.setProgress(-1);
        circle.setColors(0xFFFFE600, 0xFFFFC000);
        render();
        updateGuide();
    }

    private void startRest() {
        rec.endSet();
        phase = REST;
        updateGuide();
        counter.setEnabled(false);
        restEnd = SystemClock.elapsedRealtime() + plan.restSeconds * 1000L;
        circle.setColors(0xFFEDEDED, 0xFFCFCFCF);
        circle.setSub(L.t("Pause", "Rest"));
        render();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override public void onRep() {
        if (phase != COUNTING) return;
        reps[setIndex]++;
        rec.rep();
        circle.flash();
        int target = plan.targets[setIndex];
        if (reps[setIndex] == target) {
            counter.vibrate(150);
            if (!isLastSet() && settings.autoAdvance()) {
                counter.beep(ToneGenerator.TONE_PROP_ACK, 300);
                startRest();
                return;
            }
        }
        render();
    }

    private void onPrimary() {
        if (phase == COUNTING) {
            if (isLastSet()) finishWorkout();
            else startRest();
        } else if (phase == REST) {
            handler.removeCallbacks(tick);
            startSet(setIndex + 1);
        } else {
            finish();
        }
    }

    private void render() {
        title.setText(plan.name + "  ·  " + L.t("Satz ", "Set ") + (setIndex + 1) + "/" + reps.length);
        setRow.removeAllViews();
        for (int i = 0; i < reps.length; i++) {
            boolean done = i < setIndex || phase == DONE || (i == setIndex && phase == REST);
            boolean cur = i == setIndex && phase == COUNTING;
            String label = done ? String.valueOf(reps[i]) : String.valueOf(plan.targets[i]);
            TextView t = Ui.text(this, label, 18, cur ? Ui.DARK : (done ? Ui.TEXT : Ui.MUTED), true);
            t.setGravity(Gravity.CENTER);
            int bg = cur ? Ui.YELLOW : (done ? (reps[i] >= plan.targets[i] ? Ui.GREEN : 0xFF8A5A00) : Ui.ROW);
            t.setBackground(Ui.rounded(this, bg, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1);
            lp.leftMargin = lp.rightMargin = Ui.dp(this, 3);
            setRow.addView(t, lp);
        }
        if (phase == DONE) return;

        int target = plan.targets[setIndex];
        if (phase == COUNTING) {
            circle.setMain(String.valueOf(reps[setIndex]));
            int left = target - reps[setIndex];
            boolean open = isLastSet() && plan.lastSetOpen;
            if (manual) {
                circle.setSub(L.t("geschafft?", "done?"));
                hint.setText((open ? L.t("Ziel: mindestens ", "Goal: at least ") + target : L.t("Ziel: ", "Goal: ") + target)
                        + L.t(". Nach dem Satz mit −1 / +1 eintragen, was du geschafft hast.",
                        ". After the set, use −1 / +1 to enter what you did."));
            } else {
                circle.setSub(left > 0 ? L.t("noch ", "") + left + L.t("", " to go")
                        : (open ? L.t("weiter so!", "keep going!") : L.t("Ziel erreicht", "goal reached")));
                hint.setText(open ? L.t("Letzter Satz: mindestens " + target + ", gern mehr", "Last set: at least " + target + ", more is welcome")
                        : L.t("Ziel: ", "Goal: ") + target);
            }
            primary.setText(isLastSet() ? L.t("Training beenden", "Finish workout")
                    : (manual ? L.t("Satz fertig", "Set done") : L.t("Satz beenden", "End set")));
            minus.setVisibility(View.VISIBLE);
            plusOne.setVisibility(manual ? View.VISIBLE : View.GONE);
            plus15.setVisibility(View.GONE);
        } else if (phase == REST) {
            hint.setText(L.t("Nächster Satz: ", "Next set: ") + plan.targets[setIndex + 1]);
            primary.setText(L.t("Pause überspringen", "Skip rest"));
            minus.setVisibility(View.GONE);
            plusOne.setVisibility(View.GONE);
            plus15.setVisibility(View.VISIBLE);
        }
    }

    static String duration(long ms) {
        long s = Math.round(ms / 1000.0);
        if (s >= 3600) return String.format(java.util.Locale.GERMANY, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
        return String.format(java.util.Locale.GERMANY, "%d:%02d", s / 60, s % 60);
    }

    /** Kurzer Text mit Dauer, aktiver Zeit und Schnitt pro Wiederholung. */
    static String metricsText(Session s) {
        StringBuilder b = new StringBuilder();
        b.append(L.t("Dauer ", "Duration ")).append(duration(s.durationMs()));
        if (s.activeMs() > 0) b.append(L.t("  ·  aktiv ", "  ·  active ")).append(duration(s.activeMs()));
        java.util.List<Long> d = s.repDurations();
        if (!d.isEmpty()) {
            long sum = 0;
            for (long v : d) sum += v;
            b.append("  ·  Ø ").append(String.format(L.locale(), "%.1f", sum / 1000.0 / d.size()))
                    .append(L.t(" s pro Wdh.", " s per rep"));
        }
        return b.toString();
    }

    private void finishWorkout() {
        phase = DONE;
        guide.stop();
        guideLabel.setText("");
        counter.setEnabled(false);
        handler.removeCallbacks(tick);
        Session s = save();
        int total = s.total();
        boolean met = s.allTargetsMet();
        String msg;
        if (met) {
            Plan next = PlanStore.get(this).next(plan);
            if (next != null) {
                settings.setPlanId(ex, next.id);
                msg = L.t("Alle Ziele geschafft! Nächstes Mal: ", "All goals reached! Next time: ") + next.name;
            } else if (plan.custom()) {
                msg = L.t("Alle Ziele geschafft! Erhöhe die Werte deines Pegels, wenn es zu leicht war.",
                        "All goals reached! Raise your level's values if it was too easy.");
            } else {
                msg = L.t("Alle Ziele geschafft! Du bist auf dem höchsten Niveau.", "All goals reached! You are at the top level.");
            }
        } else {
            msg = L.t("Nicht alle Ziele erreicht. Der Pegel bleibt gleich.", "Not all goals reached. The level stays the same.");
        }
        circle.setColors(0xFFFFE600, 0xFFFFC000);
        circle.setProgress(-1);
        circle.setMain(String.valueOf(total));
        circle.setSub(L.t("gesamt", "total"));
        hint.setText(msg + "\n" + metricsText(s));
        primary.setText(L.t("Fertig", "Done"));
        minus.setVisibility(View.GONE);
        plus15.setVisibility(View.GONE);
        plusOne.setVisibility(View.GONE);
        render();
        title.setText(plan.name + "  ·  " + L.t("fertig", "done"));
        counter.beep(ToneGenerator.TONE_PROP_ACK, 400);
    }

    private Session save() {
        if (saved) return savedSession;
        int n = setIndex + 1;
        int[] sets = new int[n];
        System.arraycopy(reps, 0, sets, 0, n);
        savedSession = rec.build(Session.TRAINING, plan.id, sets, plan.targets.clone(), ex);
        SessionRepository.get(this).add(savedSession);
        saved = true;
        return savedSession;
    }

    @Override public void onBackPressed() {
        if (phase == DONE || saved) { finish(); return; }
        int done = 0;
        for (int r : reps) done += r;
        if (done == 0) { finish(); return; }
        new AlertDialog.Builder(this)
                .setTitle(L.t("Training abbrechen?", "Stop workout?"))
                .setMessage(L.t("Du hast schon " + done + " " + Exercise.name(ex) + " gemacht. Sollen sie gespeichert werden? Der Pegel steigt dabei nicht.",
                        "You already did " + done + " " + Exercise.name(ex) + ". Save them? The level will not go up."))
                .setPositiveButton(L.t("Speichern", "Save"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        save();
                        Toast.makeText(WorkoutActivity.this, L.t("Gespeichert", "Saved"), Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton(L.t("Verwerfen", "Discard"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finish(); }
                })
                .setNeutralButton(L.t("Weiter", "Continue"), null)
                .show();
    }

    @Override protected void onResume() {
        super.onResume();
        counter.start();
        if (phase == REST) { handler.removeCallbacks(tick); handler.post(tick); }
        if (phase == COUNTING) updateGuide();
    }

    @Override protected void onPause() {
        super.onPause();
        counter.stop();
        guide.stop();
        // Der Pausentimer läuft über die Endzeit weiter und wird beim Zurückkehren nachgeholt.
        handler.removeCallbacks(tick);
    }
}
