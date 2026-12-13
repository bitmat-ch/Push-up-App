package app.liegestuetze.stats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.Calendar;

import app.liegestuetze.L;
import app.liegestuetze.Ui;

/**
 * Monatskalender als Heatmap: eine Zelle pro Tag (Wochen ab Montag), Farbe nach Menge.
 * Tippen auf einen Tag meldet ihn an den Listener (Tagesdetails).
 */
public class HeatmapView extends View {
    public interface OnDayTapListener { void onDayTapped(int day); }

    private final Paint cell = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float dp;
    private float[] values = new float[0];
    private int offset, today = -1, future = Integer.MAX_VALUE;
    private OnDayTapListener listener;
    private float cellSize, gap, headH;

    public HeatmapView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        float sp = c.getResources().getDisplayMetrics().scaledDensity;
        num.setTextAlign(Paint.Align.CENTER);
        num.setTextSize(12 * sp);
        head.setTextAlign(Paint.Align.CENTER);
        head.setTextSize(11 * sp);
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(2 * dp);
    }

    /** values: je Tag (Index 0 = Tag 1). today/future: Tag (1-basiert), ab dem Zellen gedimmt sind. */
    public void setMonth(int year, int month1, float[] values) {
        this.values = values;
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month1 - 1, 1);
        offset = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Montag = 0
        Calendar now = Calendar.getInstance();
        int ny = now.get(Calendar.YEAR), nm = now.get(Calendar.MONTH) + 1;
        if (year == ny && month1 == nm) { today = now.get(Calendar.DAY_OF_MONTH); future = today + 1; }
        else if (year > ny || (year == ny && month1 > nm)) { today = -1; future = 1; }
        else { today = -1; future = Integer.MAX_VALUE; }
        requestLayout();
        invalidate();
    }

    public void setOnDayTapListener(OnDayTapListener l) { listener = l; }

    private int rows() { return (offset + values.length + 6) / 7; }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        gap = 6 * dp;
        cellSize = (w - gap * 6) / 7f;
        headH = 22 * dp;
        int rows = Math.max(5, rows());
        setMeasuredDimension(w, (int) (headH + rows * cellSize + (rows - 1) * gap));
    }

    @Override protected void onDraw(Canvas c) {
        String[] names = L.en() ? new String[]{"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"}
                : new String[]{"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
        head.setColor(Ui.MUTED);
        for (int i = 0; i < 7; i++) {
            c.drawText(names[i], i * (cellSize + gap) + cellSize / 2, 14 * dp, head);
        }
        float max = 0;
        for (float v : values) max = Math.max(max, v);
        float rad = 9 * dp;
        for (int d = 1; d <= values.length; d++) {
            int idx = offset + d - 1;
            float x = (idx % 7) * (cellSize + gap), y = headH + (idx / 7) * (cellSize + gap);
            r.set(x, y, x + cellSize, y + cellSize);
            float v = values[d - 1];
            int fg;
            if (d >= future) {
                cell.setColor(Ui.dark ? 0xFF12161E : 0xFFEDF0F4);
                fg = Ui.dark ? 0xFF5A6272 : 0xFFA0A8B5;
            } else if (v <= 0) {
                cell.setColor(Ui.dark ? 0xFF1E2430 : 0xFFE3E7ED);
                fg = Ui.MUTED;
            } else if (v >= max * 0.6f) {
                cell.setColor(Ui.ACCENT);
                fg = Ui.ON_ACCENT;
            } else {
                cell.setColor(Ui.ACCENT_MID);
                fg = Ui.dark ? 0xFFE8ECF2 : 0xFF06291A;
            }
            c.drawRoundRect(r, rad, rad, cell);
            if (d == today) {
                outline.setColor(Ui.TEXT);
                r.inset(dp, dp);
                c.drawRoundRect(r, rad, rad, outline);
            }
            num.setColor(fg);
            c.drawText(String.valueOf(d), x + cellSize / 2, y + cellSize / 2 - (num.descent() + num.ascent()) / 2, num);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (e.getAction() == MotionEvent.ACTION_UP && cellSize > 0) {
            int col = (int) (e.getX() / (cellSize + gap));
            int row = (int) ((e.getY() - headH) / (cellSize + gap));
            if (e.getY() >= headH && col >= 0 && col < 7) {
                int d = row * 7 + col - offset + 1;
                if (d >= 1 && d <= values.length && listener != null) listener.onDayTapped(d);
            }
            performClick();
            return true;
        }
        return super.onTouchEvent(e);
    }

    @Override public boolean performClick() { return super.performClick(); }
}
