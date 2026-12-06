// Auto.java — Kestirmelerin veri katmanı: SharedPreferences'ta JSON olarak saklama, ekleme/düzenleme/silme,
// bir sonraki çalışma zamanının hesabı ve alarm kurma, atlama, tek seferlik tarih, yedek ve ana ekran kısayolu.
// Bir kestirme JSON nesnesidir: id, name, h, m, days (bit maskesi), steps (adım kodları), enabled, notify,
// date (yyyy-MM-dd, isteğe bağlı), skip (atlanacak çalışmanın zamanı), lastRun ve failed (son çalışma günlüğü).
package com.batu.androcuts;

import android.app.*;
import android.content.*;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.hardware.camera2.*;
import android.os.*;
import org.json.*;
import java.util.Calendar;
import java.util.StringJoiner;

/** Kestirmelerin saklanması, zamanlanması, yedeği ve kısayolları; adımlar Steps içinde. */
public class Auto {
    /** Kestirmelerin ve uygulama tercihlerinin tutulduğu "auto" tercih dosyası. */
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("auto", Context.MODE_PRIVATE); }

    /** Kayıtlı tüm kestirmeler; veri yoksa ya da bozuksa boş liste. */
    public static JSONArray load(Context c) {
        try { return new JSONArray(prefs(c).getString("list", "[]")); } catch (JSONException e) { return new JSONArray(); }
    }

    /** Listeyi hemen (commit) diske yazar; alarm ya da servis hemen ardından okuyabilir. */
    public static void save(Context c, JSONArray a) { prefs(c).edit().putString("list", a.toString()).commit(); }

    /** Yeni kestirme nesnesi kurar (etkin olarak). days: bit0 = Pazartesi … bit6 = Pazar; steps: adım kodları. */
    public static JSONObject make(int id, String name, int h, int m, int days, String... steps) {
        try {
            JSONObject o = new JSONObject().put("id", id).put("name", name).put("h", h).put("m", m)
                    .put("days", days).put("enabled", true);
            JSONArray s = new JSONArray();
            for (String x : steps) s.put(x);
            return o.put("steps", s);
        } catch (JSONException e) { throw new RuntimeException(e); }
    }

    /** update() için değişiklik: nesneyi değiştirip döner; null dönerse kestirme silinir. */
    public interface Change { JSONObject apply(JSONObject o) throws JSONException; }

    /** id'li kestirmeyi değiştirir (null dönerse siler), kaydeder ve alarmları yeniden kurar. */
    public static void update(Context c, int id, Change ch) {
        JSONArray a = load(c), out = new JSONArray();
        try {
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                JSONObject n = o.getInt("id") == id ? ch.apply(o) : o;
                if (n != null) out.put(n);
                else {
                    c.getSystemService(AlarmManager.class).cancel(pending(c, id));
                    // ana ekrana eklenmiş kısayolu da devre dışı bırak: dokununca boşa çalışmasın
                    c.getSystemService(ShortcutManager.class).disableShortcuts(java.util.List.of(shortcutId(id)));
                }
            }
        } catch (JSONException e) { throw new RuntimeException(e); }
        save(c, out);
        scheduleAll(c);
    }

    /** Yeni kestirmeye boş bir id verip ekler ve alarmları yeniden kurar. */
    public static void add(Context c, JSONObject o) {
        JSONArray a = load(c);
        int max = 0;
        for (int i = 0; i < a.length(); i++) max = Math.max(max, a.optJSONObject(i).optInt("id"));
        try { a.put(o.put("id", max + 1)); } catch (JSONException e) { throw new RuntimeException(e); }
        save(c, a);
        scheduleAll(c);
    }

    /** id'li kestirme; yoksa null. */
    static JSONObject find(Context c, int id) {
        JSONArray a = load(c);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optInt("id") == id) return a.optJSONObject(i);
        return null;
    }

    /** days: bit0 = Pazartesi ... bit6 = Pazar. Şu andan sonraki ilk uygun zamanı döner, yoksa -1. */
    static long next(Calendar now, int h, int m, int days) {
        for (int i = 0; i <= 7; i++) {
            Calendar c = (Calendar) now.clone();
            c.add(Calendar.DAY_OF_YEAR, i);
            c.set(Calendar.HOUR_OF_DAY, h);
            c.set(Calendar.MINUTE, m);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            int bit = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Pzt=0 ... Paz=6
            if (c.after(now) && (days & (1 << bit)) != 0) return c.getTimeInMillis();
        }
        return -1;
    }

    /** Tek seferlik tarih (date: yyyy-MM-dd) varsa yalnız o gün, yoksa günlere göre now'dan sonraki ilk zaman; yoksa -1. */
    static long nextRun(JSONObject o, Calendar now) {
        String date = o.optString("date");
        if (date.isEmpty()) return next(now, o.optInt("h"), o.optInt("m"), o.optInt("days"));
        try {
            String[] d = date.split("-");
            Calendar c = (Calendar) now.clone();
            c.clear();
            c.set(Integer.parseInt(d[0]), Integer.parseInt(d[1]) - 1, Integer.parseInt(d[2]), o.optInt("h"), o.optInt("m"));
            return c.after(now) ? c.getTimeInMillis() : -1;
        } catch (RuntimeException e) { return -1; } // bozuk tarih: hiç çalışmaz
    }

    /** "skip" bir sonraki çalışmanın zamanını tutar; o zaman gelince atlanıp sonrakine kurulur. */
    static long scheduled(JSONObject o, Calendar now) {
        long t = nextRun(o, now);
        if (t > 0 && t == o.optLong("skip")) {
            Calendar after = (Calendar) now.clone();
            after.setTimeInMillis(t);
            t = nextRun(o, after);
        }
        return t;
    }

    /** Bir sonraki çalışma atlanacak mı (kartta gösterilir). */
    public static boolean skipping(JSONObject o) {
        long t = nextRun(o, Calendar.getInstance());
        return t > 0 && t == o.optLong("skip");
    }

    /** Bir sonraki çalışmayı atlar ya da (on=false) atlamayı geri alır. */
    public static void skipNext(Context c, int id, boolean on) {
        update(c, id, x -> on ? x.put("skip", nextRun(x, Calendar.getInstance())) : x.put("skip", 0));
    }

    /** Ana ekran kısayolunun kimliği; silmede aynı kimlikle devre dışı bırakılır. */
    static String shortcutId(int id) { return "cut-" + id; }

    /** Kestirmeyi ana ekrana kısayol olarak ekletir; dokununca RunActivity onu çalıştırır. Başlatıcı desteklemiyorsa false. */
    public static boolean pin(Context c, JSONObject o) {
        ShortcutManager sm = c.getSystemService(ShortcutManager.class);
        if (!sm.isRequestPinShortcutSupported()) return false;
        Intent run = new Intent(RunActivity.ACTION).setClass(c, RunActivity.class).putExtra("id", o.optInt("id"));
        return sm.requestPinShortcut(new ShortcutInfo.Builder(c, shortcutId(o.optInt("id")))
                .setShortLabel(o.optString("name")).setIcon(Icon.createWithResource(c, R.mipmap.ic_launcher))
                .setIntent(run).build(), null);
    }

    /** Kayıtlı kestirmeyi arka planda çalıştırır (kısayol, hızlı ayarlar kutucuğu). */
    public static void start(Context c, int id) {
        c.startForegroundService(new Intent(c, RunService.class).putExtra("id", id));
    }

    /** Yedek dosyasının içeriği: kestirme listesi. */
    public static String export(Context c) {
        try { return load(c).toString(2); } catch (JSONException e) { throw new RuntimeException(e); }
    }

    /** Yedekteki kestirmeleri mevcutların yanına yeni id'lerle ekler (hiçbir şey silinmez); eklenen sayıyı döner.
     *  Dosya dışarıdan geldiği için önce hepsi doğrulanır: biri bozuksa hiçbiri eklenmez (JSONException). */
    public static int importJson(Context c, String text) throws JSONException {
        JSONArray in = new JSONArray(text), ok = new JSONArray();
        for (int i = 0; i < in.length(); i++) {
            JSONObject x = in.getJSONObject(i);
            int h = x.getInt("h"), m = x.getInt("m"), days = x.getInt("days");
            String name = x.getString("name").trim();
            if (name.isEmpty() || h < 0 || h > 23 || m < 0 || m > 59 || days < 0 || days > 0b1111111) throw new JSONException("geçersiz kestirme " + i);
            JSONArray st = x.getJSONArray("steps");
            String[] steps = new String[st.length()];
            for (int k = 0; k < steps.length; k++) steps[k] = st.getString(k);
            JSONObject o = make(0, name, h, m, days, steps).put("enabled", x.optBoolean("enabled", true)).put("notify", x.optBoolean("notify"));
            if (!x.optString("date").isEmpty()) o.put("date", x.getString("date"));
            ok.put(o);
        }
        for (int i = 0; i < ok.length(); i++) add(c, ok.getJSONObject(i));
        return ok.length();
    }

    /** Alarm çalınca id'li kestirmeyi RunService'e çalıştıracak bekleyen Intent; id başına bir tane. */
    static PendingIntent pending(Context c, int id) {
        Intent i = new Intent(c, RunService.class).putExtra("id", id);
        return PendingIntent.getForegroundService(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Tüm kestirmelerin alarmını siler ve etkin olanlar için bir sonrakini yeniden kurar. */
    public static void scheduleAll(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        JSONArray a = load(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            PendingIntent pi = pending(c, o.optInt("id"));
            am.cancel(pi);
            if (!o.optBoolean("enabled")) continue;
            long t = scheduled(o, Calendar.getInstance());
            // setAlarmClock: Doze'da bile tam saatinde tetiklenir (durum çubuğunda alarm simgesi çıkar).
            if (t > 0) am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, show), pi);
        }
    }

    /** Kartta gösterilen son çalışma satırı; hiç çalışmadıysa null. */
    public static String lastRun(Context c, JSONObject o) {
        long t = o.optLong("lastRun");
        if (t == 0) return null;
        String when = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT,
                c.getResources().getConfiguration().getLocales().get(0)).format(new java.util.Date(t));
        JSONArray f = o.optJSONArray("failed");
        return f == null || f.length() == 0 ? c.getString(R.string.last_run, when) : c.getString(R.string.last_run_failed, when, Steps.steps(c, f));
    }

    /** Kartta ve formda gösterilen gün metni: tek seferlik tarih varsa o tarih, yoksa günler. */
    public static String when(Context c, int d, String date) {
        if (date == null || date.isEmpty()) return days(c, d);
        try {
            String[] p = date.split("-");
            Calendar cal = Calendar.getInstance();
            cal.clear();
            cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            return java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM,
                    c.getResources().getConfiguration().getLocales().get(0)).format(cal.getTime());
        } catch (RuntimeException e) { return date; }
    }

    /** Gün maskesinin okunur metni: Her gün, Hafta içi, Hafta sonu, Gün seçilmedi ya da "Pzt Çar" gibi kısaltmalar. */
    public static String days(Context c, int d) {
        if (d == 0b1111111) return c.getString(R.string.days_every);
        if (d == 0b0011111) return c.getString(R.string.days_weekdays);
        if (d == 0b1100000) return c.getString(R.string.days_weekend);
        if (d == 0) return c.getString(R.string.days_none);
        String[] names = c.getResources().getStringArray(R.array.day_short);
        StringJoiner j = new StringJoiner(" ");
        for (int i = 0; i < 7; i++) if ((d & (1 << i)) != 0) j.add(names[i]);
        return j.toString();
    }

}
