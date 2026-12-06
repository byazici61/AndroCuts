// Ui.java — Tüm ekran ve bileşenlerin paylaştığı küçük görünüm yardımcıları (ölçü, kutu, simge, yazı, kart, buton).
// Arayüz XML yerine kodla kurulur; ortak stil buradan gelir.
package com.batu.androcuts.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;

/** Tüm ekran ve bileşenlerin paylaştığı küçük görünüm yardımcıları. */
public final class Ui {
    /** Yalnız statik yardımcılar: örneği oluşturulmaz. */
    private Ui() {}

    /** dp birimini ekranın piksel yoğunluğuna göre piksele çevirir. */
    public static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density); }

    /** Dikey (alt alta) dizen boş LinearLayout. */
    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Renklendirilmiş vektör simge (res/drawable/ic_*). desc null ise ekran okuyucu atlar; onClick null ise tıklanmaz. */
    public static ImageView icon(Context c, int drawable, int color, String desc, android.view.View.OnClickListener onClick) {
        ImageView i = new ImageView(c);
        i.setImageResource(drawable);
        i.setImageTintList(android.content.res.ColorStateList.valueOf(c.getColor(color)));
        i.setScaleType(ImageView.ScaleType.CENTER);
        if (desc != null) i.setContentDescription(desc);
        else i.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (onClick != null) i.setOnClickListener(onClick);
        return i;
    }

    /** Yan yana ortalanmış simgeyi, satır kutusunun değil büyük harflerin ortasına hizalar (yazı tipi boşluğu alta kaydırıyor). */
    public static void alignToCaps(android.view.View icon, TextView t) {
        android.graphics.Paint.FontMetrics fm = t.getPaint().getFontMetrics();
        android.graphics.Rect caps = new android.graphics.Rect();
        t.getPaint().getTextBounds("H", 0, 1, caps);
        icon.setTranslationY(-caps.height() / 2f - (fm.top + fm.bottom) / 2f);
    }

    /** type: GradientDrawable.RECTANGLE / OVAL; color: R.color.* */
    public static GradientDrawable shape(Context c, int type, int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(type);
        g.setColor(c.getColor(color));
        if (radiusDp > 0) g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    /** Verilen metin, sp boyutu ve R.color rengiyle TextView. */
    public static TextView text(Context c, CharSequence s, int sizeSp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sizeSp);
        t.setTextColor(c.getColor(color));
        return t;
    }

    /** Form bölüm başlığı: küçük, soluk, büyük harf. */
    public static TextView label(Context c, String s) {
        TextView t = text(c, s.toUpperCase(c.getResources().getConfiguration().getLocales().get(0)) /* Türkçede i → İ */, 12, com.batu.androcuts.R.color.soluk);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(c, 4), dp(c, 20), 0, dp(c, 8));
        return t;
    }

    /** Yuvarlak köşeli kart zemini. */
    public static LinearLayout card(Context c) {
        LinearLayout l = vbox(c);
        l.setBackground(shape(c, GradientDrawable.RECTANGLE, com.batu.androcuts.R.color.kart, 16));
        l.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        return l;
    }

    /** Hap şeklinde buton; primary: dolu vurgu rengi, değilse kart zeminli. */
    public static TextView button(Context c, String s, boolean primary, android.view.View.OnClickListener onClick) {
        TextView t = text(c, s, 16, primary ? com.batu.androcuts.R.color.vurguUzeri : com.batu.androcuts.R.color.vurgu);
        t.setGravity(android.view.Gravity.CENTER);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setBackground(shape(c, GradientDrawable.RECTANGLE, primary ? com.batu.androcuts.R.color.vurgu : com.batu.androcuts.R.color.kart, 28));
        t.setMinHeight(dp(c, 52));
        t.setOnClickListener(onClick);
        return t;
    }

    /** Ortalanmış buton metninin hemen soluna, metinle dikeyde ortalı simge koyar. */
    public static void withIcon(TextView t, int drawable) {
        android.graphics.drawable.Drawable d = t.getContext().getDrawable(drawable).mutate();
        d.setTint(t.getCurrentTextColor());
        int size = Math.round(t.getTextSize() * 1.25f);
        android.graphics.Rect caps = new android.graphics.Rect();
        t.getPaint().getTextBounds("H", 0, 1, caps);
        d.setBounds(0, 0, size, size);
        t.setContentDescription(t.getText()); // ekran okuyucu simge yer tutucusunu (\uFFFC) okumasın
        android.text.SpannableString s = new android.text.SpannableString("\uFFFC " + t.getText());
        s.setSpan(new android.text.style.ImageSpan(d) {
            @Override public void draw(android.graphics.Canvas cv, CharSequence x, int st, int en, float left, int top, int y, int bottom, android.graphics.Paint p) {
                cv.save();
                cv.translate(left, y - caps.height() / 2f - size / 2f); // büyük harflerin ortasına; ALIGN_CENTER API 29+
                d.draw(cv);
                cv.restore();
            }
        }, 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(s);
    }

    /** Kısa süreli alt bilgi mesajı. */
    public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }
}
