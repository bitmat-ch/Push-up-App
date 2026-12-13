package app.liegestuetze;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Kleine Helfer für die programmatisch gebauten Oberflächen. */
final class Ui {
    static final int BG = 0xFF1C1C1C;
    static final int BAR = 0xFF141414;
    static final int CARD = 0xFFD6D4CC;
    static final int ROW = 0xFF2B2B2B;
    static final int YELLOW = 0xFFFFC400;
    static final int YELLOW_DARK = 0xFFE0A800;
    static final int TEXT = 0xFFFFFFFF;
    static final int MUTED = 0xFF9A9A9A;
    static final int DARK = 0xFF1A1A1A;
    static final int GREEN = 0xFF4E9A06;
    static final int RED = 0xFFD9534F;

    static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static Button button(Context c, String label, int bg, int fg) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(fg);
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{bg, darker(bg)});
        shape.setCornerRadius(dp(c, 12));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), shape, null));
        b.setStateListAnimator(null);
        b.setMinHeight(dp(c, 56));
        b.setPadding(dp(c, 16), 0, dp(c, 16), 0);
        return b;
    }

    static Button yellow(Context c, String label) { return button(c, label, YELLOW, DARK); }

    static Button grey(Context c, String label) { return button(c, label, 0xFFE2DFD4, DARK); }

    static Button dark(Context c, String label) { return button(c, label, 0xFF3A3A3A, TEXT); }

    static int darker(int color) {
        int r = (int) (((color >> 16) & 0xFF) * 0.88), g = (int) (((color >> 8) & 0xFF) * 0.88), b = (int) ((color & 0xFF) * 0.88);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static LinearLayout vertical(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout horizontal(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    static LinearLayout.LayoutParams fillWidth(Context c, int heightDp, int marginTopDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                heightDp > 0 ? dp(c, heightDp) : ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, marginTopDp);
        return p;
    }

    /** Dunkle Kopfzeile mit Titel links. */
    static LinearLayout topBar(final Activity a, String title) {
        LinearLayout bar = horizontal(a);
        bar.setBackgroundColor(BAR);
        bar.setPadding(dp(a, 8), dp(a, 8), dp(a, 16), dp(a, 8));
        TextView back = text(a, "←", 26, TEXT, false);
        back.setPadding(dp(a, 8), 0, dp(a, 16), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.onBackPressed(); }
        });
        bar.addView(back);
        bar.addView(text(a, title, 20, TEXT, true), weight(1));
        return bar;
    }

    static GradientDrawable rounded(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    private Ui() {}
}
