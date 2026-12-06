// StepPicker.java — "Adım ekle" ile açılan adım seçici: önce grup (Wi-Fi, Ekran, Ses…), sonra tür,
// gerekirse parametre (uygulama, saniye, yüzde, metin) sorulur ve adım kodu döner. Her pencerede ← bir öncekine döner.
package com.batu.androcuts.ui.dialog;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import com.batu.androcuts.ui.Ui;
import com.batu.androcuts.Steps;
import com.batu.androcuts.R;
import java.util.*;

/** Adım türü (gerekirse uygulama / saniye) seçtirip adım kodunu döner. Yeni adım türü: Steps.STEP_CODES + strings.xml step_types (tüm dillerde) + bir GROUPS grubu + Steps.step/label. */
public final class StepPicker {
    /** Yalnız statik yardımcılar: örneği oluşturulmaz. */
    private StepPicker() {}

    /** Seçim bitince adım kodu (ör. "WAIT:5") bildirilir. */
    public interface Picked { void on(String step); }

    /** Seçicideki gruplar; R.array.step_groups ile aynı sırada. Birden çok kodlu grup seçilince alt seçenek (step_types metniyle) sorulur. */
    public static final String[][] GROUPS = {
            {"WIFI_ON", "WIFI_OFF"}, {"BT_ON", "BT_OFF"}, {"SCREEN_ON", "SCREEN_OFF", "BRIGHTNESS", "TIMEOUT"},
            {"FLASH_ON", "FLASH_OFF"}, {"RINGER", "VOLUME"}, {"DND_ON", "DND_OFF"}, {"MEDIA"}, {"OPEN", "CLOSE", "CLOSE_ALL"},
            {"URL"}, {"NOTIFY"}, {"VIBRATE"}, {"WAIT"}};

    /** Grup listesini açar (seçicinin giriş noktası). */
    public static void pick(Context c, Picked cb) {
        new AlertDialog.Builder(c).setCustomTitle(backTitle(c, c.getString(R.string.pick_step), null))
                .setItems(c.getResources().getStringArray(R.array.step_groups), (d, g) -> openGroup(c, g, cb)).show();
    }

    /** Grubun seçenekleri; tek seçenekli grup doğrudan parametresine geçer. */
    static void openGroup(Context c, int g, Picked cb) {
        String[] codes = GROUPS[g];
        Runnable toList = () -> pick(c, cb);
        if (codes.length == 1) { pickCode(c, codes[0], cb, toList); return; }
        String[] names = new String[codes.length];
        for (int i = 0; i < codes.length; i++) names[i] = typeName(c, codes[i]);
        withBack(c, c.getResources().getStringArray(R.array.step_groups)[g], toList)
                .setItems(names, (d, i) -> pickCode(c, codes[i], cb, () -> openGroup(c, g, cb))).show();
    }

    /** Adım kodunun seçicide görünen adı (R.array.step_types). */
    static String typeName(Context c, String code) {
        return c.getResources().getStringArray(R.array.step_types)[Arrays.asList(Steps.STEP_CODES).indexOf(code)];
    }

    /** Başlığında bir önceki pencereye dönen ← olan pencere. Ok basılınca bu pencere kapanır, back açılır. */
    static AlertDialog.Builder withBack(Context c, String title, Runnable back) {
        AlertDialog[] self = new AlertDialog[1]; // create() oluşturduğu pencereyi saklar ki ok onu kapatabilsin
        AlertDialog.Builder b = new AlertDialog.Builder(c) {
            @Override public AlertDialog create() { return self[0] = super.create(); }
        };
        return b.setCustomTitle(backTitle(c, title, () -> { self[0].dismiss(); back.run(); }));
    }

