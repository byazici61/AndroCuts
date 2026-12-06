// StepsTest.java — Adım testleri: her adım türünün telefonda doğru sistem çağrısını yapması, adım metinleri,
// RunService/RunActivity'nin adımları çalıştırması ve son çalışmayı kaydetmesi.
package com.batu.androcuts;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.*;
import android.net.wifi.WifiManager;
import org.json.JSONArray;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;

/** Her adım türünün (Steps.step) gerçekten ilgili Android çağrısını yaptığını doğrular. */
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(qualifiers = "tr") // metin beklentileri Türkçe; diğer diller LocaleTest'te
public class StepsTest {
    Application app;

    /** Her testte uygulama bağlamı ve temiz erişilebilirlik durumu. */
    @Before public void setUp() { app = RuntimeEnvironment.getApplication(); ClickService.instance = null; }
    /** Testin kurduğu sahte erişilebilirlik servisini bırakır. */
    @After public void tearDown() { ClickService.instance = null; }

    /** Wi-Fi aç/kapat adımları Wi-Fi'yi değiştirir. */
    @Test public void wifiOnOff() throws Exception {
        WifiManager wm = app.getSystemService(WifiManager.class);
        Steps.step(app, "WIFI_OFF");
        assertFalse(wm.isWifiEnabled());
        Steps.step(app, "WIFI_ON");
        assertTrue(wm.isWifiEnabled());
    }

    /** Ekranı aç, wake lock alır ve WakeActivity'yi başlatır. */
    @Test public void screenOnStartsWakeActivityWithWakeLock() throws Exception {
        Steps.step(app, "SCREEN_ON");
        Intent i = shadowOf(app).getNextStartedActivity();
        assertEquals(WakeActivity.class.getName(), i.getComponent().getClassName());
        assertNotNull(org.robolectric.shadows.ShadowPowerManager.getLatestWakeLock());
    }

    /** Ekranı kapat, cihaz yöneticisiyle kilitler. */
    @Test public void screenOffLocksDevice() throws Exception {
        DevicePolicyManager dpm = app.getSystemService(DevicePolicyManager.class);
        shadowOf(dpm).setActiveAdmin(new ComponentName(app, AdminReceiver.class));
        android.app.KeyguardManager km = app.getSystemService(android.app.KeyguardManager.class);
        assertFalse(km.isKeyguardLocked());
        Steps.step(app, "SCREEN_OFF");
        assertTrue(km.isKeyguardLocked()); // Robolectric lockNow kilidi işaretler
    }

