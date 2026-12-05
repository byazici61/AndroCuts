package com.batu.androcuts;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

/** Uygulama ayarları (dil, tema) ve bunları bir Context'e uygulama. */
public final class AppPrefs {
    private AppPrefs() {}

    /** "" = sistem dili; yoksa dil kodu ("tr", "en"). */
    public static final String[] LANGS = {"", "tr", "en"};
    public static final String[] THEMES = {"auto", "light", "dark"};

    public static String lang(Context c) { return Auto.prefs(c).getString("lang", ""); }
    public static String theme(Context c) { return Auto.prefs(c).getString("theme", "auto"); }
    public static void setLang(Context c, String v) { Auto.prefs(c).edit().putString("lang", v).commit(); }
    public static void setTheme(Context c, String v) { Auto.prefs(c).edit().putString("theme", v).commit(); }

    /** Seçili dil ve temayla çalışan Context. Activity/Service attachBaseContext'te kullanılır. */
    public static Context wrap(Context base) {
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        String lang = lang(base);
        if (!lang.isEmpty()) conf.setLocale(new Locale(lang));
        String theme = theme(base);
        if (!theme.equals("auto")) // otomatikte sistemin gece modu olduğu gibi kalır
            conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                    | (theme.equals("dark") ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return base.createConfigurationContext(conf);
    }
}
