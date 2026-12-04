package com.batu.otomasyon;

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

/** Her adım türünün (Auto.step) gerçekten ilgili Android çağrısını yaptığını doğrular. */
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(qualifiers = "tr") // metin beklentileri Türkçe; diğer diller LocaleTest'te
public class StepsTest {
    Application app;

    @Before public void setUp() { app = RuntimeEnvironment.getApplication(); ClickService.instance = null; }
    @After public void tearDown() { ClickService.instance = null; }

    @Test public void wifiOnOff() throws Exception {
        WifiManager wm = app.getSystemService(WifiManager.class);
        Auto.step(app, "WIFI_OFF");
        assertFalse(wm.isWifiEnabled());
        Auto.step(app, "WIFI_ON");
        assertTrue(wm.isWifiEnabled());
    }

    @Test public void screenOnStartsWakeActivityWithWakeLock() throws Exception {
        Auto.step(app, "SCREEN_ON");
        Intent i = shadowOf(app).getNextStartedActivity();
        assertEquals(WakeActivity.class.getName(), i.getComponent().getClassName());
        assertNotNull(org.robolectric.shadows.ShadowPowerManager.getLatestWakeLock());
    }

    @Test public void screenOffLocksDevice() throws Exception {
        DevicePolicyManager dpm = app.getSystemService(DevicePolicyManager.class);
        shadowOf(dpm).setActiveAdmin(new ComponentName(app, AdminReceiver.class));
        android.app.KeyguardManager km = app.getSystemService(android.app.KeyguardManager.class);
        assertFalse(km.isKeyguardLocked());
        Auto.step(app, "SCREEN_OFF");
        assertTrue(km.isKeyguardLocked()); // Robolectric lockNow kilidi işaretler
    }

    @Test public void openLaunchesApp() throws Exception {
        installLauncherApp("com.ornek", "Örnek");
        Auto.step(app, "OPEN:com.ornek");
        assertEquals("com.ornek", shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
    }

    @Test public void openMissingAppDoesNothing() throws Exception {
        Auto.step(app, "OPEN:yok.boyle.uygulama");
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void closeWithoutAccessibilityGoesHome() throws Exception {
        Auto.step(app, "CLOSE:com.ornek");
        Intent i = shadowOf(app).getNextStartedActivity();
        assertEquals(Intent.ACTION_MAIN, i.getAction());
        assertTrue(i.hasCategory(Intent.CATEGORY_HOME));
    }

    @Test public void closeWithAccessibilityOpensAppSettings() throws Exception {
        ClickService cs = Robolectric.setupService(ClickService.class);
        ClickService.instance = cs;
        Auto.step(app, "CLOSE:com.ornek"); // düğme bulunamaz, zaman aşımıyla döner
        Intent i = shadowOf(cs).getNextStartedActivity();
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, i.getAction());
        assertEquals("package:com.ornek", i.getDataString());
    }

    @Test public void waitSleeps() throws Exception {
        long t = System.currentTimeMillis();
        Auto.step(app, "WAIT:1");
        assertTrue(System.currentTimeMillis() - t >= 1000);
    }

    @Test public void unknownStepIgnored() throws Exception {
        Auto.step(app, "BILINMEYEN");
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void runContinuesAfterFailingStep() throws Exception {
        app.getSystemService(WifiManager.class).setWifiEnabled(false);
        Auto.run(app, new JSONArray().put("WAIT:sayı-değil").put("WIFI_ON"));
        assertTrue(app.getSystemService(WifiManager.class).isWifiEnabled());
    }

    @Test public void labels() {
        installLauncherApp("com.ornek", "Örnek");
        assertEquals("Wi-Fi aç", Auto.label(app, "WIFI_ON"));
        assertEquals("Wi-Fi kapat", Auto.label(app, "WIFI_OFF"));
        assertEquals("Ekranı aç", Auto.label(app, "SCREEN_ON"));
        assertEquals("Ekranı kapat", Auto.label(app, "SCREEN_OFF"));
        assertEquals("Örnek aç", Auto.label(app, "OPEN:com.ornek"));
        assertEquals("Örnek kapat", Auto.label(app, "CLOSE:com.ornek"));
        assertEquals("yok.boyle kapat", Auto.label(app, "CLOSE:yok.boyle")); // kurulu değilse paket adı
        assertEquals("5 sn bekle", Auto.label(app, "WAIT:5"));
        assertEquals("XYZ", Auto.label(app, "XYZ"));
        assertEquals("Wi-Fi aç → 5 sn bekle", Auto.steps(app, new JSONArray().put("WIFI_ON").put("WAIT:5")));
        assertEquals("(adım yok)", Auto.steps(app, new JSONArray()));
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
