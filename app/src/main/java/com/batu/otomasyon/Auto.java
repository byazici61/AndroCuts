package com.batu.otomasyon;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.content.pm.PackageManager;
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
    static final String TEAMS = "com.microsoft.teams";

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("auto", Context.MODE_PRIVATE); }

    public static JSONArray load(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.contains("list")) { // ilk açılışta örnek otomasyonlar
            JSONArray seed = new JSONArray();
            seed.put(make(1, c.getString(R.string.seed_work_start), 9, 0, 0b0011111, "WIFI_ON", "SCREEN_ON", "OPEN:" + TEAMS));
            seed.put(make(2, c.getString(R.string.seed_work_end), 18, 0, 0b0011111, "CLOSE:" + TEAMS, "WIFI_OFF", "SCREEN_OFF"));
            save(c, seed);
            return seed;
        }
        try { return new JSONArray(p.getString("list", "[]")); } catch (JSONException e) { return new JSONArray(); }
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
                else c.getSystemService(AlarmManager.class).cancel(pending(c, id));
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
            long t = next(Calendar.getInstance(), o.optInt("h"), o.optInt("m"), o.optInt("days"));
            // setAlarmClock: Doze'da bile tam saatinde tetiklenir (durum çubuğunda alarm simgesi çıkar).
            if (t > 0) am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, show), pi);
        }
    }

    static void run(Context c, JSONArray steps) throws InterruptedException {
        for (int i = 0; i < steps.length(); i++) {
            String s = steps.optString(i);
            try { step(c, s); } catch (Exception e) { Log.e("AndroCuts", "adım başarısız: " + s, e); }
            Thread.sleep(2000); // adımlar arası sistemin yetişmesi için
        }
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
                        .setSmallIcon(android.R.drawable.ic_menu_recent_history).setContentTitle(p[1]).setAutoCancel(true).build());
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

    public static String days(Context c, int d) {
        if (d == 0b1111111) return c.getString(R.string.days_every);
        if (d == 0b0011111) return c.getString(R.string.days_weekdays);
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
