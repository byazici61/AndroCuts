package com.batu.otomasyon.ui.component;

import android.app.AlertDialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.batu.otomasyon.*;
import java.util.Locale;
import org.json.JSONObject;
import static com.batu.otomasyon.ui.Ui.*;

/** Tek kestirme kartı: saat, ad, günler, adımlar, aç/kapa anahtarı. Dokun: düzenle, uzun bas: sil (sola kaydırma SwipeToDelete ile). */
public class ShortcutCard extends LinearLayout {
    public ShortcutCard(Context c, JSONObject o, Runnable onChanged, OnClickListener onEdit) {
        super(c);
        int id = o.optInt("id");
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(c, 16), dp(c, 14), dp(c, 12), dp(c, 14));
        setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.kart, 16));

        LinearLayout texts = vbox(c);
        texts.addView(text(c, String.format(Locale.ROOT, "%02d:%02d", o.optInt("h"), o.optInt("m")), 28,
                o.optBoolean("enabled") ? R.color.yazi : R.color.soluk));
        texts.addView(text(c, o.optString("name") + " · " + Auto.days(c, o.optInt("days")), 15, R.color.yazi));
        TextView st = text(c, Auto.steps(c, o.optJSONArray("steps")), 13, R.color.soluk);
        st.setPadding(0, dp(c, 4), 0, 0);
        texts.addView(st);
        addView(texts, new LinearLayout.LayoutParams(0, -2, 1));

        Switch sw = new Switch(c);
        sw.setChecked(o.optBoolean("enabled"));
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{c.getColor(R.color.vurgu), c.getColor(R.color.soluk)}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{c.getColor(R.color.izAcik), c.getColor(R.color.izKapali)}));
        sw.setOnCheckedChangeListener((v, on) -> { Auto.update(c, id, x -> x.put("enabled", on)); onChanged.run(); });
        addView(sw);

        setOnClickListener(onEdit);
        setOnLongClickListener(v -> { confirmDelete(); return true; }); // kaydırmanın erişilebilir karşılığı
        this.o = o; this.onChanged = onChanged;
    }

    private final JSONObject o;
    private final Runnable onChanged;

    /** Onay sorup kestirmeyi siler (uzun basış ve sola kaydırıp çöp kutusu). */
    public void confirmDelete() {
        Context c = getContext();
        new AlertDialog.Builder(c).setMessage(c.getString(R.string.delete_confirm, o.optString("name")))
                .setPositiveButton(R.string.delete, (d, w) -> { Auto.update(c, o.optInt("id"), x -> null); onChanged.run(); })
                .setNegativeButton(R.string.cancel, null).show();
    }
}
