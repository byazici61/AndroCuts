// HomeScreen.java — Ana sayfa: başlık ve ayarlar dişlisi, kestirme kartları listesi, boşken ipucu, "+" butonu.
package com.batu.androcuts.ui.screen;

import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import com.batu.androcuts.*;
import com.batu.androcuts.ui.Screen;
import com.batu.androcuts.ui.component.*;
import org.json.JSONArray;
import static com.batu.androcuts.ui.Ui.*;

/** Ana sayfa: başlık + ayarlar paneli, kestirme listesi, yeni ekleme butonu. */
public class HomeScreen extends Screen {
    /** list: kart listesi; empty: hiç kestirme yokken gösterilen ipucu. */
    private LinearLayout list, empty;
    /** Dişliyle açılan ayarlar paneli. */
    private SettingsDrawer settings;
    /** Başlıktaki ayarlar dişlisi. */
    private ImageView gear;
    /** Dişlinin köşesindeki kırmızı nokta: görülmemiş eksik izin varsa görünür. */
    private View dot;

    /** Görünüm build() ile kurulur, veri onResume() ile doldurulur. */
    public HomeScreen(MainActivity act) { super(act); }

    /** Başlık, liste, boş durum, + butonu ve en üstte ayarlar panelinden oluşan sayfayı kurar. */
    @Override public View build() {
        LinearLayout root = vbox(act);
        root.setPadding(dp(act, 16), dp(act, 8), dp(act, 16), dp(act, 96)); // altta yuvarlak butona yer
        settings = new SettingsDrawer(act);
        LinearLayout header = new LinearLayout(act);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(act, 4), dp(act, 20), 0, dp(act, 12));
        TextView title = text(act, act.getString(R.string.app_name), 26, R.color.yazi);
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        gear = SettingsDrawer.gearButton(act, v -> { settings.open(true); updateDot(); });
        FrameLayout gearBox = new FrameLayout(act); // dişli + eksik izin noktası
        gearBox.addView(gear, new FrameLayout.LayoutParams(-1, -1));
        dot = new View(act);
        dot.setBackground(shape(act, android.graphics.drawable.GradientDrawable.OVAL, R.color.tehlike, 0));
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dp(act, 9), dp(act, 9), Gravity.TOP | Gravity.END);
        dlp.setMargins(0, dp(act, 10), dp(act, 10), 0);
        gearBox.addView(dot, dlp);
        alignToCaps(gearBox, title);
        header.addView(gearBox, new LinearLayout.LayoutParams(dp(act, 48), dp(act, 48)));
        root.addView(header);
        list = vbox(act);
        root.addView(list);
        ScrollView sv = new ScrollView(act);
        sv.addView(root);

        FrameLayout frame = new FrameLayout(act);
        frame.addView(sv);
        empty = emptyState();
        frame.addView(empty, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        frame.addView(new Fab(act, R.drawable.ic_add, act.getString(R.string.new_shortcut), v -> act.open(new EditScreen(act, null))), Fab.bottomEnd(act));
        frame.addView(settings, new FrameLayout.LayoutParams(-1, -1)); // en üstte: açılınca her şeyin üstünü örter
        return frame;
    }

    /** Liste boşken ekranın ortasında: daire içinde saat simgesi, başlık ve ipucu. */
    private LinearLayout emptyState() {
        LinearLayout box = vbox(act);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(act, 40), 0, dp(act, 40), 0);
        ImageView ic = icon(act, R.drawable.ic_schedule, R.color.vurgu, null, null);
        ic.setBackground(shape(act, android.graphics.drawable.GradientDrawable.OVAL, R.color.kart, 0));
        ic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ic.setPadding(dp(act, 22), dp(act, 22), dp(act, 22), dp(act, 22));
        box.addView(ic, new LinearLayout.LayoutParams(dp(act, 88), dp(act, 88)));
        TextView t = text(act, act.getString(R.string.no_shortcuts_yet), 19, R.color.yazi);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(act, 20), 0, dp(act, 6));
        box.addView(t);
        TextView hint = text(act, act.getString(R.string.no_shortcuts_hint), 14, R.color.soluk);
        hint.setGravity(Gravity.CENTER);
        hint.setLineSpacing(0, 1.2f);
        box.addView(hint);
        return box;
    }

    /** Ayarlar paneli açıksa geri tuşu yalnız paneli kapatır. */
    @Override public boolean onBack() {
        if (!settings.isOpen()) return false;
        settings.close();
        return true;
    }

    // Dil/tema seçilince Activity yeniden kurulur; panel açık kalsın ki sonuç hemen görülsün.
    @Override public void onSave(android.os.Bundle out) { out.putBoolean("settingsOpen", settings.isOpen()); }
    @Override public void onRestore(android.os.Bundle in) { if (in.getBoolean("settingsOpen")) { settings.open(false); updateDot(); } }

    /** Dişlideki kırmızı noktayı ve ekran okuyucu durumunu eksik izinlere göre günceller. */
    private void updateDot() {
        boolean show = Perms.unseen(act);
        dot.setVisibility(show ? View.VISIBLE : View.GONE);
        if (android.os.Build.VERSION.SDK_INT >= 30) // ekran okuyucu: "Ayarlar" + durum
            gear.setStateDescription(show ? act.getString(R.string.settings_attention) : null);
    }

    /** Kestirmeleri yeniden okuyup kartları baştan kurar. */
    @Override public void onResume() {
        updateDot();
        list.removeAllViews();
        JSONArray a = Auto.load(act);
        empty.setVisibility(a.length() == 0 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < a.length(); i++) {
            org.json.JSONObject o = a.optJSONObject(i);
            ShortcutCard card = new ShortcutCard(act, o, this::onResume, v -> act.open(new EditScreen(act, o)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, dp(act, 6), 0, dp(act, 6));
            list.addView(new SwipeToDelete(act, card, act.getString(R.string.delete), card::confirmDelete), lp);
        }
    }
}
