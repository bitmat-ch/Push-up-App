package app.liegestuetze;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Fortschrittsring mit Zahl in der Mitte (Startseite: heute geschafft). */
public class RingView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float progress;
    private String text = "0";

    public RingView(Context c) {
        super(c);
        track.setStyle(Paint.Style.STROKE);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        num.setTypeface(Ui.display(c, true));
        num.setTextAlign(Paint.Align.CENTER);
    }

    public void set(float progress, String text) {
        this.progress = Math.max(0f, Math.min(1f, progress));
        this.text = text;
        setContentDescription(text);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h);
        float sw = s * 0.09f;
        oval.set((w - s) / 2 + sw / 2, (h - s) / 2 + sw / 2, (w + s) / 2 - sw / 2, (h + s) / 2 - sw / 2);
        track.setStrokeWidth(sw);
        track.setColor(Ui.LINE);
        arc.setStrokeWidth(sw);
        arc.setColor(Ui.ACCENT);
        c.drawArc(oval, 0, 360, false, track);
        if (progress > 0) c.drawArc(oval, -90, 360f * progress, false, arc);
        num.setColor(Ui.TEXT);
        num.setTextSize(Math.min(s * 0.3f, s * 0.75f / Math.max(1, text.length()) * 1.6f));
        c.drawText(text, w / 2f, h / 2f - (num.descent() + num.ascent()) / 2f, num);
    }
}
