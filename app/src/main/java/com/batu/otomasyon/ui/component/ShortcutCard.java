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

/** Tek kestirme kartı: saat, ad, günler, adımlar, ▶ çalıştır, aç/kapa anahtarı. Dokun: düzenle, uzun bas: sil. */
public class ShortcutCard extends LinearLayout {
    public ShortcutCard(Context c, JSONObject o, Runnable onChanged, OnClickListener onEdit) {
        super(c);
        int id = o.optInt("id");
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(c, 16), dp(c, 14), dp(c, 12), dp(c, 14));
        setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.kart, 16));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.setMargins(0, dp(c, 6), 0, dp(c, 6));
        setLayoutParams(rlp);

        LinearLayout texts = vbox(c);
        texts.addView(text(c, String.format(Locale.ROOT, "%02d:%02d", o.optInt("h"), o.optInt("m")), 28,
                o.optBoolean("enabled") ? R.color.yazi : R.color.soluk));
        texts.addView(text(c, o.optString("name") + " · " + Auto.days(c, o.optInt("days")), 15, R.color.yazi));
        TextView st = text(c, Auto.steps(c, o.optJSONArray("steps")), 13, R.color.soluk);
        st.setPadding(0, dp(c, 4), 0, 0);
        texts.addView(st);
        addView(texts, new LinearLayout.LayoutParams(0, -2, 1));

        TextView run = text(c, "▶", 16, R.color.vurgu);
        run.setGravity(Gravity.CENTER);
        run.setBackground(shape(c, GradientDrawable.OVAL, R.color.bg, 0));
        run.setContentDescription(c.getString(R.string.run_now));
        LinearLayout.LayoutParams runLp = new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44));
        runLp.setMarginEnd(dp(c, 8));
        run.setOnClickListener(v -> {
            c.startForegroundService(new Intent(c, RunService.class).putExtra("id", id));
            toast(c, c.getString(R.string.running, o.optString("name")));
        });
        addView(run, runLp);

        Switch sw = new Switch(c);
        sw.setChecked(o.optBoolean("enabled"));
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{c.getColor(R.color.vurgu), c.getColor(R.color.soluk)}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{c.getColor(R.color.izAcik), c.getColor(R.color.izKapali)}));
        sw.setOnCheckedChangeListener((v, on) -> { Auto.update(c, id, x -> x.put("enabled", on)); onChanged.run(); });
        addView(sw);

        setOnClickListener(onEdit);
        setOnLongClickListener(v -> {
            new AlertDialog.Builder(c).setMessage(c.getString(R.string.delete_confirm, o.optString("name")))
                    .setPositiveButton(R.string.delete, (d, w) -> { Auto.update(c, id, x -> null); onChanged.run(); })
                    .setNegativeButton(R.string.cancel, null).show();
            return true;
        });
    }
}
