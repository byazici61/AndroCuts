// EditScreen.java — Kestirme ekleme/düzenleme sayfası: isim, saat, günler ya da tarih, sıralanabilir adımlar,
// bitince bildirim seçeneği, Kaydet ve hemen çalıştır (▶). Geri tuşu kaydetmeden çıkar.
package com.batu.androcuts.ui.screen;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction;
import android.widget.*;
import com.batu.androcuts.*;
import com.batu.androcuts.ui.Screen;
import com.batu.androcuts.ui.dialog.StepPicker;
import com.batu.androcuts.ui.dialog.DaySheet;
import com.batu.androcuts.ui.dialog.TimeSheet;
import java.util.*;
import org.json.*;
import static com.batu.androcuts.ui.Ui.*;

/** Kestirme ekleme / düzenleme sayfası. src null ise yeni kestirme. Geri tuşu = vazgeç. */
public class EditScreen extends Screen {
    /** Düzenlenen kestirme; yeni kestirmede null. */
    private final JSONObject src;
    /** Formdaki isim (yazıldıkça güncellenir). */
    private String name;
    /** Seçili saat, dakika ve gün maskesi. */
    private int h, m, days;
    private String date; // tek seferlik tarih (yyyy-MM-dd); boşsa günlere göre tekrarlar
    private boolean notifyDone; // kestirme bitince bildirim
    /** Formdaki adımlar, sırasıyla (kaydedilene kadar yalnız burada). */
    private final List<String> steps = new ArrayList<>();
    /** Adım satırlarının kartı; her değişiklikte renderSteps() yeniden doldurur. */
    private LinearLayout stepBox;
    private View saveBtn, runBtn; // isim ve en az bir adım yokken pasif
    private int dragging = -1; // sürüklenen adımın o anki sırası

    /** src verilirse onun değerleriyle, yoksa varsayılanlarla (09:00, hafta içi) başlar. */
    public EditScreen(MainActivity act, JSONObject src) {
        super(act);
        this.src = src;
        name = src == null ? "" : src.optString("name");
        h = src == null ? 9 : src.optInt("h");
        m = src == null ? 0 : src.optInt("m");
        days = src == null ? 0b0011111 : src.optInt("days");
        date = src == null ? "" : src.optString("date");
        notifyDone = src != null && src.optBoolean("notify");
        if (src != null) { JSONArray s = src.optJSONArray("steps"); for (int i = 0; i < s.length(); i++) steps.add(s.optString(i)); }
    }

