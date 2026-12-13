package app.liegestuetze;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.liegestuetze.data.Exercise;
import app.liegestuetze.data.Plan;
import app.liegestuetze.data.PlanStore;
import app.liegestuetze.data.Recommender;
import app.liegestuetze.data.Session;
import app.liegestuetze.data.SessionRepository;
import app.liegestuetze.data.SetRecorder;
import app.liegestuetze.data.Settings;

/** Maximaltest: ein Satz, so viele saubere Wiederholungen wie möglich; danach Pegel-Empfehlung. */
public class MaxTestActivity extends Activity implements RepCounter.Callback {
    private Settings settings;
    private RepCounter counter;
    private String ex;
    private boolean manual;
    private CircleCounterView circle;
    private int count;
    private int previous;
    private SetRecorder rec;
    private boolean done;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        settings = new Settings(this);
        ex = settings.exercise();
        manual = Exercise.manual(ex);
        previous = settings.maxReps(ex);
        counter = new RepCounter(this, settings, this);
        rec = new SetRecorder();
        rec.startSet();

        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, L.t("Maximaltest · ", "Max test · ") + Exercise.name(ex)));
        TextView intro = Ui.text(this, (manual
                ? L.t("Mach so viele saubere Klimmzüge am Stück wie möglich (ganz unten aus dem Hang, Kinn über die Stange). Danach mit −1 / +1 eintragen.",
                      "Do as many clean pull-ups in a row as you can (from a dead hang, chin over the bar). Then enter them with −1 / +1.")
                : L.t("Mach so viele saubere Liegestütze am Stück wie möglich. Gezählt wird wie im Training per Nasentipp oder Sensor. Hörst du auf oder bricht die Technik ein, ist der Test vorbei.",
                      "Do as many clean push-ups in a row as you can. Counting works as in training (nose tap or sensor). The test ends when you stop or your form breaks down."))
                + (previous > 0 ? L.t("\nLetzter Test: ", "\nLast test: ") + previous : ""), 15, Ui.MUTED, false);
        intro.setPadding(Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 20), 0);
        root.addView(intro);

        FrameLayout area = new FrameLayout(this);
        circle = new CircleCounterView(this);
        int size = Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(this, 420)) * 3 / 4;
        area.addView(circle, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        if (manual) {
            circle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { add(1); }
            });
        } else {
            counter.attachTouch(area);
        }
        root.addView(area, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bottom = Ui.horizontal(this);
        bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 20));
        Button minus = Ui.dark(this, "−1");
        minus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { add(-1); }
        });
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 56));
        mlp.rightMargin = Ui.dp(this, 10);
        bottom.addView(minus, mlp);
        if (manual) {
            Button plus = Ui.dark(this, "+1");
            plus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { add(1); }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 56));
            plp.rightMargin = Ui.dp(this, 10);
            bottom.addView(plus, plp);
        }
        Button finish = Ui.yellow(this, L.t("Test beenden", "End test"));
        finish.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finishTest(); }
        });
        bottom.addView(finish, new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1));
        root.addView(bottom);
        setContentView(root);
        counter.setEnabled(!manual);
        render();
    }

    private void add(int d) {
        if (done) return;
        count = Math.max(0, count + d);
        if (d > 0) { circle.flash(); if (!manual) rec.rep(); } else if (!manual) rec.undoRep();
        render();
    }

    @Override public void onRep() { add(1); }

    private void render() {
        circle.setMain(String.valueOf(count));
        circle.setSub(previous > 0 ? (count > previous ? L.t("neuer Bestwert!", "new best!") : L.t("Bestwert ", "best ") + previous) : L.t("am Stück", "in a row"));
    }

    private void finishTest() {
        if (count <= 0) { finish(); return; }
        done = true;
        counter.setEnabled(false);
        counter.beep(ToneGenerator.TONE_PROP_ACK, 400);
        settings.setMax(ex, count);
        SessionRepository.get(this).add(rec.build(Session.TEST, null, new int[]{count}, new int[0], ex));

        final Plan recPlan = Recommender.recommend(PlanStore.get(this).plans(ex), count);
        Plan cur = TrainingActivity.currentPlan(this, settings);
        StringBuilder msg = new StringBuilder();
        msg.append(L.t("Dein Maximum: ", "Your max: ")).append(count).append(' ').append(Exercise.name(ex));
        if (previous > 0) {
            int diff = count - previous;
            msg.append(" (").append(diff >= 0 ? "+" : "").append(diff).append(L.t(" gegenüber dem letzten Test)", " vs. last test)"));
        }
        msg.append(L.t(".\n\nEmpfohlener Pegel:\n", ".\n\nRecommended level:\n")).append(recPlan.name).append("\n").append(recPlan.targetsText())
                .append(L.t(", Pause ", ", rest ")).append(Plan.restText(recPlan.restSeconds))
                .append(L.t("\n\nDer größte Satz liegt damit bei höchstens 70 % deines Maximums.", "\n\nThe biggest set is at most 70 % of your max."));
        if (recPlan.id.equals(cur.id)) msg.append(L.t("\n\nDas ist bereits dein aktueller Pegel.", "\n\nThis is already your current level."));
        else msg.append(L.t("\n\nAktuell: ", "\n\nCurrent: ")).append(cur.name).append(" (").append(cur.targetsText()).append(")");

        new AlertDialog.Builder(this)
                .setTitle(L.t("Ergebnis", "Result"))
                .setMessage(msg.toString())
                .setCancelable(false)
                .setPositiveButton(L.t("Pegel übernehmen", "Use level"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        settings.setPlanId(ex, recPlan.id);
                        startActivity(new Intent(MaxTestActivity.this, TrainingActivity.class));
                        finish();
                    }
                })
                .setNeutralButton(L.t("Eigenen Pegel erstellen", "Create own level"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Intent i = new Intent(MaxTestActivity.this, PlanEditActivity.class);
                        i.putExtra(PlanEditActivity.EXTRA_MAX, count);
                        startActivity(i);
                        finish();
                    }
                })
                .setNegativeButton(L.t("Nicht ändern", "Keep current"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finish(); }
                })
                .show();
    }

    @Override public void onBackPressed() {
        if (count > 0 && !done) {
            new AlertDialog.Builder(this)
                    .setTitle(L.t("Test abbrechen?", "Cancel test?"))
                    .setMessage(L.t("Das Ergebnis wird nicht gespeichert.", "The result will not be saved."))
                    .setPositiveButton(L.t("Abbrechen", "Cancel test"), new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { finish(); }
                    })
                    .setNegativeButton(L.t("Weiter testen", "Keep going"), null)
                    .show();
            return;
        }
        super.onBackPressed();
    }

    @Override protected void onResume() { super.onResume(); if (!manual) counter.start(); }

    @Override protected void onPause() { super.onPause(); counter.stop(); }
}
