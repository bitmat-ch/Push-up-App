package app.liegestuetze;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.liegestuetze.data.Settings;

/**
 * Design „Nachtlauf“: Farben, Schrift und kleine Helfer für die programmatisch gebauten Oberflächen.
 * Die Farben hängen vom Hell-/Dunkelmodus ab und werden in {@link #init(Activity)} gesetzt,
 * das jede Activity vor super.onCreate() aufruft.
 */
public final class Ui {
    public static boolean dark = true;
    /** Hintergrund, Karten/Flächen, Trennlinien. */
    public static int BG, SURFACE, LINE;
    /** Text, Nebentext. */
    public static int TEXT, MUTED;
    /** Akzent (Flächen), Text auf Akzent, Akzent als Textfarbe, zarte Akzentfläche, Tippfläche. */
    public static int ACCENT, ON_ACCENT, ACCENT_TEXT, ACCENT_SOFT, PAD;
    /** Ziel verfehlt (orange), Gefahr (rot), mittlere Heatmap-Stufe. */
    public static int WARN, WARN_SOFT, RED, ACCENT_MID;

    static { palette(true); }

    private static Typeface display, displayBold;

    private static void palette(boolean d) {
        dark = d;
        if (d) {
            BG = 0xFF0D1117; SURFACE = 0xFF161B24; LINE = 0xFF232A36;
            TEXT = 0xFFE8ECF2; MUTED = 0xFF8A94A6;
            ACCENT = 0xFF3DDC97; ON_ACCENT = 0xFF06291A; ACCENT_TEXT = 0xFF3DDC97; ACCENT_SOFT = 0xFF163B2B; PAD = 0xFF0B1A14;
            ACCENT_MID = 0xFF1F6B4B;
            WARN = 0xFFF2A65A; WARN_SOFT = 0xFF3A2A17; RED = 0xFFF26D6D;
        } else {
            BG = 0xFFF4F6F9; SURFACE = 0xFFFFFFFF; LINE = 0xFFDDE2EA;
            TEXT = 0xFF0D1117; MUTED = 0xFF5A6475;
            ACCENT = 0xFF3DDC97; ON_ACCENT = 0xFF06291A; ACCENT_TEXT = 0xFF0B7A4B; ACCENT_SOFT = 0xFFD7F6E8; PAD = 0xFFEAFBF3;
            ACCENT_MID = 0xFF9BE8C6;
            WARN = 0xFFB85A10; WARN_SOFT = 0xFFFCE9D6; RED = 0xFFC62828;
        }
    }

    /** Hell/Dunkel aus Einstellung (System/Dunkel/Hell) bestimmen, Theme und Systemleisten setzen. */
    public static void init(Activity a) {
        int mode = new Settings(a).theme();
        boolean sysDark = (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        palette(mode == Settings.THEME_DARK || (mode == Settings.THEME_SYSTEM && sysDark));
        a.setTheme(dark ? R.style.Theme_Repz_Dark : R.style.Theme_Repz_Light);
        Window w = a.getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        w.getDecorView().setBackgroundColor(BG);
        w.getDecorView().setSystemUiVisibility(dark ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    /** Titelschrift (Sora); bold = ExtraBold für Zahlen und Überschriften. */
    public static Typeface display(Context c, boolean bold) {
        if (display == null) {
            try {
                display = new Typeface.Builder(c.getAssets(), "fonts/Sora.ttf").setFontVariationSettings("'wght' 600").build();
                displayBold = new Typeface.Builder(c.getAssets(), "fonts/Sora.ttf").setFontVariationSettings("'wght' 800").build();
            } catch (RuntimeException e) {
                display = Typeface.DEFAULT_BOLD;
                displayBold = Typeface.DEFAULT_BOLD;
            }
            if (display == null) display = Typeface.DEFAULT_BOLD;
            if (displayBold == null) displayBold = Typeface.DEFAULT_BOLD;
        }
        return bold ? displayBold : display;
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    /** Überschrift/Zahl in der Titelschrift. */
    public static TextView title(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color, false);
        t.setTypeface(display(c, true));
        return t;
    }

    public static Button button(Context c, String label, int bg, int fg, int stroke) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setTypeface(display(c, false));
        b.setTextColor(fg);
        GradientDrawable shape = rounded(c, bg, 18);
        if (stroke != 0) shape.setStroke(dp(c, 1), stroke);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(dark ? 0x33FFFFFF : 0x22000000), shape, null));
        b.setStateListAnimator(null);
        b.setMinHeight(dp(c, 52));
        b.setPadding(dp(c, 16), 0, dp(c, 16), 0);
        return b;
    }

    /** Hauptaktion: Mint-Fläche. */
    public static Button primary(Context c, String label) { return button(c, label, ACCENT, ON_ACCENT, 0); }

    /** Nebenaktion: Fläche mit feiner Linie. */
    public static Button secondary(Context c, String label) { return button(c, label, SURFACE, TEXT, LINE); }

    public static LinearLayout vertical(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout horizontal(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    public static LinearLayout.LayoutParams fillWidth(Context c, int heightDp, int marginTopDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                heightDp > 0 ? dp(c, heightDp) : ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, marginTopDp);
        return p;
    }

    /** Runder Knopf (44 dp) mit kurzem Zeichen, z. B. ‹ oder ✕. */
    public static TextView roundButton(Context c, String glyph, String description) {
        TextView t = text(c, glyph, 20, TEXT, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(oval(SURFACE));
        t.setContentDescription(description);
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)));
        return t;
    }

    /** Kopfzeile mit rundem Zurück-Knopf und Titel. */
    public static LinearLayout topBar(final Activity a, String title) {
        LinearLayout bar = horizontal(a);
        bar.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 8));
        TextView back = roundButton(a, "‹", L.t("Zurück", "Back"));
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.onBackPressed(); }
        });
        bar.addView(back, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        TextView t = title(a, title, 22, TEXT);
        t.setPadding(dp(a, 14), 0, 0, 0);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(t, weight(1));
        return bar;
    }

    /** Karte: Fläche mit runden Ecken und Innenabstand. */
    public static LinearLayout card(Context c) {
        LinearLayout l = vertical(c);
        l.setBackground(rounded(c, SURFACE, 22));
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static GradientDrawable rounded(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable oval(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    /** Umschalter mit zwei oder mehr Optionen (Pillen); aktiv = Mint. */
    public static void stylePill(Context c, TextView t, boolean active) {
        t.setBackground(rounded(c, active ? ACCENT : 0x00000000, 20));
        t.setTextColor(active ? ON_ACCENT : MUTED);
    }

    public static TextView pill(Context c, String label) {
        TextView t = text(c, label, 14, MUTED, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        return t;
    }

    /** Container für Pillen: Fläche mit runden Ecken. */
    public static LinearLayout pillGroup(Context c) {
        LinearLayout g = horizontal(c);
        g.setBackground(rounded(c, SURFACE, 22));
        int p = dp(c, 3);
        g.setPadding(p, p, p, p);
        return g;
    }

    private Ui() {}
}