    /** Sayfayı kurar: kaydırılan form + altta sabit bildirim seçeneği ve Kaydet. */
    @Override public View build() {
        LinearLayout root = vbox(act);
        root.setPadding(dp(act, 16), dp(act, 8), dp(act, 16), dp(act, 24));

        // Üst çubuk: geri + başlık
        LinearLayout bar = new LinearLayout(act);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(0, dp(act, 12), 0, 0);
        ImageView back = icon(act, R.drawable.ic_arrow_back, R.color.yazi, act.getString(R.string.cancel), v -> act.onBackPressed());
        bar.addView(back, new LinearLayout.LayoutParams(dp(act, 44), dp(act, 44)));
        TextView title = text(act, act.getString(src == null ? R.string.new_shortcut : R.string.edit_shortcut), 22, R.color.yazi);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(dp(act, 4), 0, 0, 0);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        alignToCaps(back, title);
        ImageView run = icon(act, R.drawable.ic_play_arrow, R.color.vurgu, act.getString(R.string.run_now), v -> runNow());
        // Adım numarası dairesiyle aynı görünüm: 30dp, vurgu renkli simge; zemin sayfa olduğundan daire kart renginde
        run.setBackground(new android.graphics.drawable.InsetDrawable(shape(act, GradientDrawable.OVAL, R.color.kart, 0), dp(act, 7)));
        run.setScaleType(ImageView.ScaleType.FIT_CENTER);
        run.setPadding(dp(act, 13), dp(act, 13), dp(act, 13), dp(act, 13)); // 18dp simge; dokunma alanı 44dp
        bar.addView(run, new LinearLayout.LayoutParams(dp(act, 44), dp(act, 44)));
        runBtn = run;
        alignToCaps(run, title);
        root.addView(bar);

        // İsim
        root.addView(label(act, act.getString(R.string.name)));
        LinearLayout nameCard = card(act);
        EditText nameIn = new EditText(act);
        nameIn.setText(name);
        nameIn.setHint(R.string.name_hint);
        nameIn.setHintTextColor(act.getColor(R.color.soluk));
        nameIn.setTextColor(act.getColor(R.color.yazi));
        nameIn.setTextSize(18);
        nameIn.setBackground(null);
        nameIn.setSingleLine();
        nameIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        nameIn.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) { name = s.toString(); updateActions(); }
        });
        nameCard.addView(nameIn);
        root.addView(nameCard);

        // Saat
        root.addView(label(act, act.getString(R.string.time)));
        LinearLayout timeCard = card(act);
        TextView time = text(act, hm(), 48, R.color.yazi);
        time.setTypeface(null, Typeface.BOLD);
        timeCard.addView(time);
        timeCard.addView(text(act, act.getString(R.string.tap_to_change), 13, R.color.soluk));
        timeCard.setContentDescription(act.getString(R.string.time_desc, hm()));
        timeCard.setOnClickListener(v -> new TimeSheet(act, h, m, (hh, mm) -> {
            h = hh; m = mm;
            time.setText(hm());
            timeCard.setContentDescription(act.getString(R.string.time_desc, hm()));
        }).show());
        root.addView(timeCard);

        // Günler
        root.addView(label(act, act.getString(R.string.days)));
        LinearLayout dayCard = card(act);
        TextView daySummary = text(act, Auto.when(act, days, date), 22, R.color.yazi);
        daySummary.setTypeface(null, Typeface.BOLD);
        dayCard.addView(daySummary);
        dayCard.addView(text(act, act.getString(R.string.tap_to_change), 13, R.color.soluk));
        dayCard.setContentDescription(act.getString(R.string.days_desc, Auto.when(act, days, date)));
        Runnable showDays = () -> {
            daySummary.setText(Auto.when(act, days, date));
            dayCard.setContentDescription(act.getString(R.string.days_desc, Auto.when(act, days, date)));
        };
        dayCard.setOnClickListener(v -> new DaySheet(act, days, d -> { days = d; date = ""; showDays.run(); },
                d -> { date = d; showDays.run(); }).show());
        root.addView(dayCard);

        // Adımlar
        root.addView(label(act, act.getString(R.string.steps)));
        stepBox = card(act);
        stepBox.setOnDragListener(this::onStepDrag);
        root.addView(stepBox);
        renderSteps();
        TextView addStep = button(act, act.getString(R.string.add_step), false, v -> StepPicker.pick(act, s -> { steps.add(s); renderSteps(); Perms.ask(act, Perms.forStep(s)); }));
        withIcon(addStep, R.drawable.ic_add);
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(-1, -2);
        addLp.topMargin = dp(act, 10);
        root.addView(addStep, addLp);

        // Alt çubuk: bildirim seçeneği + Kaydet, kaydırmadan bağımsız hep ekranın altında
        LinearLayout bottom = vbox(act);
        bottom.setBackgroundColor(act.getColor(R.color.bg));
        bottom.setPadding(dp(act, 16), 0, dp(act, 16), dp(act, 16));
        View line = new View(act); // içerikten ayıran ince çizgi
        line.setBackgroundColor(act.getColor(R.color.yazi) & 0x00FFFFFF | 0x1F000000);
        LinearLayout.LayoutParams lineLp = new LinearLayout.LayoutParams(-1, dp(act, 1));
        lineLp.setMargins(-dp(act, 16), 0, -dp(act, 16), dp(act, 4));
        bottom.addView(line, lineLp);

        CheckBox notify = new CheckBox(act);
        notify.setText(R.string.notify_when_run);
        notify.setTextSize(15);
        notify.setTextColor(act.getColor(R.color.yazi));
        notify.setButtonTintList(android.content.res.ColorStateList.valueOf(act.getColor(R.color.vurgu)));
        notify.setPadding(dp(act, 8), 0, 0, 0);
        notify.setMinHeight(dp(act, 48));
        notify.setChecked(notifyDone);
        notify.setOnCheckedChangeListener((v, on) -> { notifyDone = on; if (on) Perms.ask(act, Perms.NOTIFICATIONS); });
        bottom.addView(notify, new LinearLayout.LayoutParams(-1, -2));

        // Kaydet
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(-1, -2);
        saveLp.topMargin = dp(act, 8);
        saveBtn = button(act, act.getString(R.string.save), true, v -> save());
        bottom.addView(saveBtn, saveLp);
        updateActions();

        ScrollView sv = new ScrollView(act);
        sv.addView(root);
        LinearLayout page = vbox(act);
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(bottom);
        return page;
    }

    /** Seçili saatin "09:00" biçimi. */
    private String hm() { return String.format(Locale.ROOT, "%02d:%02d", h, m); }

    /** Kaydetmeye hazır mı: isim dolu ve en az bir adım var. */
    private boolean complete() { return !name.trim().isEmpty() && !steps.isEmpty(); }

    /** Kaydet ve ▶ yalnızca isim ve en az bir adım varken etkin. */
    private void updateActions() {
        if (saveBtn == null) return; // build sırasında, butonlar henüz yok
        for (View b : new View[]{saveBtn, runBtn}) { b.setEnabled(complete()); b.setAlpha(complete() ? 1f : 0.4f); }
    }

    /** Adım satırlarını baştan kurar: tutamak, sıra numarası, metin, sil butonu ve erişilebilir yukarı/aşağı eylemleri. */
    private void renderSteps() {
        updateActions();
        stepBox.removeAllViews();
        if (steps.isEmpty()) {
            TextView empty = text(stepBox.getContext(), act.getString(R.string.no_steps_yet), 15, R.color.soluk);
            empty.setPadding(0, dp(act, 8), 0, dp(act, 8));
            stepBox.addView(empty);
            return;
        }
        for (int i = 0; i < steps.size(); i++) {
            int idx = i;
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(act, 6), 0, dp(act, 6));
            row.setAlpha(i == dragging ? 0.3f : 1f);
            row.setOnLongClickListener(v -> {
                dragging = idx;
                v.startDragAndDrop(null, new View.DragShadowBuilder(v), null, 0);
                v.setAlpha(0.3f);
                return true;
            });
            row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    if (idx > 0) info.addAction(new AccessibilityAction(R.id.step_up, act.getString(R.string.move_up)));
                    if (idx < steps.size() - 1) info.addAction(new AccessibilityAction(R.id.step_down, act.getString(R.string.move_down)));
                }
                @Override public boolean performAccessibilityAction(View host, int action, Bundle args) {
                    if (action == R.id.step_up) { if (idx > 0) move(idx, idx - 1); return idx > 0; }
                    if (action == R.id.step_down) { if (idx < steps.size() - 1) move(idx, idx + 1); return idx < steps.size() - 1; }
                    return super.performAccessibilityAction(host, action, args);
                }
            });
            ImageView handle = icon(act, R.drawable.ic_drag_handle, R.color.soluk, null, null);
            handle.setPadding(0, 0, dp(act, 10), 0);
            row.addView(handle);
            TextView num = text(act, String.valueOf(i + 1), 13, R.color.vurgu);
            num.setGravity(Gravity.CENTER);
            num.setTypeface(null, Typeface.BOLD);
            num.setBackground(shape(act, GradientDrawable.OVAL, R.color.bg, 0));
            row.addView(num, new LinearLayout.LayoutParams(dp(act, 30), dp(act, 30)));
            TextView lbl = text(act, Steps.label(act, steps.get(i)), 16, R.color.yazi);
            lbl.setPadding(dp(act, 12), 0, dp(act, 8), 0);
            row.addView(lbl, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(icon(act, R.drawable.ic_close, R.color.soluk, act.getString(R.string.delete_step, Steps.label(act, steps.get(i))),
                    v -> { steps.remove(idx); renderSteps(); }), new LinearLayout.LayoutParams(dp(act, 44), dp(act, 44)));
            stepBox.addView(row);
        }
    }

    /** Adımı from sırasından to sırasına taşır. */
    private void move(int from, int to) {
        steps.add(to, steps.remove(from));
        renderSteps();
    }

    /** Sürüklerken parmağın altındaki satırın yerine geçer; satırlar anlık yer değiştirir. */
    private boolean onStepDrag(View box, DragEvent e) {
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                return dragging >= 0; // yalnızca bu listeden başlayan sürüklemeler
            case DragEvent.ACTION_DRAG_LOCATION:
                if (box.isLayoutRequested()) return true; // yeni satırların yeri henüz hesaplanmadı
                int to = stepBox.getChildCount() - 1;
                for (int i = 0; i < stepBox.getChildCount(); i++)
                    if (e.getY() < stepBox.getChildAt(i).getBottom()) { to = i; break; }
                if (to != dragging) { int from = dragging; dragging = to; move(from, to); }
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                dragging = -1;
                renderSteps();
                return true;
        }
        return true;
    }

    /** Ekrandaki (kaydedilmemiş olabilir) adımları hemen çalıştırır. */
    private void runNow() {
        if (!complete()) return;
        act.startForegroundService(new android.content.Intent(act, RunService.class).putExtra("steps", new JSONArray(steps).toString())
                .putExtra("name", name.trim()).putExtra("notify", notifyDone));
        toast(act, act.getString(R.string.running, name.trim()));
    }

    /** Formu kaydeder (yeni ya da mevcut), listeye döner ve gerekirse pil izni ister. */
    private void save() {
        if (!complete()) return;
        String n = name.trim();
        JSONObject o = Auto.make(0, n, h, m, days, steps.toArray(new String[0]));
        try {
            o.put("notify", notifyDone);
            if (!date.isEmpty()) o.put("date", date);
        } catch (org.json.JSONException e) { throw new RuntimeException(e); }
        if (src == null) Auto.add(act, o);
        else Auto.update(act, src.optInt("id"), x -> o.put("id", src.optInt("id")).put("enabled", src.optBoolean("enabled"))
                .put("skip", x.optLong("skip")).put("lastRun", x.optLong("lastRun")).put("failed", x.optJSONArray("failed"))); // durum korunur
        act.onBackPressed(); // listeye dön; HomeScreen.onResume tazeler
        Perms.ask(act, Perms.BATTERY); // zamanlanmış kestirme pil kısıtlamasında gecikebilir
    }
}
