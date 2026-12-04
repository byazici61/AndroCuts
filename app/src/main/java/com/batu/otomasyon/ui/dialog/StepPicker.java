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
        String[] groups = c.getResources().getStringArray(R.array.step_groups);
        new AlertDialog.Builder(c).setTitle(R.string.pick_step).setItems(groups, (d, g) -> {
            String[] codes = GROUPS[g];
            if (codes.length == 1) { pickCode(c, codes[0], cb); return; }
            String[] types = c.getResources().getStringArray(R.array.step_types);
            String[] names = new String[codes.length];
            for (int i = 0; i < codes.length; i++) names[i] = types[Arrays.asList(Auto.STEP_CODES).indexOf(codes[i])];
            AlertDialog[] sub = new AlertDialog[1];
            sub[0] = new AlertDialog.Builder(c).setCustomTitle(backTitle(c, groups[g], () -> { sub[0].dismiss(); pick(c, cb); }))
                    .setItems(names, (d2, i) -> pickCode(c, codes[i], cb)).show();
        }).show();
    }

    /** Solunda grup listesine dönen ← olan pencere başlığı. */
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

    /** Seçilen koda göre gereken parametreyi sorup adımı döner. */
    static void pickCode(Context c, String code, Picked cb) {
        String title = c.getResources().getStringArray(R.array.step_types)[Arrays.asList(Auto.STEP_CODES).indexOf(code)];
        switch (code) {
            case "OPEN": case "CLOSE": pickApp(c, pkg -> cb.on(code + ":" + pkg)); break;
            case "WAIT": case "VIBRATE": case "TIMEOUT":
                askNumber(c, R.string.how_many_seconds, R.string.seconds, 1, 86400, n -> cb.on(code + ":" + n)); break;
            case "BRIGHTNESS": askNumber(c, R.string.ask_percent, R.string.percent_hint, 0, 100, n -> cb.on(code + ":" + n)); break;
            case "RINGER": choose(c, title, R.array.ringer_modes, Auto.RINGER_CODES, m -> cb.on(code + ":" + m)); break;
            case "MEDIA": choose(c, title, R.array.media_actions, Auto.MEDIA_CODES, m -> cb.on(code + ":" + m)); break;
            case "VOLUME": choose(c, title, R.array.volume_streams, Auto.VOLUME_STREAMS,
                    st -> askNumber(c, R.string.ask_percent, R.string.percent_hint, 0, 100, n -> cb.on(code + ":" + st + ":" + n))); break;
            case "URL": askText(c, R.string.ask_url, InputType.TYPE_TEXT_VARIATION_URI,
                    t -> cb.on(code + ":" + (t.contains("://") ? t : "https://" + t))); break;
            case "NOTIFY": askText(c, R.string.ask_notify, InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, t -> cb.on(code + ":" + t)); break;
            default: cb.on(code);
        }
    }

    interface Num { void on(long n); }

    /** Sayı sorar; boşsa bir şey eklemez, aralık dışını sınıra çeker. */
    static void askNumber(Context c, int title, int hint, long min, long max, Num cb) {
        EditText e = new EditText(c);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setHint(hint);
        new AlertDialog.Builder(c).setTitle(title).setView(e).setPositiveButton(R.string.ok, (d, w) -> {
            try { cb.on(Math.max(min, Math.min(max, Long.parseLong(e.getText().toString())))); }
            catch (NumberFormatException ignored) { /* boş ya da çok uzun sayı */ }
        }).show();
    }

    /** Metin sorar; boşsa bir şey eklemez. */
    static void askText(Context c, int title, int inputVariation, Picked cb) {
        EditText e = new EditText(c);
        e.setInputType(InputType.TYPE_CLASS_TEXT | inputVariation);
        e.setSingleLine();
        new AlertDialog.Builder(c).setTitle(title).setView(e).setPositiveButton(R.string.ok, (d, w) -> {
            String t = e.getText().toString().trim();
            if (!t.isEmpty()) cb.on(t);
        }).show();
    }

    /** names dizisinden seçtirip codes içindeki karşılığını döner. */
    static void choose(Context c, String title, int names, String[] codes, Picked cb) {
        new AlertDialog.Builder(c).setTitle(title).setItems(names, (d, i) -> cb.on(codes[i])).show();
    }

    public static void pickApp(Context c, Picked cb) {
        List<ResolveInfo> apps = c.getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        TreeMap<String, String> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo r : apps) byName.put(r.loadLabel(c.getPackageManager()).toString(), r.activityInfo.packageName);
        String[] names = byName.keySet().toArray(new String[0]);
        new AlertDialog.Builder(c).setTitle(R.string.pick_app).setItems(names, (d, i) -> cb.on(byName.get(names[i]))).show();
    }
}