    /** Pencere başlığı: onBack verilirse solunda geri oku; altında seçeneklerden ayıran ince çizgi. */
    static View backTitle(Context c, String title, Runnable onBack) {
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setMinimumHeight(Ui.dp(c, 48));
        TextView t = Ui.text(c, title, 20, R.color.yazi);
        if (onBack != null) {
            bar.setPadding(Ui.dp(c, 7), 0, Ui.dp(c, 24), 0); // okun ucu liste metinleriyle (24dp) hizalı
            ImageView back = Ui.icon(c, R.drawable.ic_arrow_back, R.color.yazi, c.getString(R.string.back), v -> onBack.run());
            back.setScaleType(ImageView.ScaleType.FIT_CENTER);
            back.setPadding(Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14)); // 48dp dokunma alanında 20dp ok
            bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48)));
            Ui.alignToCaps(back, t);
        } else bar.setPadding(Ui.dp(c, 24), 0, Ui.dp(c, 24), 0);
        bar.addView(t);

        LinearLayout box = Ui.vbox(c);
        box.setPadding(0, Ui.dp(c, 12), 0, 0);
        box.addView(bar);
        View line = new View(c);
        line.setBackgroundColor(c.getColor(R.color.yazi) & 0x00FFFFFF | 0x1F000000); // yazı rengi %12
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(c, 1)));
        lp.setMargins(Ui.dp(c, 24), Ui.dp(c, 8), Ui.dp(c, 24), Ui.dp(c, 4));
        box.addView(line, lp);
        return box;
    }

    /** Seçilen koda göre gereken parametreyi sorup adımı döner; back: bir önceki pencereyi yeniden açar. */
    static void pickCode(Context c, String code, Picked cb, Runnable back) {
        String title = typeName(c, code);
        switch (code) {
            case "OPEN": case "CLOSE": pickApp(c, back, pkg -> cb.on(code + ":" + pkg)); break;
            case "WAIT": case "VIBRATE": case "TIMEOUT":
                askNumber(c, title, c.getString(R.string.how_many_seconds), R.string.seconds, 1, 86400, back, n -> cb.on(code + ":" + n)); break;
            case "BRIGHTNESS": askNumber(c, title, c.getString(R.string.ask_percent), R.string.percent_hint, 0, 100, back, n -> cb.on(code + ":" + n)); break;
            case "RINGER": choose(c, title, R.array.ringer_modes, Steps.RINGER_CODES, back, m -> cb.on(code + ":" + m)); break;
            case "MEDIA": choose(c, title, R.array.media_actions, Steps.MEDIA_CODES, back, m -> cb.on(code + ":" + m)); break;
            case "VOLUME": choose(c, title, R.array.volume_streams, Steps.VOLUME_STREAMS, back,
                    st -> askNumber(c, title, c.getString(R.string.ask_percent), R.string.percent_hint, 0, 100,
                            () -> pickCode(c, code, cb, back), n -> cb.on(code + ":" + st + ":" + n))); break;
            case "URL": askText(c, title, c.getString(R.string.ask_url), InputType.TYPE_TEXT_VARIATION_URI, back,
                    t -> cb.on(code + ":" + (t.contains("://") ? t : "https://" + t))); break;
            case "NOTIFY": askText(c, title, c.getString(R.string.ask_notify), InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, back, t -> cb.on(code + ":" + t)); break;
            default: cb.on(code);
        }
    }

    /** askNumber'ın sonucu. */
    interface Num { void on(long n); }

    /** Sayı sorar; boşsa bir şey eklemez, aralık dışını sınıra çeker. */
    static void askNumber(Context c, String title, String question, int hint, long min, long max, Runnable back, Num cb) {
        EditText e = new EditText(c);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setHint(hint);
        withBack(c, title, back).setView(padded(c, question, e)).setPositiveButton(R.string.ok, (d, w) -> {
            try { cb.on(Math.max(min, Math.min(max, Long.parseLong(e.getText().toString())))); }
            catch (NumberFormatException ignored) { /* boş ya da çok uzun sayı */ }
        }).show();
    }

    /** Metin sorar; boşsa bir şey eklemez. */
    static void askText(Context c, String title, String question, int inputVariation, Runnable back, Picked cb) {
        EditText e = new EditText(c);
        e.setInputType(InputType.TYPE_CLASS_TEXT | inputVariation);
        e.setSingleLine();
        withBack(c, title, back).setView(padded(c, question, e)).setPositiveButton(R.string.ok, (d, w) -> {
            String t = e.getText().toString().trim();
            if (!t.isEmpty()) cb.on(t);
        }).show();
    }

    /** Soru metni + giriş kutusu; pencere metinleriyle aynı yatay boşlukta (24dp; EditText'in kendi 4dp'si dahil), çizgiden ayrık. */
    static View padded(Context c, String question, View input) {
        LinearLayout box = Ui.vbox(c);
        box.setPadding(Ui.dp(c, 20), Ui.dp(c, 12), Ui.dp(c, 20), 0);
        TextView q = Ui.text(c, question, 16, R.color.yazi);
        q.setPadding(Ui.dp(c, 4), 0, Ui.dp(c, 4), Ui.dp(c, 8));
        box.addView(q);
        box.addView(input);
        return box;
    }

    /** names dizisinden seçtirip codes içindeki karşılığını döner. */
    static void choose(Context c, String title, int names, String[] codes, Runnable back, Picked cb) {
        withBack(c, title, back).setItems(names, (d, i) -> cb.on(codes[i])).show();
    }

    /** Telefondaki başlatılabilir uygulamaları ada göre sıralı listeler; seçilenin paket adını döner. */
    static void pickApp(Context c, Runnable back, Picked cb) {
        List<ResolveInfo> apps = c.getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        TreeMap<String, String> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo r : apps) byName.put(r.loadLabel(c.getPackageManager()).toString(), r.activityInfo.packageName);
        String[] names = byName.keySet().toArray(new String[0]);
        withBack(c, c.getString(R.string.pick_app), back).setItems(names, (d, i) -> cb.on(byName.get(names[i]))).show();
    }
}
