package app.liegestuetze.stats;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import app.liegestuetze.data.Exercise;
import app.liegestuetze.data.Session;
import app.liegestuetze.data.SessionRepository;
import app.liegestuetze.data.Settings;

/**
 * REKORD-Bildschirm: Übung wählen, Monats- oder Jahresansicht, Wiederholungen oder Kalorien.
 * Balken sind nach Sätzen eingefärbt; oben stehen Monats- und Jahressumme.
 */
public class StatsActivity extends Activity implements SessionRepository.Listener {

    static final int YELLOW = 0xFFFFC107, DARK = 0xFF1E1E1E, GREY = 0xFF8A8A8A;
    private static final String[] MONTHS_DE = {"Januar", "Februar", "März", "April", "Mai", "Juni", "Juli",
            "August", "September", "Oktober", "November", "Dezember"};
    private static final String[] MONTHS_EN = {"January", "February", "March", "April", "May", "June", "July",
            "August", "September", "October", "November", "December"};
    private static final String[] MONTHS = app.liegestuetze.L.en() ? MONTHS_EN : MONTHS_DE;
    private static final String[] MONTHS_SHORT = {"J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D"};

    private int year, month1;
    private boolean calories, yearView;
    private String exercise;
    private TextView periodLabel, tabMonth, tabYear, tabReps, tabCalories, tabPush, tabPull, summary, info;
    private LinearLayout legend;
    private MonthChartView chart;
    private float dp;
    private float[][] lastValues = new float[0][0];

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        Calendar now = Calendar.getInstance();
        year = now.get(Calendar.YEAR);
        month1 = now.get(Calendar.MONTH) + 1;
        exercise = new Settings(this).exercise();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(DARK);

        // Übung
        LinearLayout exRow = new LinearLayout(this);
        tabPush = tab(Exercise.name(Exercise.PUSHUP), new View.OnClickListener() {
            @Override public void onClick(View v) { exercise = Exercise.PUSHUP; refresh(); }
        });
        tabPull = tab(Exercise.name(Exercise.PULLUP), new View.OnClickListener() {
            @Override public void onClick(View v) { exercise = Exercise.PULLUP; refresh(); }
        });
        exRow.addView(tabPush, new LinearLayout.LayoutParams(0, px(48), 1));
        exRow.addView(tabPull, new LinearLayout.LayoutParams(0, px(48), 1));
        root.addView(exRow);

