package com.batu.otomasyon.ui.dialog;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.text.InputType;
import android.widget.EditText;
import com.batu.otomasyon.Auto;
import com.batu.otomasyon.R;
import java.util.*;

/** Adım türü (gerekirse uygulama / saniye) seçtirip adım kodunu döner. Yeni adım türü: Auto.STEP_CODES + strings.xml step_types (tüm dillerde) + Auto.step/label. */
public final class StepPicker {
    private StepPicker() {}

    public interface Picked { void on(String step); }

    public static void pick(Context c, Picked cb) {
        new AlertDialog.Builder(c).setTitle(R.string.pick_step).setItems(R.array.step_types, (d, i) -> {
            String code = Auto.STEP_CODES[i];
            String title = c.getResources().getStringArray(R.array.step_types)[i];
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
        }).show();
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
