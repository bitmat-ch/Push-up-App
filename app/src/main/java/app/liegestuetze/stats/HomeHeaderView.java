package app.liegestuetze.stats;

import android.content.Context;
import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.liegestuetze.data.SessionRepository;

/**
 * Kopfzeile der Startseite wie in der alten App: Rekord · Gesamt · Durchschnitt,
 * rechts Glocke (Erinnerung) und Zahnrad (Einstellungen).
 * Einbau: header = new HomeHeaderView(ctx); header.setOnReminderClick(...); header.refresh() in onResume.
 */
public class HomeHeaderView extends LinearLayout {

    private final TextView record, total, avg;
    private final ImageButton bell, gear;
    private final float dp;

    public HomeHeaderView(Context ctx) {
        super(ctx);
        dp = ctx.getResources().getDisplayMetrics().density;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setBackgroundColor(StatsActivity.DARK);
        setPadding(px(12), px(6), px(4), px(6));
        record = cell(app.liegestuetze.L.t("Rekord", "Record"));
        total = cell(app.liegestuetze.L.t("Gesamt", "Total"));
        avg = cell(app.liegestuetze.L.t("Durchschnitt", "Average"));
        View spacer = new View(ctx);
        addView(spacer, new LayoutParams(0, 1, 1f));
        bell = icon(android.R.drawable.ic_popup_reminder, app.liegestuetze.L.t("Erinnerung", "Reminder"));
        gear = icon(android.R.drawable.ic_menu_preferences, app.liegestuetze.L.t("Einstellungen", "Settings"));
        refresh();
    }

    public void setOnReminderClick(OnClickListener l) { bell.setOnClickListener(l); }
    public void setOnSettingsClick(OnClickListener l) { gear.setOnClickListener(l); }
    /** Zahnrad ausblenden, falls die Grund-App keine Einstellungen hat. */
    public void setSettingsVisible(boolean v) { gear.setVisibility(v ? VISIBLE : GONE); }

    public void refresh() {
        String ex = new app.liegestuetze.data.Settings(getContext()).exercise();
        Stats s = Stats.compute(app.liegestuetze.data.Exercise.filter(SessionRepository.get(getContext()).getSessions(), ex), System.currentTimeMillis());
        record.setText(value(s.recordPerDay, "/d"));
        total.setText(value(s.total, null));
        avg.setText(value(s.averagePerDay, "/d"));
        boolean on = app.liegestuetze.reminder.ReminderSettings.load(getContext()).enabled;
        bell.setAlpha(on ? 1f : 0.45f);
    }

    private TextView cell(String label) {
        LinearLayout col = new LinearLayout(getContext());
        col.setOrientation(VERTICAL);
        TextView l = new TextView(getContext());
        l.setText(label);
        l.setTextSize(13);
        l.setTextColor(StatsActivity.GREY);
        TextView v = new TextView(getContext());
        v.setTextColor(StatsActivity.YELLOW);
        col.addView(l);
        col.addView(v);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.rightMargin = px(22);
        addView(col, lp);
        return v;
    }

    private ImageButton icon(int res, String desc) {
        ImageButton b = new ImageButton(getContext());
        b.setImageResource(res);
        b.setColorFilter(Color.WHITE);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setContentDescription(desc);
        b.setPadding(px(10), px(10), px(10), px(10));
        addView(b);
        return b;
    }

    private CharSequence value(int v, String unit) {
        SpannableStringBuilder sb = new SpannableStringBuilder(String.valueOf(v));
        sb.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new RelativeSizeSpan(1.5f), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (unit != null) {
            int st = sb.length();
            sb.append(unit);
            sb.setSpan(new RelativeSizeSpan(1f), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sb;
    }

    private int px(int v) { return Math.round(v * dp); }
}
