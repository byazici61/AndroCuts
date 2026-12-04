package com.batu.otomasyon.ui.dialog;

import android.app.*;
import android.content.Context;
import android.graphics.Typeface;
import android.widget.*;
import com.batu.otomasyon.Auto;
import java.util.*;
import org.json.*;
import static com.batu.otomasyon.ui.Ui.*;

/** Kestirme ekleme / düzenleme penceresi. src null ise yeni kestirme. */
public final class EditDialog {
    private EditDialog() {}

    public static void show(Context c, JSONObject src, Runnable onSaved) {
        int[] hm = {src == null ? 9 : src.optInt("h"), src == null ? 0 : src.optInt("m")};
        int[] days = {src == null ? 0b0011111 : src.optInt("days")};
        List<String> steps = new ArrayList<>();
        if (src != null) { JSONArray s = src.optJSONArray("steps"); for (int i = 0; i < s.length(); i++) steps.add(s.optString(i)); }

        LinearLayout box = vbox(c);
        box.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), 0);
        EditText name = new EditText(c);
        name.setHint("İsim");
        name.setText(src == null ? "" : src.optString("name"));
        box.addView(name);
        Button time = new Button(c);
        Runnable showTime = () -> time.setText(String.format(Locale.ROOT, "Saat: %02d:%02d", hm[0], hm[1]));
        showTime.run();
        time.setOnClickListener(v -> new TimePickerDialog(c, (tp, h, m) -> { hm[0] = h; hm[1] = m; showTime.run(); }, hm[0], hm[1], true).show());
        box.addView(time);
        Button dayBtn = new Button(c);
        dayBtn.setText("Günler: " + Auto.days(days[0]));
        dayBtn.setOnClickListener(v -> {
            boolean[] sel = new boolean[7];
            for (int i = 0; i < 7; i++) sel[i] = (days[0] & (1 << i)) != 0;
            new AlertDialog.Builder(c).setTitle("Günler")
                    .setMultiChoiceItems(Auto.DAYS, sel, (d, i, on) -> days[0] = on ? days[0] | (1 << i) : days[0] & ~(1 << i))
                    .setPositiveButton("Tamam", (d, w) -> dayBtn.setText("Günler: " + Auto.days(days[0]))).show();
        });
        box.addView(dayBtn);
        TextView hdr = new TextView(c);
        hdr.setText("Adımlar (silmek için dokun):");
        hdr.setTypeface(null, Typeface.BOLD);
        hdr.setPadding(0, dp(c, 12), 0, dp(c, 4));
        box.addView(hdr);
        LinearLayout stepBox = vbox(c);
        box.addView(stepBox);
        Runnable[] renderSteps = new Runnable[1];
        renderSteps[0] = () -> {
            stepBox.removeAllViews();
            for (int i = 0; i < steps.size(); i++) {
                int idx = i;
                TextView t = new TextView(c);
                t.setText((i + 1) + ". " + Auto.label(c, steps.get(i)) + "   ✕");
                t.setTextSize(16);
                t.setPadding(0, dp(c, 6), 0, dp(c, 6));
                t.setOnClickListener(v -> { steps.remove(idx); renderSteps[0].run(); });
                stepBox.addView(t);
            }
        };
        renderSteps[0].run();
        Button addStep = new Button(c);
        addStep.setText("+ Adım ekle");
        addStep.setOnClickListener(v -> StepPicker.pick(c, s -> { steps.add(s); renderSteps[0].run(); }));
        box.addView(addStep);

        ScrollView sv = new ScrollView(c);
        sv.addView(box);
        new AlertDialog.Builder(c).setTitle(src == null ? "Yeni kestirme" : "Düzenle").setView(sv)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String n = name.getText().toString().trim();
                    JSONObject o = Auto.make(0, n.isEmpty() ? "Kestirme" : n, hm[0], hm[1], days[0], steps.toArray(new String[0]));
                    if (src == null) Auto.add(c, o);
                    else Auto.update(c, src.optInt("id"), x -> o.put("id", src.optInt("id")).put("enabled", src.optBoolean("enabled")));
                    onSaved.run();
                })
                .setNegativeButton("Vazgeç", null).show();
    }
}
