package app.liegestuetze;

import android.app.Activity;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import app.liegestuetze.data.Settings;

/**
 * Näherungssensor kalibrieren: Live-Wert anzeigen, Werte für "fern" und "nah" messen,
 * daraus die Schaltschwelle setzen. Dazu die Zählsperre (Mindestabstand zwischen zwei Wdh.).
 * Viele Handys liefern nur zwei Werte (z. B. 0 und 5 cm): dann gibt es wenig zu kalibrieren.
 */
public class CalibrationActivity extends Activity implements SensorEventListener {
    private Settings settings;
    private SensorManager sm;
    private Sensor prox;
    private float current = -1, far = -1, near = -1;
    private float minSeen = Float.MAX_VALUE, maxSeen = -1;
    private TextView live, info, thresholdView, lockoutView, testView;
    private int testCount;
    private boolean wasNear;
    private long lastRep;

    @Override protected void onCreate(Bundle b) {
        Ui.init(this);
        super.onCreate(b);
        settings = new Settings(this);
        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        prox = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_PROXIMITY);

        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, L.t("Sensor kalibrieren", "Calibrate sensor")));
        ScrollView scroll = new ScrollView(this);
        LinearLayout c = Ui.vertical(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, p, p, p);

        if (prox == null) {
            c.addView(Ui.text(this, L.t("Dieses Gerät hat keinen Näherungssensor.", "This device has no proximity sensor."), 17, Ui.TEXT, false));
        } else {
            c.addView(Ui.text(this, prox.getName() + "  ·  " + L.t("Bereich 0 bis ", "range 0 to ") + fmt(prox.getMaximumRange()), 14, Ui.MUTED, false));
            live = Ui.text(this, "", 44, Ui.ACCENT_TEXT, true);
            c.addView(live, Ui.fillWidth(this, 0, 12));
            info = Ui.text(this, "", 15, Ui.TEXT, false);
            c.addView(info, Ui.fillWidth(this, 0, 8));

            c.addView(Ui.text(this, L.t("1. Nichts vor den Sensor halten (oben neben der Kamera) und „Fern messen“ tippen.\n2. Sensor mit der Hand oder dem Gesicht in Liegestütz-Abstand abdecken und „Nah messen“ tippen.",
                    "1. Keep the sensor (top, next to the camera) uncovered and tap “Measure far”.\n2. Cover the sensor with your hand or face at push-up distance and tap “Measure near”."), 15, Ui.MUTED, false), Ui.fillWidth(this, 0, 16));
            LinearLayout row = Ui.horizontal(this);
            Button bFar = Ui.secondary(this, L.t("Fern messen", "Measure far"));
            bFar.setTextSize(16);
            bFar.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { far = current; update(); }
            });
            Button bNear = Ui.secondary(this, L.t("Nah messen", "Measure near"));
            bNear.setTextSize(16);
            bNear.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { near = current; update(); }
            });
            LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1);
            l1.rightMargin = Ui.dp(this, 8);
            row.addView(bFar, l1);
            row.addView(bNear, new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1));
            c.addView(row, Ui.fillWidth(this, 0, 10));

            thresholdView = Ui.text(this, "", 16, Ui.TEXT, false);
            c.addView(thresholdView, Ui.fillWidth(this, 0, 12));
            Button save = Ui.primary(this, L.t("Schwelle speichern", "Save threshold"));
            save.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { saveThreshold(); }
            });
            c.addView(save, Ui.fillWidth(this, 54, 8));
            Button reset = Ui.secondary(this, L.t("Auf Standard zurücksetzen", "Reset to default"));
            reset.setTextSize(16);
            reset.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    settings.setProxThreshold(0);
                    far = near = -1;
                    update();
                    Toast.makeText(CalibrationActivity.this, L.t("Standard aktiv", "Default active"), Toast.LENGTH_SHORT).show();
                }
            });
            c.addView(reset, Ui.fillWidth(this, 50, 8));

            testView = Ui.text(this, "", 18, Ui.ACCENT_TEXT, true);
            c.addView(testView, Ui.fillWidth(this, 0, 18));
        }

        // Zählsperre
        TextView sec = Ui.text(this, L.t("Zählsperre (Mindestabstand zwischen zwei Wiederholungen)", "Lockout (minimum time between two reps)"), 15, Ui.MUTED, true);
        c.addView(sec, Ui.fillWidth(this, 0, 24));
        lockoutView = Ui.text(this, "", 18, Ui.ACCENT_TEXT, true);
        c.addView(lockoutView);
        SeekBar sb = new SeekBar(this);
        sb.setMax((1500 - 200) / 50);
        sb.setProgress((settings.lockoutMs() - 200) / 50);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean u) { settings.setLockoutMs(200 + v * 50); update(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        c.addView(sb, Ui.fillWidth(this, 48, 4));
        c.addView(Ui.text(this, L.t("Höher, wenn doppelt gezählt wird; niedriger, wenn schnelle Wiederholungen fehlen. Standard 600 ms.",
                "Higher if reps are counted twice; lower if fast reps are missed. Default 600 ms."), 14, Ui.MUTED, false));

        scroll.addView(c);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        update();
    }

    private static String fmt(float v) { return String.format(L.locale(), "%.1f", v); }

    private float proposed() {
        if (far >= 0 && near >= 0 && far > near) return (far + near) / 2f;
        return -1;
    }

    private float effectiveThreshold() {
        float th = settings.proxThreshold();
        if (th > 0) return th;
        return prox == null ? 0 : Math.min(prox.getMaximumRange(), 5f);
    }

    private void saveThreshold() {
        float th = proposed();
        if (th <= 0) {
            Toast.makeText(this, L.t("Bitte erst fern und nah messen (fern muss größer sein).", "Measure far and near first (far must be larger)."), Toast.LENGTH_LONG).show();
            return;
        }
        settings.setProxThreshold(th);
        Toast.makeText(this, L.t("Schwelle gespeichert: ", "Threshold saved: ") + fmt(th), Toast.LENGTH_SHORT).show();
        update();
    }

    private void update() {
        lockoutView.setText(settings.lockoutMs() + " ms");
        if (prox == null) return;
        live.setText(current < 0 ? "–" : fmt(current));
        boolean binary = maxSeen >= 0 && countDistinctHint();
        info.setText(L.t("Gesehen: ", "Seen: ") + (maxSeen < 0 ? "–" : fmt(minSeen) + " … " + fmt(maxSeen))
                + (binary ? L.t("\nDein Sensor meldet nur „nah“ oder „fern“. Eine Kalibrierung ändert dann kaum etwas; die Zählsperre hilft eher.",
                "\nYour sensor only reports “near” or “far”. Calibration changes little then; the lockout helps more.") : ""));
        float prop = proposed();
        thresholdView.setText(L.t("Fern: ", "Far: ") + (far < 0 ? "–" : fmt(far)) + "   " + L.t("Nah: ", "Near: ") + (near < 0 ? "–" : fmt(near))
                + "\n" + L.t("Vorschlag: ", "Proposal: ") + (prop < 0 ? "–" : fmt(prop))
                + "   " + L.t("Aktiv: ", "Active: ") + fmt(effectiveThreshold())
                + (settings.proxThreshold() > 0 ? "" : L.t(" (Standard)", " (default)")));
        testView.setText(L.t("Test: Sensor abdecken zählt hier mit → ", "Test: covering the sensor counts here → ") + testCount);
    }

    private final java.util.Set<Float> distinct = new java.util.HashSet<Float>();

    private boolean countDistinctHint() { return distinct.size() <= 2 && distinct.size() > 0 && maxSeen > minSeen; }

    @Override public void onSensorChanged(SensorEvent e) {
        current = e.values[0];
        distinct.add(current);
        minSeen = Math.min(minSeen, current);
        maxSeen = Math.max(maxSeen, current);
        boolean isNear = current < effectiveThreshold();
        long now = android.os.SystemClock.uptimeMillis();
        if (isNear && !wasNear && now - lastRep >= settings.lockoutMs()) { testCount++; lastRep = now; }
        wasNear = isNear;
        update();
    }

    @Override public void onAccuracyChanged(Sensor s, int a) {}

    @Override protected void onResume() {
        super.onResume();
        if (prox != null) sm.registerListener(this, prox, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override protected void onPause() {
        super.onPause();
        if (sm != null) sm.unregisterListener(this);
    }
}
