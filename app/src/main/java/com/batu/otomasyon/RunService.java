package com.batu.otomasyon;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;
import org.json.*;
public class RunService extends Service {
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(AppPrefs.wrap(base)); } // bildirim dili
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("run", getString(R.string.notif_running), NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "run").setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setContentTitle(getString(R.string.notif_running)).build());
        int id = intent == null ? -1 : intent.getIntExtra("id", -1);
        String given = intent == null ? null : intent.getStringExtra("steps"); // düzenleme ekranından: kaydedilmemiş adımlar
        new Thread(() -> {
            try {
                if (given != null) Auto.run(this, new JSONArray(given));
                else { JSONObject a = Auto.find(this, id); if (a != null) Auto.run(this, a.getJSONArray("steps")); }
            } catch (Exception e) {
                Log.e("AndroCuts", "çalıştırma hatası", e);
            } finally {
                Auto.scheduleAll(this); // bir sonraki gün için yeniden kur
                stopSelf(startId);
            }
        }).start();
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
