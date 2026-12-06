// StoreTest.java — Veri testleri: kestirme ekleme, düzenleme, açma/kapama, silme, alarm kurma, atlama,
// yedek dışa/içe aktarma, ana ekran kısayolu ve son çalışma metni.
package com.batu.androcuts;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlarmManager;
import android.app.Application;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;

/** Kestirme verisi üzerindeki işlemler: ilk kurulum, ekleme, düzenleme, açma/kapama, silme, zamanlama. */
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(qualifiers = "tr") // metin beklentileri Türkçe; diğer diller LocaleTest'te
public class StoreTest {
    Application app;
    AlarmManager am;

    /** Testlerin ortak örnek verisi: uygulama artık hazır kestirmeyle gelmiyor. */
    static void seed(android.content.Context c, String start, String end) {
        Auto.save(c, new JSONArray()
                .put(Auto.make(1, start, 9, 0, 0b0011111, "WIFI_ON", "SCREEN_ON", "OPEN:com.microsoft.teams"))
                .put(Auto.make(2, end, 18, 0, 0b0011111, "CLOSE:com.microsoft.teams", "WIFI_OFF", "SCREEN_OFF")));
    }

    /** İlk kurulumda liste boş gelir. */
    @Test public void firstInstallHasNoShortcuts() {
        Auto.prefs(app).edit().clear().commit();
        assertEquals(0, Auto.load(app).length());
    }

