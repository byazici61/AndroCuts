package com.batu.androcuts;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.bluetooth.BluetoothAdapter;
import android.hardware.camera2.*;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.*;
import android.provider.Settings;
import android.view.KeyEvent;
import android.util.Log;
import org.json.*;
import java.util.Calendar;
import java.util.StringJoiner;

/** Otomasyonların saklanması, zamanlanması ve adımların çalıştırılması. */
public class Auto {
    // Adımlar metin olarak saklanır: KOD ya da KOD:<parametre>. Örn. WIFI_ON, OPEN:<paket>, WAIT:<saniye>, VOLUME:MEDIA:<yüzde>.
    /** Adım seçicideki sıra; R.array.step_types ile aynı sırada olmalı. */
    public static final String[] STEP_CODES = {"WIFI_ON", "WIFI_OFF", "BT_ON", "BT_OFF", "SCREEN_ON", "SCREEN_OFF",
            "BRIGHTNESS", "TIMEOUT", "FLASH_ON", "FLASH_OFF", "RINGER", "VOLUME", "DND_ON", "DND_OFF", "MEDIA",
            "OPEN", "CLOSE", "CLOSE_ALL", "URL", "NOTIFY", "VIBRATE", "WAIT"};
    /** Seçenekli adımların parametreleri; aynı sırada R.array.ringer_modes / volume_streams / media_actions. */
    public static final String[] RINGER_CODES = {"NORMAL", "VIBRATE", "SILENT"};
    public static final String[] VOLUME_STREAMS = {"MEDIA", "RING", "ALARM"};
    public static final String[] MEDIA_CODES = {"PLAY_PAUSE", "NEXT", "PREVIOUS"};

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("auto", Context.MODE_PRIVATE); }

    public static JSONArray load(Context c) {
        try { return new JSONArray(prefs(c).getString("list", "[]")); } catch (JSONException e) { return new JSONArray(); }
    }

    public static void save(Context c, JSONArray a) { prefs(c).edit().putString("list", a.toString()).commit(); }

    public static JSONObject make(int id, String name, int h, int m, int days, String... steps) {
        try {
            JSONObject o = new JSONObject().put("id", id).put("name", name).put("h", h).put("m", m)
                    .put("days", days).put("enabled", true);
            JSONArray s = new JSONArray();
            for (String x : steps) s.put(x);
            return o.put("steps", s);
        } catch (JSONException e) { throw new RuntimeException(e); }
    }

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

    static PendingIntent pending(Context c, int id) {
        Intent i = new Intent(c, RunService.class).putExtra("id", id);
        return PendingIntent.getForegroundService(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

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

    /** Adımları sırayla çalıştırır; hata veren adımları döner (çalışma günlüğü için). */
    static JSONArray run(Context c, JSONArray steps) throws InterruptedException {
        JSONArray failed = new JSONArray();
        for (int i = 0; i < steps.length(); i++) {
            String s = steps.optString(i);
            try { step(c, s); } catch (Exception e) { Log.e("AndroCuts", "adım başarısız: " + s, e); failed.put(s); }
            Thread.sleep(2000); // adımlar arası sistemin yetişmesi için
        }
        return failed;
    }

    /** Kartta gösterilen son çalışma satırı; hiç çalışmadıysa null. */
    public static String lastRun(Context c, JSONObject o) {
        long t = o.optLong("lastRun");
        if (t == 0) return null;
        String when = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT,
                c.getResources().getConfiguration().getLocales().get(0)).format(new java.util.Date(t));
        JSONArray f = o.optJSONArray("failed");
        return f == null || f.length() == 0 ? c.getString(R.string.last_run, when) : c.getString(R.string.last_run_failed, when, steps(c, f));
    }

    static void step(Context c, String s) throws Exception {
        String[] p = s.split(":", 2);
        switch (p[0]) {
            case "WIFI_ON":
            case "WIFI_OFF":
                c.getSystemService(WifiManager.class).setWifiEnabled(p[0].equals("WIFI_ON"));
                break;
            case "SCREEN_ON":
                PowerManager.WakeLock wl = c.getSystemService(PowerManager.class).newWakeLock(
                        PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE, "oto:wake");
                wl.acquire(3000);
                c.startActivity(new Intent(c, WakeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                break;
            case "SCREEN_OFF":
                c.getSystemService(DevicePolicyManager.class).lockNow();
                break;
            case "OPEN":
                Intent li = c.getPackageManager().getLaunchIntentForPackage(p[1]);
                if (li != null) c.startActivity(li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                break;
            case "CLOSE":
                ClickService cs = ClickService.instance;
                if (cs != null) {
                    // Ayarlar ekranına dokunabilmek için ekran açık olmalı (telefonda kilit ekranı yok varsayımıyla).
                    if (!c.getSystemService(PowerManager.class).isInteractive()) { step(c, "SCREEN_ON"); Thread.sleep(2000); }
                    if (!cs.forceStop(p[1])) Log.w("AndroCuts", "Zorla durdur basılamadı (zaten kapalı olabilir): " + p[1]);
                    break;
                }
                // Erişilebilirlik kapalıysa yedek yol: Samsung'da çoğu zaman etkisiz.
                c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                Thread.sleep(1500);
                c.getSystemService(ActivityManager.class).killBackgroundProcesses(p[1]);
                break;
            case "CLOSE_ALL": {
                ClickService cs2 = ClickService.instance;
                if (cs2 != null) {
                    if (!c.getSystemService(PowerManager.class).isInteractive()) { step(c, "SCREEN_ON"); Thread.sleep(2000); }
                    if (cs2.clearRecents()) break;
                    Log.w("AndroCuts", "Son uygulamalarda 'Tümünü kapat' bulunamadı; arka plan işlemleri öldürülüyor");
                }
                // Yedek yol: kartlar listede kalır ama arka plandaki işlemler kapanır.
                ActivityManager am = c.getSystemService(ActivityManager.class);
                for (android.content.pm.ResolveInfo r : c.getPackageManager().queryIntentActivities(
                        new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0))
                    if (!r.activityInfo.packageName.equals(c.getPackageName())) am.killBackgroundProcesses(r.activityInfo.packageName);
                break;
            }
            case "WAIT":
                Thread.sleep(Long.parseLong(p[1]) * 1000);
                break;
            case "BT_ON":
            case "BT_OFF": {
                BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter(); // targetSdk 28 sayesinde izinli
                if (bt == null) break;
                if (p[0].equals("BT_ON")) bt.enable(); else bt.disable();
                break;
            }
            case "FLASH_ON":
            case "FLASH_OFF": {
                CameraManager cm = c.getSystemService(CameraManager.class);
                for (String id : cm.getCameraIdList())
                    if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                        cm.setTorchMode(id, p[0].equals("FLASH_ON"));
                        break;
                    }
                break;
            }
            case "DND_ON":
            case "DND_OFF":
                c.getSystemService(NotificationManager.class).setInterruptionFilter(p[0].equals("DND_ON")
                        ? NotificationManager.INTERRUPTION_FILTER_PRIORITY : NotificationManager.INTERRUPTION_FILTER_ALL);
                break;
            case "RINGER":
                c.getSystemService(AudioManager.class).setRingerMode(p[1].equals("SILENT") ? AudioManager.RINGER_MODE_SILENT
                        : p[1].equals("VIBRATE") ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
                break;
            case "VOLUME": {
                String[] v = p[1].split(":");
                int stream = v[0].equals("RING") ? AudioManager.STREAM_RING : v[0].equals("ALARM") ? AudioManager.STREAM_ALARM : AudioManager.STREAM_MUSIC;
                AudioManager am = c.getSystemService(AudioManager.class);
                am.setStreamVolume(stream, Math.round(am.getStreamMaxVolume(stream) * percent(v[1]) / 100f), 0);
                break;
            }
            case "BRIGHTNESS":
                Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(1, Math.round(255 * percent(p[1]) / 100f)));
                break;
            case "TIMEOUT":
                Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, Integer.parseInt(p[1]) * 1000);
                break;
            case "MEDIA": {
                int key = p[1].equals("NEXT") ? KeyEvent.KEYCODE_MEDIA_NEXT
                        : p[1].equals("PREVIOUS") ? KeyEvent.KEYCODE_MEDIA_PREVIOUS : KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
                AudioManager am = c.getSystemService(AudioManager.class);
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
                break;
            }
            case "URL":
                c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(p[1])).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                break;
            case "NOTIFY": {
                NotificationManager nm = c.getSystemService(NotificationManager.class);
                nm.createNotificationChannel(new NotificationChannel("notify", c.getString(R.string.notif_channel_reminders), NotificationManager.IMPORTANCE_HIGH));
                nm.notify((int) System.currentTimeMillis(), new Notification.Builder(c, "notify")
                        .setSmallIcon(R.drawable.ic_notify).setContentTitle(p[1]).setAutoCancel(true).build());
                break;
            }
            case "VIBRATE":
                c.getSystemService(Vibrator.class).vibrate(VibrationEffect.createOneShot(Long.parseLong(p[1]) * 1000, VibrationEffect.DEFAULT_AMPLITUDE));
                break;
        }
    }

    /** Elle bozulmuş veriye karşı 0..100 aralığına sıkıştırır. */
    static int percent(String s) { return Math.max(0, Math.min(100, Integer.parseInt(s))); }

    /** codes içindeki kodun names dizisindeki karşılığı; bilinmiyorsa kodun kendisi. */
    static String option(Context c, int namesRes, String[] codes, String code) {
        int i = java.util.Arrays.asList(codes).indexOf(code);
        return i < 0 ? code : c.getResources().getStringArray(namesRes)[i];
    }

    static String appName(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) { return pkg; }
    }

    public static String label(Context c, String s) {
        String[] p = s.split(":", 2);
        if (p.length == 1) return option(c, R.array.step_types, STEP_CODES, s); // parametresiz adımlar
        try {
            switch (p[0]) {
                case "OPEN": return c.getString(R.string.step_open, appName(c, p[1]));
                case "CLOSE": return c.getString(R.string.step_close, appName(c, p[1]));
                case "WAIT": return c.getString(R.string.step_wait, p[1]);
                case "RINGER": return c.getString(R.string.step_ringer, option(c, R.array.ringer_modes, RINGER_CODES, p[1]));
                case "VOLUME": {
                    String[] v = p[1].split(":");
                    return c.getString(R.string.step_volume, option(c, R.array.volume_streams, VOLUME_STREAMS, v[0]), percent(v[1]));
                }
                case "BRIGHTNESS": return c.getString(R.string.step_brightness, percent(p[1]));
                case "TIMEOUT": return c.getString(R.string.step_timeout, p[1]);
                case "MEDIA": return c.getString(R.string.step_media, option(c, R.array.media_actions, MEDIA_CODES, p[1]));
                case "URL": return c.getString(R.string.step_url, p[1]);
                case "NOTIFY": return c.getString(R.string.step_notify, p[1]);
                case "VIBRATE": return c.getString(R.string.step_vibrate, p[1]);
            }
        } catch (RuntimeException e) { /* bozuk parametre: ham metni göster, liste çökmesin */ }
        return s;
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

    public static String steps(Context c, JSONArray s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) b.append(i == 0 ? "" : " → ").append(label(c, s.optString(i)));
        return b.length() == 0 ? c.getString(R.string.no_steps) : b.toString();
    }
}
