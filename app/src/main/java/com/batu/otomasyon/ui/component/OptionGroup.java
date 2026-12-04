package com.batu.otomasyon.ui.component;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.batu.otomasyon.R;
import static com.batu.otomasyon.ui.Ui.*;

/** Yan yana, tek seçimli seçenek kutuları (isteğe bağlı simgeli). Seçili olan vurgu rengiyle dolar. */
public class OptionGroup extends LinearLayout {
    public interface Picked { void on(int index); }

    /** labels: R.string.*; icons: R.drawable.* ya da simgesizse null. */
    public OptionGroup(Context c, int[] labels, int[] icons, int selected, Picked cb) {
        super(c);
        for (int i = 0; i < labels.length; i++) {
            int idx = i;
            boolean on = i == selected;
            int fg = c.getColor(on ? R.color.vurguUzeri : R.color.yazi);
            LinearLayout tile = vbox(c);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(c, 4), dp(c, 12), dp(c, 4), dp(c, 12));
            tile.setBackground(shape(c, GradientDrawable.RECTANGLE, on ? R.color.vurgu : R.color.bg, 14));
            tile.setSelected(on); // ekran okuyucu "seçili" desin
            if (icons != null) {
                ImageView img = new ImageView(c);
                img.setImageResource(icons[i]);
                img.setImageTintList(ColorStateList.valueOf(fg));
                img.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); // ad yazıda zaten var
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24));
                ilp.bottomMargin = dp(c, 6);
                tile.addView(img, ilp);
            }
            TextView t = text(c, c.getString(labels[i]), 14, on ? R.color.vurguUzeri : R.color.yazi);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine();
            tile.addView(t);
            tile.setOnClickListener(v -> { if (!on) cb.on(idx); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(dp(c, 4), 0, dp(c, 4), 0);
            addView(tile, lp);
        }
    }
}
