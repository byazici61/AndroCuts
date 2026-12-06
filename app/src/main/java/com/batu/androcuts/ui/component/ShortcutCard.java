// ShortcutCard.java — Ana sayfadaki tek kestirme kartı: saat, ad, günler, adımlar, son çalışma/atlama durumu
// ve aç/kapa anahtarı. Dokununca düzenleme açılır, uzun basınca menü (atla, ana ekrana ekle, sil).
package com.batu.androcuts.ui.component;

import android.app.AlertDialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.batu.androcuts.*;
import java.util.Locale;
import org.json.JSONObject;
import static com.batu.androcuts.ui.Ui.*;

/** Tek kestirme kartı: saat, ad, günler, adımlar, aç/kapa anahtarı. Dokun: düzenle, uzun bas: sil (sola kaydırma SwipeToDelete ile). */
public class ShortcutCard extends LinearLayout {
    /** o: kestirme verisi; onChanged: veri değişince listeyi tazeler; onEdit: karta dokununca düzenleme sayfasını açar. */
    public ShortcutCard(Context c, JSONObject o, Runnable onChanged, OnClickListener onEdit) {
        super(c);
        int id = o.optInt("id");
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(c, 16), dp(c, 14), dp(c, 12), dp(c, 14));
        setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.kart, 16));

        LinearLayout texts = vbox(c);
        TextView time = text(c, String.format(Locale.ROOT, "%02d:%02d", o.optInt("h"), o.optInt("m")), 28,
                o.optBoolean("enabled") ? R.color.yazi : R.color.soluk);
        texts.addView(time);
        texts.addView(text(c, o.optString("name") + " · " + Auto.when(c, o.optInt("days"), o.optString("date")), 15, R.color.yazi));
        TextView st = text(c, Steps.steps(c, o.optJSONArray("steps")), 13, R.color.soluk);
        st.setPadding(0, dp(c, 4), 0, 0);
        texts.addView(st);
        // Durum: atlanacaksa onu, yoksa son çalışma (başarısız adım varsa kırmızı)
        String last = Auto.lastRun(c, o);
        boolean failed = o.optJSONArray("failed") != null && o.optJSONArray("failed").length() > 0;
        String status = Auto.skipping(o) ? c.getString(R.string.skipped_next) : last;
        if (status != null) {
            TextView stat = text(c, status, 12, failed && !Auto.skipping(o) ? R.color.tehlike : R.color.soluk);
            stat.setPadding(0, dp(c, 4), 0, 0);
            texts.addView(stat);
        }
        addView(texts, new LinearLayout.LayoutParams(0, -2, 1));

        Switch sw = new Switch(c);
        sw.setChecked(o.optBoolean("enabled"));
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{c.getColor(R.color.vurgu), c.getColor(R.color.soluk)}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{c.getColor(R.color.izAcik), c.getColor(R.color.izKapali)}));
        // Liste yeniden kurulmaz: kurulursa anahtarın kayma animasyonu yarıda kesilir. Saat rengi yumuşakça geçer.
        sw.setOnCheckedChangeListener((v, on) -> {
            Auto.update(c, id, x -> x.put("enabled", on));
            android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofArgb(time.getCurrentTextColor(),
                    c.getColor(on ? R.color.yazi : R.color.soluk));
            fade.setDuration(200);
            fade.addUpdateListener(a -> time.setTextColor((int) a.getAnimatedValue()));
            fade.start();
        });
        addView(sw);

        setOnClickListener(onEdit);
        android.content.res.TypedArray ta = c.obtainStyledAttributes(new int[]{android.R.attr.selectableItemBackground});
        setForeground(ta.getDrawable(0)); // dokununca dalga efekti; köşeler zeminle aynı yuvarlaklıkta kırpılır
        ta.recycle();
        setClipToOutline(true);
        setOnLongClickListener(v -> { menu(); return true; }); // silme burada da var: kaydırmanın erişilebilir karşılığı
        this.o = o; this.onChanged = onChanged;
    }

    /** Kartın gösterdiği kestirme (menü ve silme için). */
    private final JSONObject o;
    /** Atlama ya da silmeden sonra ana sayfanın listeyi yeniden kurması için. */
    private final Runnable onChanged;

    /** Uzun basınca: bir sonrakini atla / geri al, ana ekrana ekle, sil. */
    private void menu() {
        Context c = getContext();
        boolean skipping = Auto.skipping(o);
        String[] items = {c.getString(skipping ? R.string.menu_unskip : R.string.menu_skip_next), c.getString(R.string.menu_pin), c.getString(R.string.delete)};
        new AlertDialog.Builder(c).setTitle(o.optString("name")).setItems(items, (d, i) -> {
            if (i == 0) { Auto.skipNext(c, o.optInt("id"), !skipping); onChanged.run(); }
            else if (i == 1) { if (!Auto.pin(c, o)) toast(c, c.getString(R.string.pin_unsupported)); }
            else confirmDelete();
        }).show();
    }

    /** Onay sorup kestirmeyi siler (uzun basış ve sola kaydırıp çöp kutusu). */
    public void confirmDelete() {
        Context c = getContext();
        new AlertDialog.Builder(c).setMessage(c.getString(R.string.delete_confirm, o.optString("name")))
                .setPositiveButton(R.string.delete, (d, w) -> { Auto.update(c, o.optInt("id"), x -> null); onChanged.run(); })
                .setNegativeButton(R.string.cancel, null).show();
    }
}
