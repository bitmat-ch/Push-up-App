package app.liegestuetze;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;

import app.liegestuetze.data.Settings;

/**
 * Zählt Wiederholungen über Berührung (Nasentipp) und/oder den Näherungssensor.
 * Beide Quellen teilen sich eine Sperrzeit, damit ein Tipp, bei dem das Gesicht
 * gleichzeitig den Sensor verdeckt, nur einmal zählt.
 */
final class RepCounter implements SensorEventListener {
    interface Callback { void onRep(); }


    private final Context ctx;
    private final Settings settings;
    private final Callback cb;
    private final SensorManager sm;
    private final Sensor proximity;
    private final Vibrator vibrator;
    private ToneGenerator tone;
    private boolean enabled;
    private boolean near;
    private long lastRep;
    private boolean soundOn;

    RepCounter(Context c, Settings s, Callback cb) {
        this.ctx = c;
        this.settings = s;
        this.cb = cb;
        sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        proximity = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        vibrator = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        soundOn = s.sound();
    }

    boolean hasSensor() { return proximity != null; }

    boolean isSoundOn() { return soundOn; }

    void setSoundOn(boolean on) {
        soundOn = on;
        settings.setSound(on);
    }

    /** Berührungsfläche: zählt beim Aufsetzen (ACTION_DOWN). */
    void attachTouch(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    int m = settings.countMode();
                    if (m == Settings.MODE_BOTH || m == Settings.MODE_TOUCH) rep();
                    return true;
                }
                return e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_MOVE;
            }
        });
    }

    void start() {
        if (tone == null) {
            try { tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 90); } catch (RuntimeException ignored) { tone = null; }
        }
        int m = settings.countMode();
        if (proximity != null && (m == Settings.MODE_BOTH || m == Settings.MODE_SENSOR)) {
            sm.registerListener(this, proximity, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    void stop() {
        if (sm != null) sm.unregisterListener(this);
        if (tone != null) { tone.release(); tone = null; }
    }

    void setEnabled(boolean e) { enabled = e; }

    private void rep() {
        if (!enabled) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastRep < settings.lockoutMs()) return;
        lastRep = now;
        beep(ToneGenerator.TONE_PROP_BEEP, 80);
        cb.onRep();
    }

    void beep(int toneType, int ms) {
        if (soundOn && tone != null) tone.startTone(toneType, ms);
    }

    void vibrate(long ms) {
        if (settings.vibrate() && vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    @Override public void onSensorChanged(SensorEvent e) {
        float v = e.values[0];
        float max = proximity.getMaximumRange();
        float th = settings.proxThreshold();
        boolean isNear = th > 0 ? v < th : (v < Math.min(max, 5f) && v < max);
        // Zählen beim Annähern (Gesicht/Brust kommt nah an das Handy)
        if (isNear && !near) rep();
        near = isNear;
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
