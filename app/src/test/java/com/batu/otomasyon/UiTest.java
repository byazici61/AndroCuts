package com.batu.otomasyon;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import com.batu.otomasyon.ui.component.ShortcutCard;
import java.util.*;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.*;

/** Kullanıcının ekranda yapabildiği her eylem: listele, çalıştır, aç/kapa, sil, ekle, düzenle, sırala, geri. */
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(qualifiers = "tr") // metin beklentileri Türkçe; diğer diller LocaleTest'te
public class UiTest {
    ActivityController<MainActivity> ctl;
    MainActivity act;

    @Before public void setUp() {
        ClickService.instance = null;
        ctl = Robolectric.buildActivity(MainActivity.class).setup();
        act = ctl.get();
    }
    @After public void tearDown() { ClickService.instance = null; }

    // --- Ana sayfa ---

    @Test public void homeListsShortcuts() {
        assertEquals(2, all(page(), ShortcutCard.class).size());
        assertNotNull(byText(page(), "Mesai başı · Hafta içi"));
    }

    @Test public void runButtonStartsService() {
        click(byDesc(page(), "Şimdi çalıştır"));
        android.content.Intent i = shadowOf(act).getNextStartedService();
        assertEquals(RunService.class.getName(), i.getComponent().getClassName());
        assertEquals(1, i.getIntExtra("id", -1));
    }

    @Test public void switchDisablesShortcut() {
        click(all(page(), Switch.class).get(0));
        assertFalse(Auto.find(act, 1).optBoolean("enabled"));
        assertFalse(all(page(), Switch.class).get(0).isChecked()); // liste tazelendi
    }

