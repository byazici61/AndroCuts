package com.batu.otomasyon;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class MainActivity extends Activity {
    static final String[] DAYS = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};
    LinearLayout list;
    TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = vbox(this);
        root.setPadding(dp(16), dp(8), dp(16), dp(96)); // altta yuvarlak butona yer
        TextView title = new TextView(this);
        title.setText("Android Kestirmeler");
        title.setTextSize(26);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(getColor(R.color.yazi));
        title.setPadding(dp(4), dp(20), 0, dp(12));
        root.addView(title);
        status = new TextView(this);
        status.setTextColor(getColor(R.color.soluk));
        status.setTextSize(13);
        root.addView(status);
        list = vbox(this);
        root.addView(list);
        ScrollView sv = new ScrollView(this);
        sv.addView(root);

        TextView add = new TextView(this);
        add.setText("+");
        add.setTextSize(30);
        add.setGravity(Gravity.CENTER);
        add.setTextColor(getColor(R.color.vurguKoyu));
        add.setBackground(shape(GradientDrawable.OVAL, R.color.vurgu, 0));
        add.setElevation(dp(6));
        add.setContentDescription("Yeni kestirme");
        add.setOnClickListener(v -> edit(null));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(60), dp(60), Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, dp(24), dp(24));

        FrameLayout frame = new FrameLayout(this);
        frame.addView(sv);
        frame.addView(add, lp);
        setContentView(frame);
    }

    GradientDrawable shape(int type, int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(type);
        g.setColor(getColor(color));
        if (radiusDp > 0) g.setCornerRadius(dp(radiusDp));
        return g;
    }

    @Override protected void onResume() {
        super.onResume();
        Auto.scheduleAll(this); // ilk kurulumda örnekler de zamanlansın
        refresh();
    }

    void refresh() {
        boolean admin = getSystemService(DevicePolicyManager.class).isAdminActive(new ComponentName(this, AdminReceiver.class));
        boolean overlay = Settings.canDrawOverlays(this);
        boolean battery = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        // Yalnızca eksik izinleri göster; hepsi tamamsa ekran temiz kalsın.
        StringBuilder miss = new StringBuilder();
        if (!admin) miss.append("✗ Ekran kapatma izni yok\n");
        if (!overlay) miss.append("✗ Arka plandan uygulama açma izni yok\n");
        if (!battery) miss.append("✗ Pil kısıtlaması açık\n");
        if (ClickService.instance == null) miss.append("✗ Uygulama kapatma (erişilebilirlik) kapalı\n");
        status.setText(miss.length() == 0 ? "" : miss + "Bilgisayarda kur.sh'yi çalıştır.");
        status.setVisibility(miss.length() == 0 ? View.GONE : View.VISIBLE);

        list.removeAllViews();
        JSONArray a = Auto.load(this);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), dp(14), dp(12), dp(14));
            row.setBackground(shape(GradientDrawable.RECTANGLE, R.color.kart, 16));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.setMargins(0, dp(6), 0, dp(6));
            row.setLayoutParams(rlp);
            LinearLayout texts = vbox(this);
            TextView time = new TextView(this);
            time.setText(String.format(Locale.ROOT, "%02d:%02d", o.optInt("h"), o.optInt("m")));
            time.setTextSize(28);
            time.setTextColor(getColor(o.optBoolean("enabled") ? R.color.yazi : R.color.soluk));
            texts.addView(time);
            TextView t = new TextView(this);
            t.setText(o.optString("name") + " · " + days(o.optInt("days")));
            t.setTextSize(15);
            t.setTextColor(getColor(R.color.yazi));
            texts.addView(t);
            TextView st = new TextView(this);
            st.setText(steps(o.optJSONArray("steps")));
            st.setTextSize(13);
            st.setTextColor(getColor(R.color.soluk));
            st.setPadding(0, dp(4), 0, 0);
            texts.addView(st);
            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
            TextView run = new TextView(this);
            run.setText("▶");
            run.setTextSize(16);
            run.setGravity(Gravity.CENTER);
            run.setTextColor(getColor(R.color.vurgu));
            run.setBackground(shape(GradientDrawable.OVAL, R.color.bg, 0));
            run.setContentDescription("Şimdi çalıştır");
            LinearLayout.LayoutParams runLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            runLp.setMarginEnd(dp(8));
            run.setLayoutParams(runLp);
            run.setOnClickListener(v -> {
                startForegroundService(new Intent(this, RunService.class).putExtra("id", o.optInt("id")));
                toast("Çalıştırılıyor: " + o.optString("name"));
            });
            row.addView(run);
            Switch sw = new Switch(this);
            sw.setChecked(o.optBoolean("enabled"));
            int[][] st2 = {{android.R.attr.state_checked}, {}};
            sw.setThumbTintList(new android.content.res.ColorStateList(st2, new int[]{getColor(R.color.vurgu), getColor(R.color.soluk)}));
            sw.setTrackTintList(new android.content.res.ColorStateList(st2, new int[]{getColor(R.color.vurguKoyu), getColor(R.color.bg)}));
            sw.setOnCheckedChangeListener((v, on) -> update(o.optInt("id"), x -> x.put("enabled", on)));
            row.addView(sw);
            row.setOnClickListener(v -> edit(o));
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this).setMessage("\"" + o.optString("name") + "\" silinsin mi?")
                        .setPositiveButton("Sil", (d, w) -> update(o.optInt("id"), x -> null))
                        .setNegativeButton("Vazgeç", null).show();
                return true;
            });
            list.addView(row);
        }
    }

    interface Change { JSONObject apply(JSONObject o) throws JSONException; }

    /** id'li kestirmeyi değiştirir (null dönerse siler), kaydeder ve alarmları yeniden kurar. */
    void update(int id, Change ch) {
        JSONArray a = Auto.load(this), out = new JSONArray();
        try {
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                JSONObject n = o.getInt("id") == id ? ch.apply(o) : o;
                if (n != null) out.put(n);
                else getSystemService(AlarmManager.class).cancel(Auto.pending(this, id));
            }
        } catch (JSONException e) { throw new RuntimeException(e); }
        Auto.save(this, out);
        Auto.scheduleAll(this);
        refresh();
    }

    void edit(JSONObject src) {
        int[] hm = {src == null ? 9 : src.optInt("h"), src == null ? 0 : src.optInt("m")};
        int[] days = {src == null ? 0b0011111 : src.optInt("days")};
        List<String> steps = new ArrayList<>();
        if (src != null) { JSONArray s = src.optJSONArray("steps"); for (int i = 0; i < s.length(); i++) steps.add(s.optString(i)); }

        LinearLayout box = vbox(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = new EditText(this);
        name.setHint("İsim");
        name.setText(src == null ? "" : src.optString("name"));
        box.addView(name);
        Button time = new Button(this);
        Runnable showTime = () -> time.setText(String.format(Locale.ROOT, "Saat: %02d:%02d", hm[0], hm[1]));
        showTime.run();
        time.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> { hm[0] = h; hm[1] = m; showTime.run(); }, hm[0], hm[1], true).show());
        box.addView(time);
        Button dayBtn = new Button(this);
        dayBtn.setText("Günler: " + days(days[0]));
        dayBtn.setOnClickListener(v -> {
            boolean[] sel = new boolean[7];
            for (int i = 0; i < 7; i++) sel[i] = (days[0] & (1 << i)) != 0;
            new AlertDialog.Builder(this).setTitle("Günler")
                    .setMultiChoiceItems(DAYS, sel, (d, i, on) -> days[0] = on ? days[0] | (1 << i) : days[0] & ~(1 << i))
                    .setPositiveButton("Tamam", (d, w) -> dayBtn.setText("Günler: " + days(days[0]))).show();
        });
        box.addView(dayBtn);
        TextView hdr = new TextView(this);
        hdr.setText("Adımlar (silmek için dokun):");
        hdr.setTypeface(null, Typeface.BOLD);
        hdr.setPadding(0, dp(12), 0, dp(4));
        box.addView(hdr);
        LinearLayout stepBox = vbox(this);
        box.addView(stepBox);
        Runnable[] renderSteps = new Runnable[1];
        renderSteps[0] = () -> {
            stepBox.removeAllViews();
            for (int i = 0; i < steps.size(); i++) {
                int idx = i;
                TextView t = new TextView(this);
                t.setText((i + 1) + ". " + Auto.label(this, steps.get(i)) + "   ✕");
                t.setTextSize(16);
                t.setPadding(0, dp(6), 0, dp(6));
                t.setOnClickListener(v -> { steps.remove(idx); renderSteps[0].run(); });
                stepBox.addView(t);
            }
        };
        renderSteps[0].run();
        Button addStep = new Button(this);
        addStep.setText("+ Adım ekle");
        addStep.setOnClickListener(v -> pickStep(s -> { steps.add(s); renderSteps[0].run(); }));
        box.addView(addStep);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this).setTitle(src == null ? "Yeni kestirme" : "Düzenle").setView(sv)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String n = name.getText().toString().trim();
                    JSONObject o = Auto.make(0, n.isEmpty() ? "Kestirme" : n, hm[0], hm[1], days[0], steps.toArray(new String[0]));
                    if (src == null) {
                        JSONArray a = Auto.load(this);
                        int max = 0;
                        for (int i = 0; i < a.length(); i++) max = Math.max(max, a.optJSONObject(i).optInt("id"));
                        try { a.put(o.put("id", max + 1)); } catch (JSONException e) { throw new RuntimeException(e); }
                        Auto.save(this, a);
                        Auto.scheduleAll(this);
                        refresh();
                    } else {
                        update(src.optInt("id"), x -> o.put("id", src.optInt("id")).put("enabled", src.optBoolean("enabled")));
                    }
                })
                .setNegativeButton("Vazgeç", null).show();
    }

    interface Picked { void on(String step); }

    void pickStep(Picked cb) {
        String[] labels = {"Wi-Fi aç", "Wi-Fi kapat", "Ekranı aç", "Ekranı kapat", "Uygulama aç", "Uygulama kapat", "Bekle"};
        String[] codes = {"WIFI_ON", "WIFI_OFF", "SCREEN_ON", "SCREEN_OFF", "OPEN", "CLOSE", "WAIT"};
        new AlertDialog.Builder(this).setTitle("Adım").setItems(labels, (d, i) -> {
            String c = codes[i];
            if (c.equals("OPEN") || c.equals("CLOSE")) pickApp(pkg -> cb.on(c + ":" + pkg));
            else if (c.equals("WAIT")) {
                EditText e = new EditText(this);
                e.setInputType(InputType.TYPE_CLASS_NUMBER);
                e.setHint("saniye");
                new AlertDialog.Builder(this).setTitle("Kaç saniye?").setView(e).setPositiveButton("Tamam", (d2, w) -> {
                    String s = e.getText().toString();
                    if (!s.isEmpty()) cb.on("WAIT:" + Long.parseLong(s));
                }).show();
            } else cb.on(c);
        }).show();
    }

    void pickApp(Picked cb) {
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        TreeMap<String, String> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo r : apps) byName.put(r.loadLabel(getPackageManager()).toString(), r.activityInfo.packageName);
        String[] names = byName.keySet().toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("Uygulama").setItems(names, (d, i) -> cb.on(byName.get(names[i]))).show();
    }

    String steps(JSONArray s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) b.append(i == 0 ? "" : " → ").append(Auto.label(this, s.optString(i)));
        return b.length() == 0 ? "(adım yok)" : b.toString();
    }

    static String days(int d) {
        if (d == 0b1111111) return "Her gün";
        if (d == 0b0011111) return "Hafta içi";
        StringJoiner j = new StringJoiner(" ");
        for (int i = 0; i < 7; i++) if ((d & (1 << i)) != 0) j.add(DAYS[i]);
        return d == 0 ? "Gün seçilmedi (çalışmaz)" : j.toString();
    }

    static String ok(boolean b) { return b ? "✓" : "✗ (kurulum komutlarını çalıştır)"; }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    static LinearLayout vbox(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
}
