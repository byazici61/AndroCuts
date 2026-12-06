// AppPrefs.java — Kullanıcının dil ve tema seçimini saklar ve bunu Activity/Service bağlamlarına uygular.
// Tercihler kestirmelerle aynı SharedPreferences dosyasında ("auto") tutulur.
package com.batu.androcuts;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

/** Uygulama ayarları (dil, tema) ve bunları bir Context'e uygulama. */
public final class AppPrefs {
    /** Yalnız statik yardımcılar: örneği oluşturulmaz. */
    private AppPrefs() {}

    /** "" = sistem dili; yoksa dil kodu ("tr", "en"). */
    public static final String[] LANGS = {"", "tr", "en"};
    /** Tema seçenekleri: auto = sistemle aynı, light = açık, dark = koyu. Ayarlar panelindeki sırayla aynı. */
    public static final String[] THEMES = {"auto", "light", "dark"};

    /** Kayıtlı dil kodu; hiç seçilmediyse "" (sistem dili). */
    public static String lang(Context c) { return Auto.prefs(c).getString("lang", ""); }
    /** Kayıtlı tema; hiç seçilmediyse "auto". */
    public static String theme(Context c) { return Auto.prefs(c).getString("theme", "auto"); }
    /** Dil seçimini hemen (commit) kaydeder; Activity ardından yeniden kurulur. */
    public static void setLang(Context c, String v) { Auto.prefs(c).edit().putString("lang", v).commit(); }
    /** Tema seçimini hemen (commit) kaydeder; Activity ardından yeniden kurulur. */
    public static void setTheme(Context c, String v) { Auto.prefs(c).edit().putString("theme", v).commit(); }

    /** Seçili dil ve temayla çalışan Context. Activity/Service attachBaseContext'te kullanılır. */
    public static Context wrap(Context base) {
        // Mevcut yapılandırmayı kopyalayıp yalnız dil ve gece modunu değiştir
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
