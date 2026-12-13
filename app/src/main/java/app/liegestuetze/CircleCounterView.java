package app.liegestuetze;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/** Großer gelber Kreis mit Zahl in der Mitte, optional mit Fortschrittsring. */
public class CircleCounterView extends View {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private String main = "0";
    private String sub = "";
    private float progress = -1f; // <0 = kein Ring
    private int fillTop = 0xFFFFE600, fillBottom = 0xFFFFC000;
    private boolean pressed;

    public CircleCounterView(Context c) {
        super(c);
        ring.setColor(0xFFFFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(Ui.GREEN);
        big.setColor(0xFF000000);
        big.setTypeface(Typeface.DEFAULT_BOLD);
        big.setTextAlign(Paint.Align.CENTER);
        small.setColor(0xFF222222);
        small.setTextAlign(Paint.Align.CENTER);
    }

    public void setMain(String s) { main = s; invalidate(); }
    public void setSub(String s) { sub = s; invalidate(); }
    public void setProgress(float p) { progress = p; invalidate(); }
    public void setColors(int top, int bottom) { fillTop = top; fillBottom = bottom; invalidate(); }

    /** Kurzes Aufblinken beim Zählen. */
    public void flash() {
        pressed = true;
        invalidate();
        postDelayed(new Runnable() {
            @Override public void run() { pressed = false; invalidate(); }
        }, 120);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f * 0.92f;
        float cx = w / 2f, cy = h / 2f;
        c.drawCircle(cx, cy, r, ring);
        float inner = r * 0.9f * (pressed ? 0.96f : 1f);
        fill.setShader(new LinearGradient(0, cy - inner, 0, cy + inner, fillTop, fillBottom, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, inner, fill);
        if (progress >= 0) {
            float sw = r * 0.07f;
            arc.setStrokeWidth(sw);
            oval.set(cx - r + sw / 2, cy - r + sw / 2, cx + r - sw / 2, cy + r - sw / 2);
            c.drawArc(oval, -90, 360f * Math.min(1f, progress), false, arc);
        }
        float len = Math.max(1, main.length());
        big.setTextSize(Math.min(inner * 0.9f, inner * 2.2f / len));
        float y = cy - (big.descent() + big.ascent()) / 2f;
        if (sub.length() > 0) y -= inner * 0.12f;
        c.drawText(main, cx, y, big);
        if (sub.length() > 0) {
            small.setTextSize(inner * 0.16f);
            c.drawText(sub, cx, cy + inner * 0.55f, small);
        }
    }
}
