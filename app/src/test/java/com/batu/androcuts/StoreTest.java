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

    @Test public void firstInstallHasNoShortcuts() {
        Auto.prefs(app).edit().clear().commit();
        assertEquals(0, Auto.load(app).length());
    }

    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        am = app.getSystemService(AlarmManager.class);
        seed(app, "Mesai başı", "Mesai sonu");
    }

    @Test public void addGivesNextId() {
        Auto.load(app);
        Auto.add(app, Auto.make(0, "Yeni", 7, 30, 1, "WIFI_ON"));
        JSONObject o = Auto.find(app, 3);
        assertNotNull(o);
        assertEquals("Yeni", o.optString("name"));
        assertTrue(o.optBoolean("enabled"));
    }

    @Test public void addToEmptyListStartsAtOne() {
        Auto.save(app, new JSONArray());
        Auto.add(app, Auto.make(0, "İlk", 7, 0, 1));
        assertNotNull(Auto.find(app, 1));
    }

    @Test public void toggleEnabled() {
        Auto.load(app);
        Auto.update(app, 1, x -> x.put("enabled", false));
        assertFalse(Auto.find(app, 1).optBoolean("enabled"));
        assertTrue(Auto.find(app, 2).optBoolean("enabled")); // diğeri etkilenmez
    }

    @Test public void editKeepsIdAndOrder() {
        Auto.load(app);
        Auto.update(app, 1, x -> Auto.make(1, "Değişti", 8, 15, 0b1111111, "SCREEN_ON"));
        JSONArray a = Auto.load(app);
        assertEquals("Değişti", a.optJSONObject(0).optString("name"));
        assertEquals(8, a.optJSONObject(0).optInt("h"));
    }

    @Test public void deleteRemovesAndCancelsAlarm() {
        Auto.scheduleAll(app);
        assertEquals(2, shadowOf(am).getScheduledAlarms().size());
        Auto.update(app, 1, x -> null);
        assertNull(Auto.find(app, 1));
        assertEquals(1, Auto.load(app).length());
        assertEquals(1, shadowOf(am).getScheduledAlarms().size());
    }

    @Test public void scheduleSkipsDisabledAndNoDays() {
        JSONArray a = new JSONArray();
        a.put(Auto.make(1, "açık", 9, 0, 0b1111111));
        a.put(Auto.make(2, "kapalı", 9, 0, 0b1111111));
        a.put(Auto.make(3, "günsüz", 9, 0, 0));
        Auto.save(app, a);
        Auto.update(app, 2, x -> x.put("enabled", false));
        assertEquals(1, shadowOf(am).getScheduledAlarms().size());
    }

    @Test public void bootReschedules() {
        new BootReceiver().onReceive(app, new android.content.Intent(android.content.Intent.ACTION_BOOT_COMPLETED));
        assertEquals(2, shadowOf(am).getScheduledAlarms().size());
    }
}