        // Zeitraum
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(arrow("◀", -1));
        periodLabel = text("", 18, YELLOW);
        periodLabel.setGravity(Gravity.CENTER);
        bar.addView(periodLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(arrow("▶", +1));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(48)));

        LinearLayout modes = new LinearLayout(this);
        modes.setPadding(px(8), 0, px(8), 0);
        tabMonth = tab(app.liegestuetze.L.t("Monat", "Month"), new View.OnClickListener() {
            @Override public void onClick(View v) { yearView = false; refresh(); }
        });
        tabYear = tab(app.liegestuetze.L.t("Jahr", "Year"), new View.OnClickListener() {
            @Override public void onClick(View v) { yearView = true; refresh(); }
        });
        tabReps = tab(app.liegestuetze.L.t("Wiederholungen", "Reps"), new View.OnClickListener() {
            @Override public void onClick(View v) { calories = false; refresh(); }
        });
        tabCalories = tab(app.liegestuetze.L.t("Kalorien", "Calories"), new View.OnClickListener() {
            @Override public void onClick(View v) { calories = true; refresh(); }
        });
        modes.addView(tabMonth, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(40)));
        modes.addView(tabYear, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(40)));
        View gap = new View(this);
        modes.addView(gap, new LinearLayout.LayoutParams(0, 1, 1));
        modes.addView(tabReps, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(40)));
        modes.addView(tabCalories, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(40)));
        root.addView(modes);

        summary = text("", 16, Color.WHITE);
        summary.setGravity(Gravity.CENTER);
        summary.setPadding(px(8), px(10), px(8), 0);
        root.addView(summary);
        info = text("", 14, GREY);
        info.setGravity(Gravity.CENTER);
        info.setPadding(px(8), px(4), px(8), 0);
        root.addView(info);

        chart = new MonthChartView(this);
        chart.setOnBarTapListener(new MonthChartView.OnBarTapListener() {
            @Override public void onBarTapped(int i, float[] seg) { showDetail(i, seg); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.setMargins(px(4), px(8), px(12), 0);
        root.addView(chart, lp);

        HorizontalScrollView ls = new HorizontalScrollView(this);
        legend = new LinearLayout(this);
        legend.setGravity(Gravity.CENTER_VERTICAL);
        legend.setPadding(px(12), px(8), px(12), 0);
        ls.addView(legend);
        root.addView(ls);

        Button back = new Button(this);
        back.setText(app.liegestuetze.L.t("zurück", "back"));
        back.setAllCaps(false);
        back.setTextSize(20);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setTextColor(Color.BLACK);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(YELLOW);
        bg.setCornerRadius(px(10));
        back.setBackground(bg);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(52));
        blp.setMargins(px(40), px(14), px(40), px(20));
        root.addView(back, blp);

        setContentView(root);
        refresh();
    }

    @Override protected void onStart() { super.onStart(); SessionRepository.get(this).addListener(this); refresh(); }
    @Override protected void onStop() { SessionRepository.get(this).removeListener(this); super.onStop(); }
    @Override public void onChanged() {
        runOnUiThread(new Runnable() { @Override public void run() { refresh(); } });
    }

    private float factor() { return calories ? Exercise.kcal(exercise) : 1f; }

    private String unit() { return calories ? "kcal" : Exercise.name(exercise); }

    private void refresh() {
        List<Session> sessions = Exercise.filter(SessionRepository.get(this).getSessions(), exercise);
        styleTab(tabPush, Exercise.PUSHUP.equals(exercise));
        styleTab(tabPull, Exercise.PULLUP.equals(exercise));
        styleTab(tabMonth, !yearView);
        styleTab(tabYear, yearView);
        styleTab(tabReps, !calories);
        styleTab(tabCalories, calories);

        float monthSum = Stats.sum(Stats.monthStacked(sessions, year, month1, factor()));
        float[][] yearValues = Stats.yearStacked(sessions, year, factor());
        float yearSum = Stats.sum(yearValues);
        if (yearView) {
            periodLabel.setText(String.valueOf(year));
            lastValues = yearValues;
            chart.setValues(lastValues, MONTHS_SHORT, 1);
        } else {
            periodLabel.setText(MONTHS[month1 - 1] + " " + year);
            lastValues = Stats.monthStacked(sessions, year, month1, factor());
            chart.setValues(lastValues, null, 2);
        }
        summary.setText(MONTHS[month1 - 1] + ": " + Stats.fmt(monthSum) + "   ·   " + app.liegestuetze.L.t("Jahr ", "Year ") + year + ": " + Stats.fmt(yearSum) + " " + unit()
                + "\n" + timeLine(sessions));
        int active = 0;
        for (float[] row : lastValues) if (MonthChartView.total(row) > 0) active++;
        info.setText(yearView
                ? active + app.liegestuetze.L.t((active == 1 ? " Monat" : " Monate") + " mit Training. Balken antippen für Details.", (active == 1 ? " month" : " months") + " with training. Tap a bar for details.")
                : active + app.liegestuetze.L.t((active == 1 ? " Trainingstag" : " Trainingstage") + ". Balken antippen für Details.", (active == 1 ? " training day" : " training days") + ". Tap a bar for details."));
        buildLegend();
    }

    /** Trainingszeit (Sessiondauer inkl. Pausen) im Monat/Jahr/gesamt und Schnitt pro Wiederholung. */
    private String timeLine(List<Session> sessions) {
        long month = 0, yearT = 0, all = 0, repSum = 0;
        int repN = 0;
        for (Session s : sessions) {
            long d = s.durationMs();
            all += d;
            int k = Stats.dayKey(s.startedAt);
            if (k / 10000 == year) {
                yearT += d;
                if ((k / 100) % 100 == month1) month += d;
            }
            for (long r : s.repDurations()) { repSum += r; repN++; }
        }
        String line = app.liegestuetze.L.t("Trainingszeit: Monat ", "Training time: month ") + hm(month)
                + app.liegestuetze.L.t(" · Jahr ", " · year ") + hm(yearT)
                + app.liegestuetze.L.t(" · gesamt ", " · total ") + hm(all);
        if (repN > 0) line += String.format(app.liegestuetze.L.locale(), app.liegestuetze.L.t("\nØ %.1f s pro Wiederholung", "\nØ %.1f s per rep"), repSum / 1000.0 / repN);
        return line;
    }

    private static String hm(long ms) {
        long m = Math.round(ms / 60000.0);
        return m >= 60 ? (m / 60) + " h " + (m % 60) + " min" : m + " min";
    }

    private void showDetail(int i, float[] seg) {
        float t = MonthChartView.total(seg);
        if (t <= 0) { refresh(); return; }
        StringBuilder sb = new StringBuilder();
        sb.append(yearView ? MONTHS[i] : (app.liegestuetze.L.en() ? month1 + "/" + (i + 1) : (i + 1) + "." + month1 + ".")).append(": ").append(Stats.fmt(t)).append(" ").append(unit()).append("  (");
        boolean first = true;
        for (int k = 0; k < seg.length; k++) {
            if (seg[k] <= 0) continue;
            if (!first) sb.append(", ");
            sb.append(MonthChartView.segName(k)).append(' ').append(Stats.fmt(seg[k]));
            first = false;
        }
        info.setText(sb.append(')').toString());
    }

    private void buildLegend() {
        legend.removeAllViews();
        boolean[] used = new boolean[Stats.SEGMENTS];
        for (float[] row : lastValues) for (int k = 0; k < row.length; k++) if (row[k] > 0) used[k] = true;
        for (int k = 0; k < Stats.SEGMENTS; k++) {
            if (!used[k]) continue;
            View sw = new View(this);
            sw.setBackgroundColor(MonthChartView.SEG_COLORS[k]);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(px(12), px(12));
            sl.rightMargin = px(4);
            legend.addView(sw, sl);
            TextView t = text(MonthChartView.segName(k), 13, GREY);
            t.setPadding(0, 0, px(12), 0);
            legend.addView(t);
        }
    }

    private TextView arrow(String s, final int delta) {
        TextView t = text(s, 20, YELLOW);
        t.setPadding(px(16), px(8), px(16), px(8));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (yearView) {
                    year += delta;
                } else {
                    month1 += delta;
                    if (month1 < 1) { month1 = 12; year--; }
                    if (month1 > 12) { month1 = 1; year++; }
                }
                refresh();
            }
        });
        return t;
    }

    private TextView tab(String s, View.OnClickListener l) {
        TextView t = text(s, 16, YELLOW);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(px(12), 0, px(12), 0);
        t.setOnClickListener(l);
        return t;
    }

    private void styleTab(TextView t, boolean active) {
        t.setBackgroundColor(active ? YELLOW : Color.TRANSPARENT);
        t.setTextColor(active ? Color.BLACK : YELLOW);
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private int px(int v) { return Math.round(v * dp); }
}
