// Perms.java — Uygulamanın özel izinleri: verilip verilmediği, hangi adımın hangisini istediği,
// eksik olanın sistem ayar ekranını açarak istenmesi ve ayarlardaki kırmızı nokta durumu.
package com.batu.androcuts;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;

/** Özel izinler: hangisi verilmiş, hangi adım hangisini ister, eksikse ilgili sistem ayarını açarak ister. */
public final class Perms {
    /** İzin numaraları; R.array.perm_names dizisindeki sırayla aynı olmalı. */
    public static final int ADMIN = 0, OVERLAY = 1, BATTERY = 2, DND = 3, WRITE_SETTINGS = 4, ACCESSIBILITY = 5, NOTIFICATIONS = 6;
    /** Toplam izin sayısı (döngüler ve bit maskeleri için). */
    public static final int COUNT = 7; // sıra R.array.perm_names ile aynı

    /** Yalnız statik yardımcılar: örneği oluşturulmaz. */
    private Perms() {}

    /** p numaralı izin şu an verilmiş mi; her çağrıda sistemden yeniden okunur. */
    public static boolean granted(Context c, int p) {
        switch (p) {
            case ADMIN: return c.getSystemService(DevicePolicyManager.class).isAdminActive(new ComponentName(c, AdminReceiver.class));
            case OVERLAY: return Settings.canDrawOverlays(c);
            case BATTERY: return c.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName());
            case DND: return c.getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted();
            case WRITE_SETTINGS: return Settings.System.canWrite(c);
            case ACCESSIBILITY: return ClickService.instance != null;
            default: return c.getSystemService(NotificationManager.class).areNotificationsEnabled();
        }
    }

    /** Verilmemiş izinler; bit p = izin p. */
    public static int missing(Context c) {
        int m = 0;
        for (int p = 0; p < COUNT; p++) if (!granted(c, p)) m |= 1 << p;
        return m;
    }

    /** Kullanıcının Ayarlar → İzinler'de henüz görmediği eksik izin var mı (dişlideki nokta için).
     *  Sonradan verilen izin "görüldü"den düşer: tekrar kapanırsa nokta yeniden çıkar. */
    public static boolean unseen(Context c) {
        int miss = missing(c), seen = Auto.prefs(c).getInt("permsSeen", 0) & miss;
        Auto.prefs(c).edit().putInt("permsSeen", seen).apply();
        return (miss & ~seen) != 0;
    }

    /** Şu anki eksik izinleri "görüldü" sayar; ayarlar paneli açılınca çağrılır, dişlideki nokta kalkar. */
    public static void markSeen(Context c) { Auto.prefs(c).edit().putInt("permsSeen", missing(c)).apply(); }

    /** Adımın çalışması için gereken izin; gerekmiyorsa -1. */
    public static int forStep(String step) {
        switch (step.split(":", 2)[0]) {
            case "SCREEN_OFF": return ADMIN;
            case "SCREEN_ON": case "OPEN": case "URL": return OVERLAY; // arka plandan Activity başlatma
            case "RINGER": case "VOLUME": case "DND_ON": case "DND_OFF": return DND;
            case "BRIGHTNESS": case "TIMEOUT": return WRITE_SETTINGS;
            case "CLOSE": case "CLOSE_ALL": return ACCESSIBILITY;
            case "NOTIFY": return NOTIFICATIONS;
            default: return -1;
        }
    }

    /** p iznini vermek için açılacak sistem ayar ekranının Intent'i. */
    public static Intent request(Context c, int p) {
        Uri pkg = Uri.parse("package:" + c.getPackageName());
        switch (p) {
            case ADMIN: return new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, new ComponentName(c, AdminReceiver.class))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, c.getResources().getStringArray(R.array.perm_names)[ADMIN]);
            case OVERLAY: return new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg);
            case BATTERY: return new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg);
            case DND: return new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            case WRITE_SETTINGS: return new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkg);
            case ACCESSIBILITY: return new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            default: return new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
        }
    }

    /** İzin eksikse neden gerektiğini söyleyip ister; verilmişse bir şey yapmaz. */
    public static void ask(Activity a, int p) {
        if (p < 0 || granted(a, p)) return;
        String name = a.getResources().getStringArray(R.array.perm_names)[p];
        String msg = a.getString(R.string.perm_needed_msg, name);
        if (p == ACCESSIBILITY) msg += "\n\n" + a.getString(R.string.perm_access_hint);
        new AlertDialog.Builder(a).setTitle(R.string.perm_needed).setMessage(msg)
                .setPositiveButton(R.string.grant, (d, w) -> open(a, p))
                .setNegativeButton(R.string.later, null).show();
    }

    /** İznin ayar ekranını açar; cihazda o ekran yoksa uygulamanın bilgi sayfasına düşer. */
    public static void open(Activity a, int p) {
        try { a.startActivity(request(a, p)); }
        catch (ActivityNotFoundException e) { a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()))); }
    }
}
