package com.batu.otomasyon.ui.component;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import com.batu.otomasyon.*;
import java.util.Arrays;
import static com.batu.otomasyon.ui.Ui.*;

/** Sağdan kayarak açılan ayarlar paneli: dil ve tema. Seçim kaydedilir, Activity yeniden kurulur. */
public class SettingsDrawer extends FrameLayout {
    private static final int DURATION = 250;
    private final View scrim;
    private final LinearLayout panel;
    private final int width;
    private boolean open;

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
        panel.setElevation(dp(act, 12));
        panel.setClickable(true); // dokunuş perdeye geçip paneli kapatmasın

        LinearLayout bar = new LinearLayout(act);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(act, act.getString(R.string.settings), 22, R.color.yazi);
        title.setTypeface(null, Typeface.BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView x = text(act, "✕", 18, R.color.soluk);
        x.setGravity(Gravity.CENTER);
        x.setContentDescription(act.getString(R.string.close));
        x.setOnClickListener(v -> close());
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

        addView(panel, new LayoutParams(width, -1, Gravity.END));
    }

    public boolean isOpen() { return open; }

    public void open(boolean animate) {
        open = true;
        setVisibility(VISIBLE);
        if (!animate) { scrim.setAlpha(1); panel.setTranslationX(0); return; }
        scrim.setAlpha(0);
        panel.setTranslationX(width);
        scrim.animate().alpha(1).setDuration(DURATION).start();
        panel.animate().translationX(0).setDuration(DURATION).setInterpolator(new DecelerateInterpolator()).start();
    }

    public void close() {
        if (!open) return;
        open = false;
        scrim.animate().alpha(0).setDuration(DURATION).start();
        panel.animate().translationX(width).setDuration(DURATION).withEndAction(() -> setVisibility(GONE)).start();
    }

    /** Başlıktaki dişli simgesi. */
    public static ImageView gearButton(Activity act, View.OnClickListener onClick) {
        ImageView g = new ImageView(act);
        g.setImageResource(R.drawable.ic_settings);
        g.setImageTintList(ColorStateList.valueOf(act.getColor(R.color.yazi)));
        g.setScaleType(ImageView.ScaleType.CENTER);
        g.setContentDescription(act.getString(R.string.settings));
        g.setOnClickListener(onClick);
        return g;
    }
}