    @Test public void longPressDeletesAfterConfirm() {
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        click(d.getButton(DialogInterface.BUTTON_NEGATIVE)); // vazgeç: silinmez
        assertEquals(2, Auto.load(act).length());
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        click(ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE));
        assertNull(Auto.find(act, 1));
        assertEquals(1, all(page(), ShortcutCard.class).size());
    }

    @Test public void permissionBannerShowsMissingAndHidesWhenAllGranted() {
        TextView banner = byText(page(), null, "Ekran kapatma izni yok");
        assertEquals(View.VISIBLE, banner.getVisibility());

        act.getSystemService(DevicePolicyManager.class);
        shadowOf(act.getSystemService(DevicePolicyManager.class)).setActiveAdmin(new ComponentName(act, AdminReceiver.class));
        ShadowSettings.setCanDrawOverlays(true);
        shadowOf(act.getSystemService(android.os.PowerManager.class)).setIgnoringBatteryOptimizations(act.getPackageName(), true);
        ClickService.instance = Robolectric.setupService(ClickService.class);
        ctl.pause().resume();
        assertEquals(View.GONE, banner.getVisibility());
    }

    // --- Ekleme / düzenleme sayfası ---

    @Test public void fabAddsNewShortcutWithDefaults() {
        click(byDesc(page(), "Yeni kestirme"));
        assertNotNull(byText(page(), "Yeni kestirme"));
        click(byText(page(), "Kaydet"));
        assertEquals(3, all(page(), ShortcutCard.class).size()); // listeye döndü
        JSONObject o = Auto.find(act, 3);
        assertEquals("Kestirme", o.optString("name")); // boş isim → varsayılan
        assertEquals(9, o.optInt("h"));
        assertEquals(0b0011111, o.optInt("days"));
        assertEquals(0, o.optJSONArray("steps").length());
    }

    @Test public void editRenameTimeDaysReorderDeleteAndSave() throws Exception {
        click(all(page(), ShortcutCard.class).get(0));
        assertNotNull(byText(page(), "Kestirmeyi düzenle"));

        all(page(), EditText.class).get(0).setText("Sabah");

        click(byText(page(), "Değiştirmek için dokun").getParent());
        TimePickerDialog tp = (TimePickerDialog) ShadowDialog.getLatestDialog();
        tp.updateTime(7, 45);
        click(tp.getButton(DialogInterface.BUTTON_POSITIVE));
        assertNotNull(byText(page(), "07:45"));

        click(byText(page(), "Cmt"));
        assertNotNull(byText(page(), "Pzt Sal Çar Per Cum Cmt"));

        // [Wi-Fi aç, Ekranı aç, Teams aç] → Ekranı aç'ı aşağı taşı → [Wi-Fi, Teams, Ekran]
        View screenRow = (View) byText(page(), "Ekranı aç").getParent();
        assertTrue(screenRow.performAccessibilityAction(R.id.step_down, null));
        click(byDesc(page(), "Adımı sil: Wi-Fi aç")); // → [Teams, Ekran]

        click(byText(page(), "Kaydet"));
        JSONObject o = Auto.find(act, 1);
        assertEquals("Sabah", o.optString("name"));
        assertEquals(7, o.optInt("h"));
        assertEquals(45, o.optInt("m"));
        assertEquals(0b0111111, o.optInt("days"));
        assertTrue(o.optBoolean("enabled")); // açık/kapalı durumu korunur
        assertEquals(new JSONArray().put("OPEN:com.microsoft.teams").put("SCREEN_ON").toString(), o.optJSONArray("steps").toString());
    }

    @Test public void moveUpAndEdgesHaveNoInvalidMoves() {
        click(all(page(), ShortcutCard.class).get(0));
        View first = (View) byText(page(), "Wi-Fi aç").getParent();
        assertFalse(first.performAccessibilityAction(R.id.step_up, null)); // en üstte yukarı yok
        View screen = (View) byText(page(), "Ekranı aç").getParent();
        assertTrue(screen.performAccessibilityAction(R.id.step_up, null));
        click(byText(page(), "Kaydet"));
        assertEquals("SCREEN_ON", Auto.find(act, 1).optJSONArray("steps").optString(0));
    }

    @Test public void backDiscardsChanges() {
        click(all(page(), ShortcutCard.class).get(0));
        all(page(), EditText.class).get(0).setText("Kaydedilmeyecek");
        click(byDesc(page(), "Vazgeç"));
        assertEquals("Mesai başı", Auto.find(act, 1).optString("name"));
        assertEquals(2, all(page(), ShortcutCard.class).size());

        click(all(page(), ShortcutCard.class).get(0));
        act.onBackPressed(); // telefonun geri tuşu da aynı
        assertEquals(2, all(page(), ShortcutCard.class).size());
    }

    @Test public void stepPickerAddsEveryStepType() {
        StepsTest.installLauncherApp("com.ornek", "Örnek");
        click(byDesc(page(), "Yeni kestirme"));
        assertNotNull(byText(page(), "Henüz adım yok. Aşağıdan ekle."));
        String[] simple = {"Wi-Fi aç", "Wi-Fi kapat", "Ekranı aç", "Ekranı kapat"};
        for (int i = 0; i < simple.length; i++) { pickStep(i); assertNotNull(byText(page(), simple[i])); }

        pickStep(4); // Uygulama aç → uygulama listesi
        pickItem("Örnek");
        assertNotNull(byText(page(), "Örnek aç"));
        pickStep(5); // Uygulama kapat
        pickItem("Örnek");
        assertNotNull(byText(page(), "Örnek kapat"));

        pickStep(6); // Bekle → saniye sor
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        all(d.getWindow().getDecorView(), EditText.class).get(0).setText("5");
        click(d.getButton(DialogInterface.BUTTON_POSITIVE));
        assertNotNull(byText(page(), "5 sn bekle"));

        click(byText(page(), "Kaydet"));
        assertEquals(new JSONArray().put("WIFI_ON").put("WIFI_OFF").put("SCREEN_ON").put("SCREEN_OFF")
                .put("OPEN:com.ornek").put("CLOSE:com.ornek").put("WAIT:5").toString(),
                Auto.find(act, 3).optJSONArray("steps").toString());
    }

    @Test public void waitWithEmptySecondsAddsNothing() {
        click(byDesc(page(), "Yeni kestirme"));
        pickStep(6);
        click(ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE));
        assertNotNull(byText(page(), "Henüz adım yok. Aşağıdan ekle."));
    }

    // --- yardımcılar ---

    void pickStep(int index) {
        click(byText(page(), "+ Adım ekle"));
        shadowOf(ShadowAlertDialog.getLatestAlertDialog()).clickOnItem(index);
        idle();
    }

    void pickItem(String label) {
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        CharSequence[] items = shadowOf(d).getItems();
        shadowOf(d).clickOnItem(Arrays.asList(items).indexOf(label));
        idle();
    }

    View page() { return ((ViewGroup) act.findViewById(android.R.id.content)).getChildAt(0); }

    static void idle() { shadowOf(Looper.getMainLooper()).idle(); }

    static void click(Object v) {
        assertNotNull(v);
        ((View) v).performClick();
        idle();
    }

    static TextView byText(View root, String exact) { return byText(root, exact, null); }

    /** exact verilirse tam eşleşen, yoksa contains içeren ilk TextView. */
    static TextView byText(View root, String exact, String contains) {
        for (TextView t : all(root, TextView.class)) {
            String s = t.getText().toString();
            if (exact != null ? s.equals(exact) : s.contains(contains)) return t;
        }
        return null;
    }

    static View byDesc(View root, String desc) {
        for (View v : all(root, View.class)) if (desc.contentEquals(String.valueOf(v.getContentDescription()))) return v;
        return null;
    }

    static <T> List<T> all(View root, Class<T> type) {
        List<T> out = new ArrayList<>();
        Deque<View> q = new ArrayDeque<>(List.of(root));
        while (!q.isEmpty()) {
            View v = q.poll();
            if (type.isInstance(v)) out.add(type.cast(v));
            if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) q.add(((ViewGroup) v).getChildAt(i));
        }
        return out;
    }
}
