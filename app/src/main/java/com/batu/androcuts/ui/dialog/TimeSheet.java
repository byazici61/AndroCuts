// TimeSheet.java — Düzenleme sayfasında saat kartına dokununca alttan açılan, iki çarklı saat seçici.
package com.batu.androcuts.ui.dialog;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import com.batu.androcuts.R;
import java.util.Locale;
import static com.batu.androcuts.ui.Ui.*;

/** Alttan açılan saat seçici: saat ve dakika için iki kaydırmalı çark, ortadaki satır vurgulu bant içinde. */
public class TimeSheet extends Sheet {
    /** Tamam'a basınca seçilen saat ve dakika bildirilir. */
    public interface Picked { void on(int h, int m); }

    /** Saat (0-23) ve dakika (0-59) çarkları. */
    public final NumberPicker hours, minutes;

    /** h, m: açılışta gösterilecek saat; cb: Tamam'da seçilen saat. */
    public TimeSheet(Context c, int h, int m, Picked cb) {
        this(c, h, m, cb, new NumberPicker[2]);
    }

    /** w: Tamam'da okunacak çarklar (üst sınıfın kurucusuna geçebilmek için dizi). */
    private TimeSheet(Context c, int h, int m, Picked cb, NumberPicker[] w) {
        super(c, c.getString(R.string.time), () -> cb.on(w[0].getValue(), w[1].getValue()));
        hours = w[0] = wheel(c, 23, h);
        minutes = w[1] = wheel(c, 59, m);
        hours.setContentDescription(c.getString(R.string.hour));
        minutes.setContentDescription(c.getString(R.string.minute));

        // Bant arkada, çarklar önde: seçili satır bandın içinde durur.
        FrameLayout wheels = new FrameLayout(c);
        View band = new View(c);
        band.setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.bg, 16));
        wheels.addView(band, new FrameLayout.LayoutParams(-1, dp(c, 56), Gravity.CENTER_VERTICAL));
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER);
        row.addView(hours, new LinearLayout.LayoutParams(dp(c, 96), -2));
        TextView colon = text(c, ":", 34, R.color.yazi);
        colon.setTypeface(null, Typeface.BOLD);
        colon.setPadding(dp(c, 8), 0, dp(c, 8), dp(c, 4));
        row.addView(colon);
        row.addView(minutes, new LinearLayout.LayoutParams(dp(c, 96), -2));
        wheels.addView(row, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.setMargins(0, dp(c, 12), 0, dp(c, 16));
        box.addView(wheels, wlp);
        addButtons();
    }

    /** 0..max arası, iki haneli, başa saran çark. */
    private static NumberPicker wheel(Context c, int max, int value) {
        NumberPicker p = new NumberPicker(c);
        p.setMinValue(0);
        p.setMaxValue(max);
        p.setValue(value);
        p.setWrapSelectorWheel(true); // 59'dan 00'a döner
        p.setFormatter(v -> String.format(Locale.ROOT, "%02d", v));
        p.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS); // dokununca klavye açılmasın
        if (Build.VERSION.SDK_INT >= 29) {
            p.setTextColor(c.getColor(R.color.yazi));
            p.setTextSize(dp(c, 30));
            p.setSelectionDividerHeight(0); // eski tip çizgiler yerine bant
        }
        return p;
    }
}
