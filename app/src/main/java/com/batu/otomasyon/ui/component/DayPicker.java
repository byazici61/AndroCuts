package com.batu.otomasyon.ui.component;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.batu.otomasyon.*;
import static com.batu.otomasyon.ui.Ui.*;

/** Pzt..Paz yuvarlak gün çipleri; dokununca seçilir/kalkar. days: bit0 = Pazartesi ... bit6 = Pazar. */
public class DayPicker extends LinearLayout {
    public interface Changed { void on(int days); }

    private int days;

    public DayPicker(Context c, int initial, Changed cb) {
        super(c);
        days = initial;
        String[] names = c.getResources().getStringArray(R.array.day_short);
        for (int i = 0; i < 7; i++) {
            int bit = 1 << i;
            TextView chip = text(c, names[i], 13, R.color.yazi);
            chip.setGravity(Gravity.CENTER);
            Runnable paint = () -> {
                boolean on = (days & bit) != 0;
                chip.setTextColor(c.getColor(on ? R.color.vurguUzeri : R.color.soluk));
                chip.setBackground(shape(c, GradientDrawable.OVAL, on ? R.color.vurgu : R.color.bg, 0));
                chip.setSelected(on); // erişilebilirlik: seçili durumu okunsun
            };
            paint.run();
            chip.setOnClickListener(v -> { days ^= bit; paint.run(); cb.on(days); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(c, 42), 1);
            lp.setMargins(dp(c, 2), 0, dp(c, 2), 0);
            addView(chip, lp);
        }
    }
}
