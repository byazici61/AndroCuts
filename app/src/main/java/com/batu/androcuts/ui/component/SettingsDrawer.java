// SettingsDrawer.java — Ana sayfada dişliyle sağdan açılan ayarlar paneli:
// dil, tema, yedek (dışa/içe aktar) ve izinlerin durumu.
package com.batu.androcuts.ui.component;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import com.batu.androcuts.*;
import java.util.Arrays;
import static com.batu.androcuts.ui.Ui.*;

/** Sağdan kayarak açılan ayarlar paneli: dil ve tema. Seçim kaydedilir, Activity yeniden kurulur. */
public class SettingsDrawer extends FrameLayout {
    /** Açılma/kapanma animasyon süresi (ms). */
    private static final int DURATION = 250;
    public static final int EXPORT = 41, IMPORT = 42; // startActivityForResult istek kodları
    /** Panelin arkasını karartan perde; dokununca paneli kapatır. */
    private final View scrim;
    /** panel: içerik kutusu; perms: her açılışta yeniden doldurulan izin satırları. */
    private final LinearLayout panel, perms;
    /** Sağdan kayan, paneli kaydırılabilir taşıyan görünüm. */
    private ScrollView sheet;
    /** Panel genişliği: en fazla 340dp ya da ekranın %85'i. */
    private final int width;
    /** Panel şu an açık mı. */
    private boolean open;