    /** Her testte iki örnek kestirmeyle (09:00 ve 18:00, hafta içi) başlar. */
    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        am = app.getSystemService(AlarmManager.class);
        seed(app, "Mesai başı", "Mesai sonu");
    }

    /** Eklenen kestirme en büyük id'nin bir fazlasını alır ve etkin başlar. */
    @Test public void addGivesNextId() {
        Auto.load(app);
        Auto.add(app, Auto.make(0, "Yeni", 7, 30, 1, "WIFI_ON"));
        JSONObject o = Auto.find(app, 3);
        assertNotNull(o);
        assertEquals("Yeni", o.optString("name"));
        assertTrue(o.optBoolean("enabled"));
    }

    /** Boş listeye eklenen ilk kestirmenin id'si 1. */
    @Test public void addToEmptyListStartsAtOne() {
        Auto.save(app, new JSONArray());
        Auto.add(app, Auto.make(0, "İlk", 7, 0, 1));
        assertNotNull(Auto.find(app, 1));
    }

    /** Aç/kapa yalnız o kestirmeyi etkiler. */
    @Test public void toggleEnabled() {
        Auto.load(app);
        Auto.update(app, 1, x -> x.put("enabled", false));
        assertFalse(Auto.find(app, 1).optBoolean("enabled"));
        assertTrue(Auto.find(app, 2).optBoolean("enabled")); // diğeri etkilenmez
    }

    /** Düzenleme id'yi ve listedeki sırayı korur. */
    @Test public void editKeepsIdAndOrder() {
        Auto.load(app);
        Auto.update(app, 1, x -> Auto.make(1, "Değişti", 8, 15, 0b1111111, "SCREEN_ON"));
        JSONArray a = Auto.load(app);
        assertEquals("Değişti", a.optJSONObject(0).optString("name"));
        assertEquals(8, a.optJSONObject(0).optInt("h"));
    }

    /** Silme kestirmeyi kaldırır ve alarmını iptal eder. */
    @Test public void deleteRemovesAndCancelsAlarm() {
        Auto.scheduleAll(app);
        assertEquals(2, shadowOf(am).getScheduledAlarms().size());
        Auto.update(app, 1, x -> null);
        assertNull(Auto.find(app, 1));
        assertEquals(1, Auto.load(app).length());
        assertEquals(1, shadowOf(am).getScheduledAlarms().size());
    }

    /** Kapalı ya da günü seçilmemiş kestirmeye alarm kurulmaz. */
    @Test public void scheduleSkipsDisabledAndNoDays() {
        JSONArray a = new JSONArray();
        a.put(Auto.make(1, "açık", 9, 0, 0b1111111));
        a.put(Auto.make(2, "kapalı", 9, 0, 0b1111111));
        a.put(Auto.make(3, "günsüz", 9, 0, 0));
        Auto.save(app, a);
        Auto.update(app, 2, x -> x.put("enabled", false));
        assertEquals(1, shadowOf(am).getScheduledAlarms().size());
    }

    /** Bir sonrakini atla işaretlenir ve geri alınabilir; diğer kestirmeleri etkilemez. */
    @Test public void skipNextAndUndo() {
        Auto.skipNext(app, 1, true);
        assertTrue(Auto.skipping(Auto.find(app, 1)));
        assertFalse(Auto.skipping(Auto.find(app, 2)));
        Auto.skipNext(app, 1, false);
        assertFalse(Auto.skipping(Auto.find(app, 1)));
    }

    /** Yedek içe aktarılınca kestirmeler yeni id'lerle eklenir, mevcutlar silinmez. */
    @Test public void exportImportAddsCopiesWithNewIds() throws Exception {
        String backup = Auto.export(app);
        assertEquals(2, Auto.importJson(app, backup));
        JSONArray a = Auto.load(app);
        assertEquals(4, a.length()); // mevcutlar silinmez
        assertEquals("Mesai başı", Auto.find(app, 3).optString("name"));
        assertEquals(Auto.find(app, 1).optJSONArray("steps").toString(), Auto.find(app, 3).optJSONArray("steps").toString());
    }

    /** Bozuk yedek reddedilir ve hiçbir kestirme eklenmez. */
    @Test public void importRejectsBadFileWithoutChanges() {
        for (String bad : new String[]{"merhaba", "{}", "[{\"name\":\"x\"}]",
                "[{\"name\":\"ok\",\"h\":9,\"m\":0,\"days\":1,\"steps\":[]},{\"name\":\"x\",\"h\":25,\"m\":0,\"days\":1,\"steps\":[]}]"}) {
            try { Auto.importJson(app, bad); fail("kabul edildi: " + bad); } catch (JSONException expected) {}
            assertEquals("hiçbiri eklenmez: " + bad, 2, Auto.load(app).length());
        }
    }

    /** Silinen kestirmenin ana ekran kısayolu devre dışı bırakılır. */
    @Test public void deleteDisablesPinnedShortcut() throws Exception {
        android.content.pm.ShortcutManager sm = app.getSystemService(android.content.pm.ShortcutManager.class);
        shadowOf(sm).setIsRequestPinShortcutSupported(true);
        assertTrue(Auto.pin(app, Auto.find(app, 1)));
        assertEquals("cut-1", sm.getPinnedShortcuts().get(0).getId());
        Auto.update(app, 1, x -> null);
        // Robolectric devre dışı kısayolu getPinnedShortcuts'ta da döndürüyor; ayrı tuttuğu listeye bakılır
        java.lang.reflect.Field f = org.robolectric.shadows.ShadowShortcutManager.class.getDeclaredField("disabledPinnedShortcuts");
        f.setAccessible(true);
        assertTrue("silinen kestirmenin kısayolu devre dışı", ((java.util.Map<?, ?>) f.get(null)).containsKey("cut-1"));
    }

    /** Son çalışma metni: hiç çalışmadıysa yok, başarısız adım varsa adlarıyla. */
    @Test public void lastRunText() throws Exception {
        assertNull(Auto.lastRun(app, Auto.find(app, 1)));
        JSONObject o = Auto.find(app, 1).put("lastRun", 1).put("failed", new JSONArray());
        assertTrue(Auto.lastRun(app, o).startsWith("Son çalışma: "));
        o.put("failed", new JSONArray().put("WIFI_ON"));
        assertTrue(Auto.lastRun(app, o).endsWith(" · başarısız: Wi-Fi aç"));
    }

    /** Telefon açılınca alarmlar yeniden kurulur. */
    @Test public void bootReschedules() {
        new BootReceiver().onReceive(app, new android.content.Intent(android.content.Intent.ACTION_BOOT_COMPLETED));
        assertEquals(2, shadowOf(am).getScheduledAlarms().size());
    }
}
