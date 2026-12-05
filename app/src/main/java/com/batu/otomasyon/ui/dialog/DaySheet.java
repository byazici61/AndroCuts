package com.batu.otomasyon.ui.dialog;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.*;
import com.batu.otomasyon.*;
import static com.batu.otomasyon.ui.Ui.*;

/** Alttan açılan gün seçici: her gün için onay kutusu, üstte seçime göre canlı özet (Hafta içi, Hafta sonu…). days: bit0 = Pazartesi … bit6 = Pazar. */
public class DaySheet extends Sheet {
    public interface Picked { void on(int days); }

    public final CheckBox[] boxes = new CheckBox[7];
    private int days;

    public DaySheet(Context c, int initial, Picked cb) {
        this(c, initial, cb, new int[1]);
    }

    private DaySheet(Context c, int initial, Picked cb, int[] cur) {
        super(c, c.getString(R.string.days), () -> cb.on(cur[0]));
        days = cur[0] = initial;
        TextView summary = text(c, Auto.days(c, days), 14, R.color.soluk);
        summary.setGravity(Gravity.CENTER);
        summary.setPadding(0, dp(c, 4), 0, dp(c, 8));
        box.addView(summary);

        String[] names = c.getResources().getStringArray(R.array.day_long);
        for (int i = 0; i < 7; i++) {
            int bit = 1 << i;
            CheckBox b = new CheckBox(c);
            b.setText(names[i]);
            b.setTextSize(16);
            b.setTextColor(c.getColor(R.color.yazi));
            b.setButtonTintList(ColorStateList.valueOf(c.getColor(R.color.vurgu)));
            b.setChecked((days & bit) != 0);
            b.setPadding(dp(c, 12), 0, 0, 0);
            b.setMinHeight(dp(c, 48));
            b.setOnCheckedChangeListener((v, on) -> {
                days = cur[0] = on ? days | bit : days & ~bit;
                summary.setText(Auto.days(c, days));
            });
            boxes[i] = b;
            box.addView(b, new LinearLayout.LayoutParams(-1, -2));
        }
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(c, 12));
        box.addView(new android.view.View(c), sp);
        addButtons();
    }
}
