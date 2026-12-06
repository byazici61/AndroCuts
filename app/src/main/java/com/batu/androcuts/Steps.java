package com.batu.androcuts;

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

/** Adım türleri: kodları, çalıştırılmaları ve ekranda görünen metinleri. */
public class Steps {
    // Adımlar metin olarak saklanır: KOD ya da KOD:<parametre>. Örn. WIFI_ON, OPEN:<paket>, WAIT:<saniye>, VOLUME:MEDIA:<yüzde>.
    /** Adım seçicideki sıra; R.array.step_types ile aynı sırada olmalı. */
    public static final String[] STEP_CODES = {"WIFI_ON", "WIFI_OFF", "BT_ON", "BT_OFF", "SCREEN_ON", "SCREEN_OFF",
            "BRIGHTNESS", "TIMEOUT", "FLASH_ON", "FLASH_OFF", "RINGER", "VOLUME", "DND_ON", "DND_OFF", "MEDIA",
            "OPEN", "CLOSE", "CLOSE_ALL", "URL", "NOTIFY", "VIBRATE", "WAIT"};
    /** Seçenekli adımların parametreleri; aynı sırada R.array.ringer_modes / volume_streams / media_actions. */
    public static final String[] RINGER_CODES = {"NORMAL", "VIBRATE", "SILENT"};
    public static final String[] VOLUME_STREAMS = {"MEDIA", "RING", "ALARM"};
    public static final String[] MEDIA_CODES = {"PLAY_PAUSE", "NEXT", "PREVIOUS"};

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

    public static String steps(Context c, JSONArray s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) b.append(i == 0 ? "" : " → ").append(label(c, s.optString(i)));
        return b.length() == 0 ? c.getString(R.string.no_steps) : b.toString();
    }
}
