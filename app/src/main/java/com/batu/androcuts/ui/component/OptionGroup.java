// OptionGroup.java — Ayarlar panelindeki tek seçimli segmentli kontrol (dil ve tema seçimi).
package com.batu.androcuts.ui.component;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.batu.androcuts.R;
import static com.batu.androcuts.ui.Ui.*;

/** Tek satırlık, tek seçimli segmentli kontrol (isteğe bağlı simgeli). Seçili segment vurgu rengiyle dolar. */
public class OptionGroup extends LinearLayout {
    /** Segment seçilince seçilenin sırası (0'dan) bildirilir; zaten seçili olana dokunmak bildirmez. */
    public interface Picked { void on(int index); }

    /** labels: R.string.*; icons: R.drawable.* ya da simgesizse null. */
    public OptionGroup(Context c, int[] labels, int[] icons, int selected, Picked cb) {
        super(c);
        setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
        setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.bg, 12)); // ortak kanal
        for (int i = 0; i < labels.length; i++) {
            int idx = i;
            boolean on = i == selected;
            int fg = c.getColor(on ? R.color.vurguUzeri : R.color.yazi);
            LinearLayout tile = new LinearLayout(c);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
            if (on) tile.setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.vurgu, 10));
            tile.setSelected(on); // ekran okuyucu "seçili" desin
            if (icons != null) {
                ImageView img = new ImageView(c);
                img.setImageResource(icons[i]);
                img.setImageTintList(ColorStateList.valueOf(fg));
                img.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); // ad yazıda zaten var
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
                ilp.rightMargin = dp(c, 6);
                tile.addView(img, ilp);
            }
            TextView t = text(c, c.getString(labels[i]), 13, on ? R.color.vurguUzeri : R.color.yazi);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine();
            tile.addView(t);
            tile.setOnClickListener(v -> { if (!on) cb.on(idx); });
            addView(tile, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }
}
