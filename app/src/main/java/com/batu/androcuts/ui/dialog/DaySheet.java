// DaySheet.java — Düzenleme sayfasında günler kartına dokununca alttan açılan gün seçici;
// ayrıca "Belirli bir tarihte…" ile tek seferlik tarih seçtirir.
package com.batu.androcuts.ui.dialog;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.*;
import com.batu.androcuts.*;
import static com.batu.androcuts.ui.Ui.*;

/** Alttan açılan gün seçici: her gün için onay kutusu, üstte seçime göre canlı özet (Hafta içi, Hafta sonu…). days: bit0 = Pazartesi … bit6 = Pazar. */
public class DaySheet extends Sheet {
    /** Tamam'a basınca seçilen gün maskesi bildirilir. */
    public interface Picked { void on(int days); }
    /** Tek seferlik tarih seçilince: date yyyy-MM-dd. */
    public interface PickedDate { void on(String date); }

    /** Pazartesi'den Pazar'a gün onay kutuları (testler de buradan erişir). */
    public final CheckBox[] boxes = new CheckBox[7];
    /** Panelde o an işaretli günlerin maskesi. */
    private int days;

    /** "Belirli bir tarihte…" butonu: tarih seçiciyi açar. */
    public final TextView dateBtn;

    /** initial: açılışta işaretli günler; cb: Tamam'da günler; onDate: tarih seçilince. */
    public DaySheet(Context c, int initial, Picked cb, PickedDate onDate) {
        this(c, initial, cb, onDate, new int[1]);
    }

    /** cur: Tamam'a basıldığında okunacak güncel seçim (üst sınıfın kurucusuna geçebilmek için dizi). */
    private DaySheet(Context c, int initial, Picked cb, PickedDate onDate, int[] cur) {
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
        // Günler yerine tek bir gün: tarih seçilince panel kapanır, kestirme yalnız o gün çalışır
        java.util.Calendar today = java.util.Calendar.getInstance();
        dateBtn = button(c, c.getString(R.string.pick_date), false, v -> new android.app.DatePickerDialog(c, (dp, y, m, d) -> {
            onDate.on(String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", y, m + 1, d));
            dismiss();
        }, today.get(java.util.Calendar.YEAR), today.get(java.util.Calendar.MONTH), today.get(java.util.Calendar.DAY_OF_MONTH)).show());
        dateBtn.setBackground(shape(c, android.graphics.drawable.GradientDrawable.RECTANGLE, R.color.bg, 28));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = dp(c, 8);
        box.addView(dateBtn, dlp);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(c, 12));
        box.addView(new android.view.View(c), sp);
        addButtons();
    }
}
