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

    /** Form bölüm başlığı: küçük, soluk, büyük harf. */
    public static TextView label(Context c, String s) {
        TextView t = text(c, s.toUpperCase(c.getResources().getConfiguration().getLocales().get(0)) /* Türkçede i → İ */, 12, com.batu.otomasyon.R.color.soluk);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(c, 4), dp(c, 20), 0, dp(c, 8));
        return t;
    }

    /** Yuvarlak köşeli kart zemini. */
    public static LinearLayout card(Context c) {
        LinearLayout l = vbox(c);
        l.setBackground(shape(c, GradientDrawable.RECTANGLE, com.batu.otomasyon.R.color.kart, 16));
        l.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        return l;
    }

    /** Hap şeklinde buton; primary: dolu vurgu rengi, değilse kart zeminli. */
    public static TextView button(Context c, String s, boolean primary, android.view.View.OnClickListener onClick) {
        TextView t = text(c, s, 16, primary ? com.batu.otomasyon.R.color.vurguUzeri : com.batu.otomasyon.R.color.vurgu);
        t.setGravity(android.view.Gravity.CENTER);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setBackground(shape(c, GradientDrawable.RECTANGLE, primary ? com.batu.otomasyon.R.color.vurgu : com.batu.otomasyon.R.color.kart, 28));
        t.setMinHeight(dp(c, 52));
        t.setOnClickListener(onClick);
        return t;
    }

    public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }
}
