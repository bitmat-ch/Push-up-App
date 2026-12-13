package app.liegestuetze;

import android.content.Context;

import java.util.Locale;

import app.liegestuetze.data.Settings;

/** Zweisprachigkeit: L.t("deutsch", "english") liefert den Text in der gewählten Sprache. */
public final class L {
    private static boolean en;

    /** Sprache aus den Einstellungen übernehmen ("" = Systemsprache). */
    public static void init(Context c) {
        String l = new Settings(c).language();
        if (l == null || l.length() == 0) l = Locale.getDefault().getLanguage();
        en = !"de".equals(l);
    }

    public static boolean en() { return en; }

    public static String t(String de, String english) { return en ? english : de; }

    public static Locale locale() { return en ? Locale.ENGLISH : Locale.GERMANY; }

    private L() {}
}
