// RunService.java — Kestirmenin adımlarını çalıştıran ön plan servisi. Alarm, kısayol, kutucuk ya da
// düzenleme ekranındaki ▶ tarafından başlatılır; bitince son çalışmayı kaydeder ve alarmları yeniden kurar.
package com.batu.androcuts;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;
import org.json.*;
/** Adımlar uzun sürebildiği (bekle, ekran açma) için ön plan servisi olarak ayrı iş parçacığında çalışır. */
public class RunService extends Service {
    // Servis bağlamına da seçili dil uygulanır
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(AppPrefs.wrap(base)); } // bildirim dili
    /** Gelen Intent'e göre çalıştırır: "steps" varsa o adımlar (kaydedilmemiş olabilir), yoksa "id"li kayıtlı kestirme. */
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("run", getString(R.string.notif_running), NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "run").setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(getString(R.string.notif_running)).build());
        int id = intent == null ? -1 : intent.getIntExtra("id", -1);
        String given = intent == null ? null : intent.getStringExtra("steps"); // düzenleme ekranından: kaydedilmemiş adımlar
        String givenName = intent == null ? null : intent.getStringExtra("name");
        boolean givenNotify = intent != null && intent.getBooleanExtra("notify", false);
        new Thread(() -> {
            try {
                JSONObject a = given != null ? null : Auto.find(this, id);
                if (given != null) Steps.run(this, new JSONArray(given));
                else if (a != null) {
                    JSONArray failed = Steps.run(this, a.getJSONArray("steps"));
                    long now = System.currentTimeMillis();
                    Auto.update(this, id, x -> x.put("lastRun", now).put("failed", failed)); // kartta son çalışma
                }
                if (given != null ? givenNotify : a != null && a.optBoolean("notify")) notifyDone(given != null ? givenName : a.optString("name"));
            } catch (Exception e) {
                Log.e("AndroCuts", "çalıştırma hatası", e);
            } finally {
                Auto.scheduleAll(this); // bir sonraki gün için yeniden kur
                stopSelf(startId);
            }
        }).start();
        return START_NOT_STICKY;
    }
    /** Kestirme bitince "Kestirme çalıştı" bildirimi (kestirmede seçiliyse). */
    private void notifyDone(String name) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("done", getString(R.string.notif_channel_done), NotificationManager.IMPORTANCE_DEFAULT));
        nm.notify((int) System.currentTimeMillis(), new Notification.Builder(this, "done").setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(getString(R.string.notif_done_title)).setContentText(getString(R.string.notif_done_text, name))
                .setAutoCancel(true).build());
    }

    /** Bağlanmalı kullanım yok. */
    @Override public IBinder onBind(Intent i) { return null; }
}