    /** Uygulama aç, paketin başlatıcı Activity'sini açar. */
    @Test public void openLaunchesApp() throws Exception {
        installLauncherApp("com.ornek", "Örnek");
        Steps.step(app, "OPEN:com.ornek");
        assertEquals("com.ornek", shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
    }

    /** Kaldırılmış uygulamayı açmak hiçbir şey yapmaz, çökmez. */
    @Test public void openMissingAppDoesNothing() throws Exception {
        Steps.step(app, "OPEN:yok.boyle.uygulama");
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    /** Erişilebilirlik yokken uygulama kapat, ana ekrana gidip arka plan işlemini öldürür. */
    @Test public void closeWithoutAccessibilityGoesHome() throws Exception {
        Steps.step(app, "CLOSE:com.ornek");
        Intent i = shadowOf(app).getNextStartedActivity();
        assertEquals(Intent.ACTION_MAIN, i.getAction());
        assertTrue(i.hasCategory(Intent.CATEGORY_HOME));
    }

    /** Erişilebilirlik varken uygulamanın Ayarlar sayfası açılır. */
    @Test public void closeWithAccessibilityOpensAppSettings() throws Exception {
        ClickService cs = Robolectric.setupService(ClickService.class);
        ClickService.instance = cs;
        Steps.step(app, "CLOSE:com.ornek"); // düğme bulunamaz, zaman aşımıyla döner
        Intent i = shadowOf(cs).getNextStartedActivity();
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, i.getAction());
        assertEquals("package:com.ornek", i.getDataString());
    }

    /** Tümünü kapat, son uygulamaları açar; buton yoksa yedek yola geçer. */
    @Test public void closeAllOpensRecentsAndFallsBackWhenNoButton() throws Exception {
        ClickService cs = Robolectric.setupService(ClickService.class);
        ClickService.instance = cs;
        installLauncherApp("com.ornek", "Örnek");
        Steps.step(app, "CLOSE_ALL"); // test ortamında son uygulamalar ekranı yok: buton bulunamaz, eve dönüp yedek yola geçer
        assertEquals(java.util.Arrays.asList(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS,
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME), shadowOf(cs).getGlobalActionsPerformed());
    }

    /** Erişilebilirlik yokken tümünü kapat çökmez. */
    @Test public void closeAllWithoutAccessibilityDoesNotCrash() throws Exception {
        installLauncherApp("com.ornek", "Örnek");
        Steps.step(app, "CLOSE_ALL"); // yalnızca arka plan işlemlerini öldürür
        assertNull(shadowOf(app).getNextStartedActivity());
        assertEquals("Tüm uygulamaları kapat", Steps.label(app, "CLOSE_ALL"));
    }

    /** Özel izin isteyen her adım Perms.forStep'te bir izne bağlı. */
    @Test public void everyStepWithSpecialNeedsMapsToAPermission() {
        assertEquals(Perms.ADMIN, Perms.forStep("SCREEN_OFF"));
        assertEquals(Perms.OVERLAY, Perms.forStep("OPEN:com.ornek"));
        assertEquals(Perms.DND, Perms.forStep("VOLUME:MEDIA:40"));
        assertEquals(Perms.WRITE_SETTINGS, Perms.forStep("BRIGHTNESS:50"));
        assertEquals(Perms.ACCESSIBILITY, Perms.forStep("CLOSE_ALL"));
        assertEquals(Perms.NOTIFICATIONS, Perms.forStep("NOTIFY:x"));
        assertEquals(-1, Perms.forStep("WIFI_ON"));
        assertEquals(Perms.COUNT, app.getResources().getStringArray(R.array.perm_names).length);
        for (int p = 0; p < Perms.COUNT; p++) assertNotNull(Perms.request(app, p).getAction());
    }

    /** Bekle adımı verilen saniye kadar bekler. */
    @Test public void waitSleeps() throws Exception {
        long t = System.currentTimeMillis();
        Steps.step(app, "WAIT:1");
        assertTrue(System.currentTimeMillis() - t >= 1000);
    }

    /** Bilinmeyen adım kodu sessizce atlanır. */
    @Test public void unknownStepIgnored() throws Exception {
        Steps.step(app, "BILINMEYEN");
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    /** Hata veren adımdan sonra sıradaki çalışır; başarısız adım günlüğe yazılır. */
    @Test public void runContinuesAfterFailingStep() throws Exception {
        app.getSystemService(WifiManager.class).setWifiEnabled(false);
        JSONArray failed = Steps.run(app, new JSONArray().put("WAIT:sayı-değil").put("WIFI_ON"));
        assertTrue(app.getSystemService(WifiManager.class).isWifiEnabled());
        assertEquals("başarısız adım günlüğe", "[\"WAIT:sayı-değil\"]", failed.toString());
    }

    /** Servis "steps" verilirse kayıtlı yerine onları çalıştırır (▶ ile kaydedilmemiş adımlar). */
    @Test public void runServiceRunsGivenStepsInsteadOfSaved() throws Exception {
        RunService s = org.robolectric.Robolectric.buildService(RunService.class).create().get();
        WifiManager wm = s.getSystemService(WifiManager.class); // servis kendi (dil/tema sarmalı) bağlamını kullanır
        wm.setWifiEnabled(true);
        s.onStartCommand(new android.content.Intent().putExtra("steps", "[\"WIFI_OFF\"]"), 0, 1);
        for (int i = 0; i < 50 && wm.isWifiEnabled(); i++) Thread.sleep(20); // servis ayrı iş parçacığında çalışır
        assertFalse(wm.isWifiEnabled());
    }

    /** Servis kayıtlı kestirmeyi çalıştırınca son çalışma zamanını ve başarısız adımları kaydeder. */
    @Test public void runServiceRecordsLastRun() throws Exception {
        Auto.save(app, new JSONArray().put(Auto.make(1, "Sabah", 9, 0, 1, "WAIT:bozuk")));
        RunService s = org.robolectric.Robolectric.buildService(RunService.class).create().get();
        s.onStartCommand(new android.content.Intent().putExtra("id", 1), 0, 1);
        for (int i = 0; i < 300 && Auto.find(app, 1).optLong("lastRun") == 0; i++) Thread.sleep(20);
        assertTrue(Auto.find(app, 1).optLong("lastRun") > 0);
        assertEquals("[\"WAIT:bozuk\"]", Auto.find(app, 1).optJSONArray("failed").toString());
    }

    /** Ana ekran kısayolu kestirmeyi başlatıp kapanır; silinmiş kestirmeyi çalıştırmaz. */
    @Test public void runActivityStartsSavedShortcutAndCloses() {
        Auto.save(app, new JSONArray().put(Auto.make(1, "Sabah", 9, 0, 1, "WIFI_ON")));
        RunActivity a = org.robolectric.Robolectric.buildActivity(RunActivity.class,
                new android.content.Intent(RunActivity.ACTION).putExtra("id", 1)).setup().get();
        android.content.Intent i = shadowOf(a).getNextStartedService();
        assertEquals(RunService.class.getName(), i.getComponent().getClassName());
        assertEquals(1, i.getIntExtra("id", -1));
        assertTrue(a.isFinishing());
        RunActivity gone = org.robolectric.Robolectric.buildActivity(RunActivity.class,
                new android.content.Intent(RunActivity.ACTION).putExtra("id", 9)).setup().get();
        assertNull("silinmiş kestirme çalışmaz", shadowOf(gone).getNextStartedService());
    }

    /** Yalnız "bitince bildirim göster" seçili kestirme bittiğinde bildirim gelir. */
    @Test public void runServiceNotifiesWhenShortcutAsksTo() throws Exception {
        Auto.save(app, new JSONArray()
                .put(Auto.make(1, "Sabah", 9, 0, 1, "VIBRATE:1").put("notify", true))
                .put(Auto.make(2, "Sessiz", 9, 0, 1, "VIBRATE:1")));
        RunService s = org.robolectric.Robolectric.buildService(RunService.class).create().get();
        android.app.NotificationManager nm = s.getSystemService(android.app.NotificationManager.class);
        s.onStartCommand(new android.content.Intent().putExtra("id", 2), 0, 1);
        Thread.sleep(4500);
        assertTrue("istemeyen kestirme bildirim göstermez", done(nm).isEmpty());
        s.onStartCommand(new android.content.Intent().putExtra("id", 1), 0, 2);
        for (int i = 0; i < 300 && done(nm).isEmpty(); i++) Thread.sleep(20);
        android.app.Notification n = done(nm).get(0);
        assertEquals("Kestirme çalıştı", n.extras.getString(android.app.Notification.EXTRA_TITLE));
        assertEquals("“Sabah” kestirmesi çalıştı.", n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT).toString());
    }

    /** Çalışıyor (ön plan) bildirimi hariç, "Kestirme çalıştı" bildirimleri. */
    static java.util.List<android.app.Notification> done(android.app.NotificationManager nm) {
        java.util.List<android.app.Notification> r = new java.util.ArrayList<>();
        for (android.app.Notification n : shadowOf(nm).getAllNotifications()) if ("done".equals(n.getChannelId())) r.add(n);
        return r;
    }

    /** Bluetooth aç/kapat adımları Bluetooth'u değiştirir. */
    @Test public void bluetoothOnOff() throws Exception {
        android.bluetooth.BluetoothAdapter bt = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
        Steps.step(app, "BT_ON");
        assertTrue(bt.isEnabled());
        Steps.step(app, "BT_OFF");
        assertFalse(bt.isEnabled());
    }

    /** Fener, flaşı olan kamerada açılıp kapanır. */
    @Test public void flashlightOnOffUsesCameraWithFlash() throws Exception {
        android.hardware.camera2.CameraManager cm = app.getSystemService(android.hardware.camera2.CameraManager.class);
        android.hardware.camera2.CameraCharacteristics noFlash = org.robolectric.shadows.ShadowCameraCharacteristics.newCameraCharacteristics();
        android.hardware.camera2.CameraCharacteristics flash = org.robolectric.shadows.ShadowCameraCharacteristics.newCameraCharacteristics();
        shadowOf(flash).set(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE, true);
        shadowOf(cm).addCamera("on", noFlash); // ön kamera: flaş yok
        shadowOf(cm).addCamera("arka", flash);
        Steps.step(app, "FLASH_ON");
        assertTrue(shadowOf(cm).getTorchMode("arka"));
        Steps.step(app, "FLASH_OFF");
        assertFalse(shadowOf(cm).getTorchMode("arka"));
    }

    /** Rahatsız Etmeyin açılınca öncelikli moda, kapanınca tümüne döner. */
    @Test public void doNotDisturbOnOff() throws Exception {
        android.app.NotificationManager nm = app.getSystemService(android.app.NotificationManager.class);
        shadowOf(nm).setNotificationPolicyAccessGranted(true);
        Steps.step(app, "DND_ON");
        assertEquals(android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.getCurrentInterruptionFilter());
        Steps.step(app, "DND_OFF");
        assertEquals(android.app.NotificationManager.INTERRUPTION_FILTER_ALL, nm.getCurrentInterruptionFilter());
    }

    /** Zil modu normal, titreşim ve sessize alınabilir. */
    @Test public void ringerModes() throws Exception {
        android.media.AudioManager am = app.getSystemService(android.media.AudioManager.class);
        Steps.step(app, "RINGER:SILENT");
        assertEquals(android.media.AudioManager.RINGER_MODE_SILENT, am.getRingerMode());
        Steps.step(app, "RINGER:VIBRATE");
        assertEquals(android.media.AudioManager.RINGER_MODE_VIBRATE, am.getRingerMode());
        Steps.step(app, "RINGER:NORMAL");
        assertEquals(android.media.AudioManager.RINGER_MODE_NORMAL, am.getRingerMode());
    }

    /** Ses seviyesi, en yüksek seviyenin yüzdesi olarak ayarlanır. */
    @Test public void volumeIsPercentOfMax() throws Exception {
        android.media.AudioManager am = app.getSystemService(android.media.AudioManager.class);
        int max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
        Steps.step(app, "VOLUME:MEDIA:50");
        assertEquals(Math.round(max * 0.5f), am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC));
        Steps.step(app, "VOLUME:ALARM:100");
        assertEquals(am.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM), am.getStreamVolume(android.media.AudioManager.STREAM_ALARM));
        Steps.step(app, "VOLUME:RING:0");
        assertEquals(0, am.getStreamVolume(android.media.AudioManager.STREAM_RING));
        Steps.step(app, "VOLUME:MEDIA:900"); // bozuk veri 100'e çekilir
        assertEquals(max, am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC));
    }

    /** Parlaklık (elle moda alınarak) ve ekran zaman aşımı ayarlanır. */
    @Test public void brightnessAndTimeout() throws Exception {
        android.content.ContentResolver cr = app.getContentResolver();
        Steps.step(app, "BRIGHTNESS:100");
        assertEquals(255, android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS));
        assertEquals(android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE));
        Steps.step(app, "BRIGHTNESS:0"); // 0 ekranı karartmasın diye en az 1
        assertEquals(1, android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS));
        Steps.step(app, "TIMEOUT:30");
        assertEquals(30000, android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_OFF_TIMEOUT));
    }

    /** Medya kontrolü doğru medya tuşuna basar. */
    @Test public void mediaKeys() throws Exception {
        android.media.AudioManager am = app.getSystemService(android.media.AudioManager.class);
        Steps.step(app, "MEDIA:PLAY_PAUSE");
        Steps.step(app, "MEDIA:NEXT");
        Steps.step(app, "MEDIA:PREVIOUS");
        java.util.List<android.view.KeyEvent> ev = shadowOf(am).getDispatchedMediaKeyEvents();
        assertEquals(6, ev.size()); // her tuş için bas + bırak
        assertEquals(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, ev.get(0).getKeyCode());
        assertEquals(android.view.KeyEvent.ACTION_UP, ev.get(1).getAction());
        assertEquals(android.view.KeyEvent.KEYCODE_MEDIA_NEXT, ev.get(2).getKeyCode());
        assertEquals(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS, ev.get(4).getKeyCode());
    }

    /** Bağlantı aç, adresi görüntüleme Intent'iyle açar. */
    @Test public void openLink() throws Exception {
        Steps.step(app, "URL:https://teams.microsoft.com/l/meetup");
        Intent i = shadowOf(app).getNextStartedActivity();
        assertEquals(Intent.ACTION_VIEW, i.getAction());
        assertEquals("https://teams.microsoft.com/l/meetup", i.getDataString());
    }

    /** Bildirim göster, verilen başlıkla bildirim çıkarır. */
    @Test public void showNotification() throws Exception {
        Steps.step(app, "NOTIFY:Mesai bitti: çıkış yap"); // metinde ':' olabilir
        java.util.List<android.app.Notification> all = shadowOf(app.getSystemService(android.app.NotificationManager.class)).getAllNotifications();
        assertEquals(1, all.size());
        assertEquals("Mesai bitti: çıkış yap", all.get(0).extras.getString(android.app.Notification.EXTRA_TITLE));
        assertEquals(R.drawable.ic_notify, all.get(0).getSmallIcon().getResId());
    }

    /** Titret, verilen süre kadar titretir. */
    @Test public void vibrate() throws Exception {
        android.os.Vibrator v = app.getSystemService(android.os.Vibrator.class);
        Steps.step(app, "VIBRATE:2");
        assertTrue(shadowOf(v).isVibrating());
        assertEquals(2000, shadowOf(v).getMilliseconds());
    }

    /** Her adım kodunun Türkçe ve İngilizce adı var. */
    @Test public void everyStepCodeHasLabelInBothLanguages() {
        // Parametresiz her kodun seçicide okunur bir adı olmalı; ham kod görünmemeli.
        String[] labels = app.getResources().getStringArray(R.array.step_types);
        assertEquals(Steps.STEP_CODES.length, labels.length);
        for (int i = 0; i < labels.length; i++) assertNotEquals(Steps.STEP_CODES[i], labels[i]);
    }

    /** Bozuk parametreli adım metni çökmeden ham metni gösterir. */
    @Test public void brokenParametersDoNotCrashLabels() {
        assertEquals("VOLUME:x", Steps.label(app, "VOLUME:x"));
        assertEquals("BRIGHTNESS:abc", Steps.label(app, "BRIGHTNESS:abc"));
    }

    /** Parametreli adımların ekranda görünen metinleri. */
    @Test public void labels() {
        installLauncherApp("com.ornek", "Örnek");
        assertEquals("Wi-Fi aç", Steps.label(app, "WIFI_ON"));
        assertEquals("Wi-Fi kapat", Steps.label(app, "WIFI_OFF"));
        assertEquals("Ekranı aç", Steps.label(app, "SCREEN_ON"));
        assertEquals("Ekranı kapat", Steps.label(app, "SCREEN_OFF"));
        assertEquals("Örnek aç", Steps.label(app, "OPEN:com.ornek"));
        assertEquals("Örnek kapat", Steps.label(app, "CLOSE:com.ornek"));
        assertEquals("yok.boyle kapat", Steps.label(app, "CLOSE:yok.boyle")); // kurulu değilse paket adı
        assertEquals("5 sn bekle", Steps.label(app, "WAIT:5"));
        assertEquals("Bluetooth aç", Steps.label(app, "BT_ON"));
        assertEquals("Feneri kapat", Steps.label(app, "FLASH_OFF"));
        assertEquals("Rahatsız Etmeyin aç", Steps.label(app, "DND_ON"));
        assertEquals("Zil modu: Titreşim", Steps.label(app, "RINGER:VIBRATE"));
        assertEquals("Alarm sesi %70", Steps.label(app, "VOLUME:ALARM:70"));
        assertEquals("Parlaklık %30", Steps.label(app, "BRIGHTNESS:30"));
        assertEquals("Ekran zaman aşımı 60 sn", Steps.label(app, "TIMEOUT:60"));
        assertEquals("Medya: Çal/Duraklat", Steps.label(app, "MEDIA:PLAY_PAUSE"));
        assertEquals("Bağlantı aç: https://a.b", Steps.label(app, "URL:https://a.b"));
        assertEquals("Bildirim: Merhaba", Steps.label(app, "NOTIFY:Merhaba"));
        assertEquals("3 sn titret", Steps.label(app, "VIBRATE:3"));
        assertEquals("XYZ", Steps.label(app, "XYZ"));
        assertEquals("Wi-Fi aç → 5 sn bekle", Steps.steps(app, new JSONArray().put("WIFI_ON").put("WAIT:5")));
        assertEquals("(adım yok)", Steps.steps(app, new JSONArray()));
    }

    /** Başlatıcıda görünen sahte bir uygulama kurar. */
    static void installLauncherApp(String pkg, String label) {
        Application app = RuntimeEnvironment.getApplication();
        PackageInfo pi = new PackageInfo();
        pi.packageName = pkg;
        pi.applicationInfo = new ApplicationInfo();
        pi.applicationInfo.packageName = pkg;
        pi.applicationInfo.nonLocalizedLabel = label;
        shadowOf(app.getPackageManager()).installPackage(pi);
        ComponentName main = new ComponentName(pkg, pkg + ".Main");
        shadowOf(app.getPackageManager()).addActivityIfNotPresent(main);
        IntentFilter f = new IntentFilter(Intent.ACTION_MAIN);
        f.addCategory(Intent.CATEGORY_LAUNCHER);
        shadowOf(app.getPackageManager()).addIntentFilterForActivity(main, f);
    }
}
