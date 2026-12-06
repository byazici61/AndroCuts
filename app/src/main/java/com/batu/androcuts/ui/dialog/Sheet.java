// Sheet.java — Alttan kayarak açılan panellerin taban sınıfı (saat ve gün seçicisi bundan türer).
package com.batu.androcuts.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import com.batu.androcuts.R;
import static com.batu.androcuts.ui.Ui.*;

/** Alttan açılan panel: tutamak, başlık, içerik ve Vazgeç / Tamam. Tamam'da onOk çalışır, panel kapanır. */
public class Sheet extends Dialog {
    /** Alt sınıfların içeriğini eklediği dikey kutu. */
    protected final LinearLayout box;

    /** title: panel başlığı; onOk: Tamam'a basınca çalışır. */
    public Sheet(Context c, String title, Runnable onOk) {
        super(c);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        box = vbox(c);
        box.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 20));
        GradientDrawable bg = shape(c, GradientDrawable.RECTANGLE, R.color.kart, 0);
        float r = dp(c, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0}); // yalnız üst köşeler yuvarlak
        box.setBackground(bg);

        View grip = new View(c);
        grip.setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.izKapali, 2));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(c, 36), dp(c, 4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.bottomMargin = dp(c, 12);
        box.addView(grip, glp);

        TextView t = text(c, title, 20, R.color.yazi);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        box.addView(t);

        setContentView(box);
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(-1, -2);
        w.getAttributes().windowAnimations = android.R.style.Animation_InputMethod; // alttan kayarak gelir
        this.onOk = onOk;
    }

    /** Tamam'a basınca çalışacak iş. */
    private final Runnable onOk;

    /** Alt sınıf içeriğini ekledikten sonra çağırır: butonlar en altta kalsın. */
    protected void addButtons() {
        Context c = getContext();
        LinearLayout buttons = new LinearLayout(c);
        TextView cancel = button(c, c.getString(R.string.cancel), false, v -> dismiss());
        cancel.setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.bg, 28));
        TextView ok = button(c, c.getString(R.string.ok), true, v -> { onOk.run(); dismiss(); });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1);
        blp.rightMargin = dp(c, 12);
        buttons.addView(cancel, blp);
        buttons.addView(ok, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(buttons);
    }
}
