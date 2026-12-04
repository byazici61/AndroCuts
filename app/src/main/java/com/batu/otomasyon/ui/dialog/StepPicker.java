package com.batu.otomasyon.ui.dialog;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.text.InputType;
import android.widget.EditText;
import java.util.*;

/** Adım türü (gerekirse uygulama / saniye) seçtirip adım kodunu döner. Yeni adım türü: labels + codes'a ekle. */
public final class StepPicker {
    private StepPicker() {}

    public interface Picked { void on(String step); }

    public static void pick(Context c, Picked cb) {
        String[] labels = {"Wi-Fi aç", "Wi-Fi kapat", "Ekranı aç", "Ekranı kapat", "Uygulama aç", "Uygulama kapat", "Bekle"};
        String[] codes = {"WIFI_ON", "WIFI_OFF", "SCREEN_ON", "SCREEN_OFF", "OPEN", "CLOSE", "WAIT"};
        new AlertDialog.Builder(c).setTitle("Adım").setItems(labels, (d, i) -> {
            String code = codes[i];
            if (code.equals("OPEN") || code.equals("CLOSE")) pickApp(c, pkg -> cb.on(code + ":" + pkg));
            else if (code.equals("WAIT")) {
                EditText e = new EditText(c);
                e.setInputType(InputType.TYPE_CLASS_NUMBER);
                e.setHint("saniye");
                new AlertDialog.Builder(c).setTitle("Kaç saniye?").setView(e).setPositiveButton("Tamam", (d2, w) -> {
                    String s = e.getText().toString();
                    if (!s.isEmpty()) cb.on("WAIT:" + Long.parseLong(s));
                }).show();
            } else cb.on(code);
        }).show();
    }

    public static void pickApp(Context c, Picked cb) {
        List<ResolveInfo> apps = c.getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        TreeMap<String, String> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo r : apps) byName.put(r.loadLabel(c.getPackageManager()).toString(), r.activityInfo.packageName);
        String[] names = byName.keySet().toArray(new String[0]);
        new AlertDialog.Builder(c).setTitle("Uygulama").setItems(names, (d, i) -> cb.on(byName.get(names[i]))).show();
    }
}
