package com.batu.otomasyon.ui.dialog;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import com.batu.otomasyon.ui.Ui;
import com.batu.otomasyon.Auto;
import com.batu.otomasyon.R;
import java.util.*;

/** Adım türü (gerekirse uygulama / saniye) seçtirip adım kodunu döner. Yeni adım türü: Auto.STEP_CODES + strings.xml step_types (tüm dillerde) + bir GROUPS grubu + Auto.step/label. */
public final class StepPicker {
    private StepPicker() {}

    public interface Picked { void on(String step); }

    /** Seçicideki gruplar; R.array.step_groups ile aynı sırada. Birden çok kodlu grup seçilince alt seçenek (step_types metniyle) sorulur. */
    public static final String[][] GROUPS = {
            {"WIFI_ON", "WIFI_OFF"}, {"BT_ON", "BT_OFF"}, {"SCREEN_ON", "SCREEN_OFF", "BRIGHTNESS", "TIMEOUT"},
            {"FLASH_ON", "FLASH_OFF"}, {"RINGER", "VOLUME"}, {"DND_ON", "DND_OFF"}, {"MEDIA"}, {"OPEN", "CLOSE"},
            {"URL"}, {"NOTIFY"}, {"VIBRATE"}, {"WAIT"}};

    public static void pick(Context c, Picked cb) {
        new AlertDialog.Builder(c).setTitle(R.string.pick_step)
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

    static String typeName(Context c, String code) {
        return c.getResources().getStringArray(R.array.step_types)[Arrays.asList(Auto.STEP_CODES).indexOf(code)];
    }

    /** Başlığında bir önceki pencereye dönen ← olan pencere. Ok basılınca bu pencere kapanır, back açılır. */
    static AlertDialog.Builder withBack(Context c, String title, Runnable back) {
        AlertDialog[] self = new AlertDialog[1]; // create() oluşturduğu pencereyi saklar ki ok onu kapatabilsin
        AlertDialog.Builder b = new AlertDialog.Builder(c) {
            @Override public AlertDialog create() { return self[0] = super.create(); }
        };
        return b.setCustomTitle(backTitle(c, title, () -> { self[0].dismiss(); back.run(); }));
    }

    /** Solunda geri oku olan pencere başlığı. */
    static View backTitle(Context c, String title, Runnable onBack) {
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(c, 7), Ui.dp(c, 12), Ui.dp(c, 24), 0); // okun ucu liste metinleriyle (24dp) hizalı
        ImageView back = Ui.icon(c, R.drawable.ic_arrow_back, R.color.yazi, c.getString(R.string.back), v -> onBack.run());
        back.setScaleType(ImageView.ScaleType.FIT_CENTER);
        back.setPadding(Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14)); // 48dp dokunma alanında 20dp ok
        bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48)));
        TextView t = Ui.text(c, title, 20, R.color.yazi);
        bar.addView(t);
        Ui.alignToCaps(back, t);
        return bar;
    }

    /** Seçilen koda göre gereken parametreyi sorup adımı döner; back: bir önceki pencereyi yeniden açar. */
    static void pickCode(Context c, String code, Picked cb, Runnable back) {
        String title = typeName(c, code);
        switch (code) {
            case "OPEN": case "CLOSE": pickApp(c, back, pkg -> cb.on(code + ":" + pkg)); break;
            case "WAIT": case "VIBRATE": case "TIMEOUT":
                askNumber(c, title, c.getString(R.string.how_many_seconds), R.string.seconds, 1, 86400, back, n -> cb.on(code + ":" + n)); break;
            case "BRIGHTNESS": askNumber(c, title, c.getString(R.string.ask_percent), R.string.percent_hint, 0, 100, back, n -> cb.on(code + ":" + n)); break;
            case "RINGER": choose(c, title, R.array.ringer_modes, Auto.RINGER_CODES, back, m -> cb.on(code + ":" + m)); break;
            case "MEDIA": choose(c, title, R.array.media_actions, Auto.MEDIA_CODES, back, m -> cb.on(code + ":" + m)); break;
            case "VOLUME": choose(c, title, R.array.volume_streams, Auto.VOLUME_STREAMS, back,
                    st -> askNumber(c, title, c.getString(R.string.ask_percent), R.string.percent_hint, 0, 100,
                            () -> pickCode(c, code, cb, back), n -> cb.on(code + ":" + st + ":" + n))); break;
            case "URL": askText(c, title, c.getString(R.string.ask_url), InputType.TYPE_TEXT_VARIATION_URI, back,
                    t -> cb.on(code + ":" + (t.contains("://") ? t : "https://" + t))); break;
            case "NOTIFY": askText(c, title, c.getString(R.string.ask_notify), InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, back, t -> cb.on(code + ":" + t)); break;
            default: cb.on(code);
        }
    }

    interface Num { void on(long n); }

    /** Sayı sorar; boşsa bir şey eklemez, aralık dışını sınıra çeker. */
    static void askNumber(Context c, String title, String question, int hint, long min, long max, Runnable back, Num cb) {
        EditText e = new EditText(c);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setHint(hint);
        withBack(c, title, back).setMessage(question).setView(padded(c, e)).setPositiveButton(R.string.ok, (d, w) -> {
            try { cb.on(Math.max(min, Math.min(max, Long.parseLong(e.getText().toString())))); }
            catch (NumberFormatException ignored) { /* boş ya da çok uzun sayı */ }
        }).show();
    }

    /** Metin sorar; boşsa bir şey eklemez. */
    static void askText(Context c, String title, String question, int inputVariation, Runnable back, Picked cb) {
        EditText e = new EditText(c);
        e.setInputType(InputType.TYPE_CLASS_TEXT | inputVariation);
        e.setSingleLine();
        withBack(c, title, back).setMessage(question).setView(padded(c, e)).setPositiveButton(R.string.ok, (d, w) -> {
            String t = e.getText().toString().trim();
            if (!t.isEmpty()) cb.on(t);
        }).show();
    }

    /** Giriş kutusunu pencere metinleriyle aynı yatay boşluğa (24dp; EditText'in kendi 4dp'si dahil) alır. */
    static View padded(Context c, View v) {
        FrameLayout f = new FrameLayout(c);
        f.setPadding(Ui.dp(c, 20), Ui.dp(c, 4), Ui.dp(c, 20), 0);
        f.addView(v);
        return f;
    }

    /** names dizisinden seçtirip codes içindeki karşılığını döner. */
    static void choose(Context c, String title, int names, String[] codes, Runnable back, Picked cb) {
        withBack(c, title, back).setItems(names, (d, i) -> cb.on(codes[i])).show();
    }

    static void pickApp(Context c, Runnable back, Picked cb) {
        List<ResolveInfo> apps = c.getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        TreeMap<String, String> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo r : apps) byName.put(r.loadLabel(c.getPackageManager()).toString(), r.activityInfo.packageName);
        String[] names = byName.keySet().toArray(new String[0]);
        withBack(c, c.getString(R.string.pick_app), back).setItems(names, (d, i) -> cb.on(byName.get(names[i]))).show();
    }
}
