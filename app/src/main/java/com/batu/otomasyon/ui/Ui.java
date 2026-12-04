package com.batu.otomasyon.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;

/** Tüm ekran ve bileşenlerin paylaştığı küçük görünüm yardımcıları. */
public final class Ui {
    private Ui() {}

    public static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density); }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** type: GradientDrawable.RECTANGLE / OVAL; color: R.color.* */
    public static GradientDrawable shape(Context c, int type, int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(type);
        g.setColor(c.getColor(color));
        if (radiusDp > 0) g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static TextView text(Context c, CharSequence s, int sizeSp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sizeSp);
        t.setTextColor(c.getColor(color));
        return t;
    }

    public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }
}