    /** Paneli kapalı (GONE) olarak kurar; dil/tema seçimi Activity'yi yeniden kurar. */
    public SettingsDrawer(Activity act) {
        super(act);
        setVisibility(GONE);
        setElevation(dp(act, 16)); // + butonu (6dp) gibi yükseltilmiş görünümlerin de üstünde kalsın
        width = Math.min(dp(act, 340), (int) (act.getResources().getDisplayMetrics().widthPixels * 0.85));

        scrim = new View(act);
        scrim.setBackgroundColor(act.getColor(R.color.perde));
        scrim.setOnClickListener(v -> close());
        scrim.setContentDescription(act.getString(R.string.close));
        addView(scrim, new LayoutParams(-1, -1));

        panel = vbox(act);
        panel.setBackgroundColor(act.getColor(R.color.kart));
        panel.setPadding(dp(act, 20), dp(act, 32), dp(act, 20), dp(act, 20));
        panel.setClickable(true); // dokunuş perdeye geçip paneli kapatmasın

        LinearLayout bar = new LinearLayout(act);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(act, act.getString(R.string.settings), 22, R.color.yazi);
        title.setTypeface(null, Typeface.BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView x = icon(act, R.drawable.ic_close, R.color.soluk, act.getString(R.string.close), v -> close());
        alignToCaps(x, title);
        bar.addView(x, new LinearLayout.LayoutParams(dp(act, 44), dp(act, 44)));
        panel.addView(bar);

        panel.addView(label(act, act.getString(R.string.language)));
        panel.addView(new OptionGroup(act, new int[]{R.string.lang_system, R.string.lang_tr, R.string.lang_en}, null,
                Arrays.asList(AppPrefs.LANGS).indexOf(AppPrefs.lang(act)),
                i -> { AppPrefs.setLang(act, AppPrefs.LANGS[i]); act.recreate(); }));

        panel.addView(label(act, act.getString(R.string.theme)));
        panel.addView(new OptionGroup(act, new int[]{R.string.theme_auto, R.string.theme_light, R.string.theme_dark},
                new int[]{R.drawable.ic_theme_auto, R.drawable.ic_theme_light, R.drawable.ic_theme_dark},
                Arrays.asList(AppPrefs.THEMES).indexOf(AppPrefs.theme(act)),
                i -> { AppPrefs.setTheme(act, AppPrefs.THEMES[i]); act.recreate(); }));

        panel.addView(label(act, act.getString(R.string.permissions)));
        perms = vbox(act);
        panel.addView(perms);

        // Yedek: dosyaya yaz / dosyadan ekle (sonuç MainActivity.onActivityResult'ta)
        panel.addView(label(act, act.getString(R.string.backup)));
        LinearLayout backup = new LinearLayout(act);
        TextView exp = button(act, act.getString(R.string.export), false, v -> act.startActivityForResult(
                new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE)
                        .setType("application/json").putExtra(android.content.Intent.EXTRA_TITLE, "androcuts.json"), EXPORT));
        TextView imp = button(act, act.getString(R.string.import_), false, v -> act.startActivityForResult(
                new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE)
                        .setType("*/*"), IMPORT)); // bazı dosya yöneticileri .json'u application/json olarak tanımıyor
        for (TextView b : new TextView[]{exp, imp}) b.setBackground(shape(act, android.graphics.drawable.GradientDrawable.RECTANGLE, R.color.bg, 28));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1);
        blp.rightMargin = dp(act, 8);
        backup.addView(exp, blp);
        backup.addView(imp, new LinearLayout.LayoutParams(0, -2, 1));
        panel.addView(backup);

        ScrollView sv = new ScrollView(act); // izinler küçük ekranda sığmayabilir
        sv.setBackgroundColor(act.getColor(R.color.kart));
        sv.setElevation(dp(act, 12));
        sv.addView(panel);
        addView(sv, new LayoutParams(width, -1, Gravity.END));
        sheet = sv;
    }

    /** İzin satırları açılışta yeniden okunur: erişilebilirlik gibi izinler sonradan değişebilir. */
    private void renderPerms() {
        Context c = getContext();
        perms.removeAllViews();
        String[] names = c.getResources().getStringArray(R.array.perm_names);
        for (int i = 0; i < names.length; i++) {
            boolean ok = Perms.granted(c, i);
            int p = i;
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(c, 6), 0, dp(c, 6));
            ImageView mark = icon(c, ok ? R.drawable.ic_check : R.drawable.ic_close, ok ? R.color.basari : R.color.tehlike, null, null);
            mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
            row.addView(mark, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
            TextView t = text(c, names[i], 15, R.color.yazi);
            t.setPadding(dp(c, 12), 0, 0, 0);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            row.setContentDescription(names[i] + ": " + c.getString(ok ? R.string.granted : R.string.not_granted));
            if (!ok) row.setOnClickListener(v -> Perms.open((Activity) c, p)); // eksik izne dokununca iste
            row.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            t.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            perms.addView(row);
        }
    }

    /** Panel açık mı (geri tuşu ve durum saklama için). */
    public boolean isOpen() { return open; }

    /** Paneli açar ve izinleri yeniden okur; animate=false ise anında (Activity yeniden kurulduktan sonra). */
    public void open(boolean animate) {
        open = true;
        renderPerms();
        Perms.markSeen(getContext()); // liste görüldü: dişlideki nokta kalkar
        setVisibility(VISIBLE);
        if (!animate) { scrim.setAlpha(1); sheet.setTranslationX(0); return; }
        scrim.setAlpha(0);
        sheet.setTranslationX(width);
        scrim.animate().alpha(1).setDuration(DURATION).start();
        sheet.animate().translationX(0).setDuration(DURATION).setInterpolator(new DecelerateInterpolator()).start();
    }

    /** Paneli animasyonla kapatır; kapalıysa bir şey yapmaz. */
    public void close() {
        if (!open) return;
        open = false;
        scrim.animate().alpha(0).setDuration(DURATION).start();
        sheet.animate().translationX(width).setDuration(DURATION).withEndAction(() -> setVisibility(GONE)).start();
    }

    /** Başlıktaki dişli simgesi. */
    public static ImageView gearButton(Activity act, View.OnClickListener onClick) {
        return icon(act, R.drawable.ic_settings, R.color.yazi, act.getString(R.string.settings), onClick);
    }
}
