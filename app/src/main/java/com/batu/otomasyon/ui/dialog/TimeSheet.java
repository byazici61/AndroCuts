package com.batu.otomasyon.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import com.batu.otomasyon.R;
import java.util.Locale;
import static com.batu.otomasyon.ui.Ui.*;

/** Alttan açılan saat seçici: saat ve dakika için iki kaydırmalı çark, ortadaki satır vurgulu bant içinde. */
public class TimeSheet extends Dialog {
    public interface Picked { void on(int h, int m); }

    public final NumberPicker hours, minutes;

    public TimeSheet(Context c, int h, int m, Picked cb) {
        super(c);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = vbox(c);
        box.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 20));
        GradientDrawable bg = shape(c, GradientDrawable.RECTANGLE, R.color.kart, 0);
        float r = dp(c, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0}); // yalnız üst köşeler yuvarlak
        box.setBackground(bg);

        View grip = new View(c); // tutamak çizgisi
        grip.setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.izKapali, 2));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(c, 36), dp(c, 4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.bottomMargin = dp(c, 12);
        box.addView(grip, glp);

        TextView title = text(c, c.getString(R.string.time), 20, R.color.yazi);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        hours = wheel(c, 23, h);
        minutes = wheel(c, 59, m);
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

        LinearLayout buttons = new LinearLayout(c);
        TextView cancel = button(c, c.getString(R.string.cancel), false, v -> dismiss());
        cancel.setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.bg, 28));
        TextView ok = button(c, c.getString(R.string.ok), true, v -> { cb.on(hours.getValue(), minutes.getValue()); dismiss(); });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1);
        blp.rightMargin = dp(c, 12);
        buttons.addView(cancel, blp);
        buttons.addView(ok, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(buttons);

        setContentView(box);
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(-1, -2);
        w.getAttributes().windowAnimations = android.R.style.Animation_InputMethod; // alttan kayarak gelir
    }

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
