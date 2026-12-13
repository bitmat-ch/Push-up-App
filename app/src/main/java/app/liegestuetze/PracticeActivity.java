package app.liegestuetze;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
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
import android.widget.Toast;

import app.liegestuetze.data.Exercise;
import app.liegestuetze.data.Session;
import app.liegestuetze.data.SessionRepository;
import app.liegestuetze.data.SetRecorder;
import app.liegestuetze.data.Settings;

/** Freies Training: einfach zählen, mit Lücke zum Rekord. */
public class PracticeActivity extends Activity implements RepCounter.Callback {
    private Settings settings;
    private String ex;
    private boolean manual;
    private RepCounter counter;
    private CircleCounterView circle;
    private TextView gap, recordView, soundBtn, setsView;
    private final java.util.List<Integer> sets = new java.util.ArrayList<Integer>();
    private int count;
    private int record;
    private int initialRecord;
    private SetRecorder rec;
    private boolean recordAnnounced;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        settings = new Settings(this);
        counter = new RepCounter(this, settings, this);
        ex = settings.exercise();
        manual = Exercise.manual(ex);
        for (Session s : Exercise.filter(SessionRepository.get(this).getSessions(), ex)) {
            // Rekord = meiste Wiederholungen in einem Satz am Stück
            if (Session.PRAXIS.equals(s.type)) for (int v : s.sets) record = Math.max(record, v);
        }
        initialRecord = record;
        rec = new SetRecorder();
        rec.startSet();

        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);
        LinearLayout bar = Ui.horizontal(this);
        bar.setBackgroundColor(Ui.BAR);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        bar.addView(Ui.text(this, L.t("Praxis · ", "Practice · ") + Exercise.name(ex), 18, Ui.MUTED, true), Ui.weight(1));
        gap = Ui.text(this, "", 18, 0xFFCCCCCC, true);
        bar.addView(gap);
        recordView = Ui.text(this, "", 18, Ui.YELLOW, true);
        recordView.setPadding(Ui.dp(this, 20), 0, 0, 0);
        bar.addView(recordView);
        root.addView(bar);
        setsView = Ui.text(this, "", 16, Ui.TEXT, false);
        setsView.setGravity(Gravity.CENTER);
        setsView.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), 0);
        root.addView(setsView);

        FrameLayout area = new FrameLayout(this);
        circle = new CircleCounterView(this);
        int size = Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(this, 420)) * 3 / 4;
        area.addView(circle, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        TextView label = Ui.text(this, L.t("Freies Training", "Free training"), 20, Ui.TEXT, false);
        label.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        llp.bottomMargin = Ui.dp(this, 24);
        area.addView(label, llp);
        soundBtn = Ui.text(this, "", 28, Ui.TEXT, false);
        soundBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        soundBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { counter.setSoundOn(!counter.isSoundOn()); updateSound(); }
        });
        area.addView(soundBtn, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END));
        if (!manual) {
            counter.attachTouch(area);
        } else {
            circle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { onRep(); }
            });
            label.setText(L.t("Freies Training: Kreis oder +1 tippen", "Free training: tap the circle or +1"));
        }
        root.addView(area, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bottom = Ui.horizontal(this);
        bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 20));
        Button minus = Ui.dark(this, "−1");
        minus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (count > 0) { count--; rec.undoRep(); render(); } }
        });
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 56));
        mlp.rightMargin = Ui.dp(this, 10);
        bottom.addView(minus, mlp);
        if (manual) {
            Button plus = Ui.dark(this, "+1");
            plus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { onRep(); }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 56));
            plp.rightMargin = Ui.dp(this, 10);
            bottom.addView(plus, plp);
        }
        Button next = Ui.dark(this, L.t("Neuer Satz", "New set"));
        next.setTextSize(16);
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { nextSet(); }
        });
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1);
        nlp.rightMargin = Ui.dp(this, 10);
        bottom.addView(next, nlp);
        Button done = Ui.yellow(this, L.t("abschließen", "finish"));
        done.setTextSize(16);
        done.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finishPractice(); }
        });
        bottom.addView(done, new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1));
        root.addView(bottom);
        setContentView(root);
        counter.setEnabled(!manual);
        updateSound();
        render();
    }

    private void updateSound() { soundBtn.setText(counter.isSoundOn() ? "🔊" : "🔇"); }

    private int setsTotal() {
        int t = 0;
        for (int v : sets) t += v;
        return t;
    }

    /** Aktuellen Satz abschließen und einen neuen bei 0 beginnen. */
    private void nextSet() {
        if (count == 0) {
            Toast.makeText(this, L.t("Der aktuelle Satz ist noch leer", "The current set is still empty"), Toast.LENGTH_SHORT).show();
            return;
        }
        sets.add(count);
        count = 0;
        rec.endSet();
        rec.startSet();
        recordAnnounced = false;
        record = Math.max(record, sets.get(sets.size() - 1));
        counter.beep(ToneGenerator.TONE_PROP_ACK, 250);
        render();
    }

    private void render() {
        circle.setMain(String.valueOf(count));
        circle.setSub(L.t("Satz ", "Set ") + (sets.size() + 1));
        if (sets.isEmpty()) {
            setsView.setText(L.t("Satz 1", "Set 1"));
        } else {
            StringBuilder sb = new StringBuilder(L.t("Bisher: ", "So far: "));
            for (int i = 0; i < sets.size(); i++) sb.append(i > 0 ? " \u00b7 " : "").append(sets.get(i));
            sb.append(L.t("   (gesamt ", "   (total ")).append(setsTotal() + count).append(")");
            setsView.setText(sb.toString());
        }
        gap.setText(L.t("Lücke: ", "Gap: ") + Math.max(0, record - count));
        recordView.setText("🏆 " + L.t("Rekord: ", "Record: ") + Math.max(record, count));
    }

    @Override public void onRep() {
        count++;
        rec.rep();
        circle.flash();
        if (record > 0 && count == record + 1 && !recordAnnounced) {
            recordAnnounced = true;
            counter.beep(ToneGenerator.TONE_PROP_ACK, 400);
            counter.vibrate(300);
            Toast.makeText(this, L.t("Neuer Rekord!", "New record!"), Toast.LENGTH_SHORT).show();
        }
        render();
    }

    private void finishPractice() {
        if (count > 0) { sets.add(count); count = 0; }
        if (!sets.isEmpty()) {
            int[] arr = new int[sets.size()];
            int best = 0;
            for (int i = 0; i < arr.length; i++) { arr[i] = sets.get(i); best = Math.max(best, arr[i]); }
            SessionRepository.get(this).add(rec.build(Session.PRAXIS, null, arr, new int[0], ex));
            String msg = L.t(setsTotal() + " " + Exercise.name(ex) + " in " + arr.length + (arr.length == 1 ? " Satz" : " Sätzen") + " gespeichert",
                    setsTotal() + " " + Exercise.name(ex) + " in " + arr.length + (arr.length == 1 ? " set" : " sets") + " saved");
            if (best > initialRecord) msg = L.t("Neuer Rekord: " + best + " am Stück! ", "New record: " + best + " in a row! ") + msg;
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        }
        finish();
    }

    @Override public void onBackPressed() {
        if (count == 0 && sets.isEmpty()) { finish(); return; }
        new AlertDialog.Builder(this)
                .setTitle(L.t("Freies Training beenden?", "End free training?"))
                .setMessage(L.t("Speichern: ", "Save: ") + (setsTotal() + count) + " " + Exercise.name(ex) + "?")
                .setPositiveButton(L.t("Speichern", "Save"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finishPractice(); }
                })
                .setNegativeButton(L.t("Verwerfen", "Discard"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finish(); }
                })
                .setNeutralButton(L.t("Weiter", "Continue"), null)
                .show();
    }

    @Override protected void onResume() { super.onResume(); if (!manual) counter.start(); }

    @Override protected void onPause() { super.onPause(); counter.stop(); }
}
