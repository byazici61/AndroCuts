// UiTest.java — Ekran testleri: kullanıcının yapabildiği her eylem (listeleme, çalıştırma, aç/kapa, kaydırıp silme,
// uzun basma menüsü, ekleme, düzenleme, saat/gün/tarih seçimi, adım seçici, sıralama, geri) ve sayfa geçişleri.
// Sondaki yardımcılar (click, byText, byDesc, all…) diğer test dosyalarında da kullanılır.
package com.batu.androcuts;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import com.batu.androcuts.ui.component.ShortcutCard;
import com.batu.androcuts.ui.component.SwipeToDelete;
import com.batu.androcuts.ui.dialog.StepPicker;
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

    /** Her testte iki örnek kestirme ve açılmış ana sayfa. */
    @Before public void setUp() {
        ClickService.instance = null;
        StoreTest.seed(RuntimeEnvironment.getApplication(), "Mesai başı", "Mesai sonu");
        ctl = Robolectric.buildActivity(MainActivity.class).setup();
        act = ctl.get();
    }
    /** Testin kurduğu sahte erişilebilirlik servisini bırakır. */
    @After public void tearDown() { ClickService.instance = null; }

    // --- Ana sayfa ---

    /** Liste boşken ortada ipucu görünür, kart olmaz. */
    @Test public void emptyHomeShowsHint() {
        assertNull(visible(byText(page(), "Henüz kestirme yok")));
        Auto.save(act, new JSONArray());
        ctl.pause().resume();
        assertNotNull(visible(byText(page(), "Henüz kestirme yok")));
        assertEquals(0, all(page(), ShortcutCard.class).size());
    }

    /** Görünür (ekranda gösterilen) ise kendisi, değilse null. */
    static View visible(View v) { return v != null && v.isShown() ? v : null; }

    /** Ana sayfa her kestirme için bir kart gösterir. */
    @Test public void homeListsShortcuts() {
        assertEquals(2, all(page(), ShortcutCard.class).size());
        assertNotNull(byText(page(), "Mesai başı · Hafta içi"));
    }

    /** Düzenleme başlığındaki ▶ ekrandaki (kaydedilmemiş) adımları çalıştırır. */
    @Test public void runButtonInEditHeaderRunsStepsOnScreen() {
        assertNull("ana ekran kartlarında çalıştır butonu yok", byDesc(page(), "Şimdi çalıştır"));
        click(all(page(), ShortcutCard.class).get(0));
        click(byDesc(page(), "Adımı sil: Wi-Fi aç")); // kaydetmeden
        click(byDesc(page(), "Şimdi çalıştır"));
        android.content.Intent i = shadowOf(act).getNextStartedService();
        assertEquals(RunService.class.getName(), i.getComponent().getClassName());
        JSONArray expected = Auto.find(act, 1).optJSONArray("steps");
        expected.remove(0); // kaydedilmemiş değişiklik de çalışır
        assertEquals(expected.toString(), i.getStringExtra("steps"));
    }

    /** Anahtar kestirmeyi kapatır, listeyi yeniden kurmaz, saat soluklaşır. */
    @Test public void switchDisablesShortcut() {
        ShortcutCard card = all(page(), ShortcutCard.class).get(0);
        click(all(page(), Switch.class).get(0));
        assertFalse(Auto.find(act, 1).optBoolean("enabled"));
        assertFalse(all(page(), Switch.class).get(0).isChecked());
        assertSame("liste yeniden kurulmaz: anahtar animasyonu kesilmesin", card, all(page(), ShortcutCard.class).get(0));
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
        assertEquals("saat soluklaşır", act.getColor(R.color.soluk), byText(page(), "09:00").getCurrentTextColor());
    }

    /** Sayfa geçiş animasyonu bitince sayfa tam görünür ve yerinde. */
    @Test public void pageTransitionsEndFullyVisible() {
        click(all(page(), ShortcutCard.class).get(0));
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        assertEquals(1f, page().getAlpha(), 0f);
        assertEquals(0f, page().getTranslationX(), 0f);
        act.onBackPressed();
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        assertEquals(1f, page().getAlpha(), 0f);
        assertEquals(0f, page().getTranslationX(), 0f);
        assertNotNull(byText(page(), "Mesai başı · Hafta içi"));
    }

    /** Kart sola kaydırılınca çöp kutusu çıkar, onayla siler; küçük titreme açmaz. */
    @Test public void swipeLeftRevealsTrashThatDeletesAfterConfirm() {
        SwipeToDelete row = all(page(), SwipeToDelete.class).get(0);
        View trash = byDesc(row, "Sil");
        assertEquals(View.INVISIBLE, trash.getVisibility());

        swipe(row, -20); // parmak titremesi: açılmaz
        assertFalse(row.isOpen());
        swipe(row, -400);
        assertTrue(row.isOpen());
        assertEquals(View.VISIBLE, trash.getVisibility());

        tapCard(row); // açıkken karta dokunmak düzenlemeyi açmaz, kapatır
        assertFalse(row.isOpen());
        assertEquals(2, all(page(), ShortcutCard.class).size());

        swipe(row, -400);
        click(trash);
        click(ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE));
        assertNull(Auto.find(act, 1));
        assertEquals(1, all(page(), ShortcutCard.class).size());
    }

    /** Satırın sağından başlayıp yatayda dx kadar kaydırır. */
    void swipe(View row, float dx) {
        float x = row.getWidth() - 10, y = row.getHeight() / 2f;
        long t = android.os.SystemClock.uptimeMillis();
        row.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0));
        for (int i = 1; i <= 5; i++) row.dispatchTouchEvent(MotionEvent.obtain(t, t + i * 10, MotionEvent.ACTION_MOVE, x + dx * i / 5, y, 0));
        row.dispatchTouchEvent(MotionEvent.obtain(t, t + 60, MotionEvent.ACTION_UP, x + dx, y, 0));
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    }

    /** Satırın sol üstüne kısa dokunuş taklidi. */
    void tapCard(View row) {
        long t = android.os.SystemClock.uptimeMillis();
        row.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 20, 20, 0));
        row.dispatchTouchEvent(MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_UP, 20, 20, 0));
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
    }

    /** Uzun basma menüsünden Sil onay ister; vazgeçilirse silmez. */
    @Test public void longPressDeletesAfterConfirm() {
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        pickItem("Sil");
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        click(d.getButton(DialogInterface.BUTTON_NEGATIVE)); // vazgeç: silinmez
        assertEquals(2, Auto.load(act).length());
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        pickItem("Sil");
        click(ShadowAlertDialog.getLatestAlertDialog().getButton(DialogInterface.BUTTON_POSITIVE));
        assertNull(Auto.find(act, 1));
        assertEquals(1, all(page(), ShortcutCard.class).size());
    }

    /** Uzun basma menüsünden bir sonrakini atla ve geri al. */
    @Test public void longPressSkipsNextRunAndUndoes() {
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        pickItem("Bir sonrakini atla");
        assertNotNull(byText(page(), "Bir sonraki çalışma atlanacak"));
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        pickItem("Atlamayı geri al");
        assertNull(byText(page(), "Bir sonraki çalışma atlanacak"));
    }

    /** Ana ekrana ekle kısayol ister; başlatıcı desteklemiyorsa uyarı verir. */
    @Test public void longPressPinsToHomeScreen() {
        android.content.pm.ShortcutManager sm = act.getSystemService(android.content.pm.ShortcutManager.class);
        shadowOf(sm).setIsRequestPinShortcutSupported(false);
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        pickItem("Ana ekrana ekle");
        assertEquals("Ana ekran uygulaman kısayolları desteklemiyor", ShadowToast.getTextOfLatestToast());
        shadowOf(sm).setIsRequestPinShortcutSupported(true);
        all(page(), ShortcutCard.class).get(0).performLongClick();
        idle();
        pickItem("Ana ekrana ekle");
        android.content.pm.ShortcutInfo s = sm.getPinnedShortcuts().get(0);
        assertEquals("Mesai başı", s.getShortLabel().toString());
        assertEquals(1, s.getIntent().getIntExtra("id", -1));
    }

    /** Kart son çalışmayı ve başarısız adımları gösterir. */
    @Test public void cardShowsLastRunAndFailures() {
        Auto.update(act, 1, x -> x.put("lastRun", 1).put("failed", new JSONArray().put("WIFI_ON")));
        ctl.pause().resume();
        assertNotNull(byText(page(), null, "başarısız: Wi-Fi aç"));
    }

    /** Belirli bir tarih seçilince kestirme tek seferlik olur; günler yeniden seçilince tarih kalkar. */
    @Test public void pickSpecificDateMakesOneOffShortcut() {
        click(all(page(), ShortcutCard.class).get(0));
        click(byText(page(), "Hafta içi").getParent());
        com.batu.androcuts.ui.dialog.DaySheet ds = (com.batu.androcuts.ui.dialog.DaySheet) ShadowDialog.getLatestDialog();
        click(ds.dateBtn);
        DatePickerDialog dp = (DatePickerDialog) ShadowDialog.getLatestDialog();
        dp.updateDate(2030, 0, 15);
        click(dp.getButton(DialogInterface.BUTTON_POSITIVE));
        assertFalse("tarih seçilince gün paneli kapanır", ds.isShowing());
        assertNull(byText(page(), "Hafta içi"));
        click(byText(page(), "Kaydet"));
        assertEquals("2030-01-15", Auto.find(act, 1).optString("date"));
        // Günler yeniden seçilince tek seferlik tarih kalkar
        click(all(page(), ShortcutCard.class).get(0));
        click(byText(page(), Auto.when(act, 0b0011111, "2030-01-15")).getParent());
        ds = (com.batu.androcuts.ui.dialog.DaySheet) ShadowDialog.getLatestDialog();
        click(byText(ds.getWindow().getDecorView(), "Tamam"));
        click(byText(page(), "Kaydet"));
        assertEquals("", Auto.find(act, 1).optString("date"));
    }

    /** İzin isteyen adım eklenince eksik izin için açıklamalı soru çıkar. */
    @Test public void addingStepAsksForItsMissingPermission() {
        click(byDesc(page(), "Yeni kestirme"));
        pickStep("Wi-Fi aç");
        assertFalse("izin gerektirmeyen adım sormaz", ShadowAlertDialog.getLatestAlertDialog().isShowing());
        pickStep("Ekranı kapat");
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertEquals("İzin gerekli", shadowOf(d).getTitle().toString());
        assertTrue(shadowOf(d).getMessage().toString().contains("Ekranı kapatma (cihaz yöneticisi)"));
        assertNotNull("adım yine de eklenir", byText(page(), "Ekranı kapat"));
        click(d.getButton(DialogInterface.BUTTON_POSITIVE));
        assertEquals(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN, shadowOf(act).getNextStartedActivity().getAction());

        shadowOf(act.getSystemService(DevicePolicyManager.class)).setActiveAdmin(new ComponentName(act, AdminReceiver.class));
        pickStep("Ekranı kapat");
        assertFalse("izin verilmişse sormaz", ShadowAlertDialog.getLatestAlertDialog().isShowing());
    }

    // --- Ekleme / düzenleme sayfası ---

    /** Döndürmede açık form ve girilen bilgiler kaybolmaz. */
    @Test public void rotatingKeepsOpenFormAndItsInput() {
        click(byDesc(page(), "Yeni kestirme"));
        name("Sabah"); pickStep("Wi-Fi aç");
        android.content.res.Configuration land = new android.content.res.Configuration(act.getResources().getConfiguration());
        land.orientation = android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        ctl.configurationChange(land);
        assertSame("Activity yeniden kurulmamalı", act, ctl.get());
        assertNotNull("form açık kalmalı", byText(page(), "Yeni kestirme"));
        assertEquals("Sabah", all(page(), EditText.class).get(0).getText().toString());
        assertNotNull(byText(page(), "Wi-Fi aç"));
    }

    /** "Bitince bildirim göster" kaydedilir ve ▶ ile çalıştırmaya da geçer. */
    @Test public void notifyWhenRunIsSavedAndPassedToRunNow() {
        click(byDesc(page(), "Yeni kestirme"));
        name("Sabah"); pickStep("Wi-Fi aç");
        CheckBox cb = (CheckBox) byText(page(), "Kestirme çalıştığında bildirim göster");
        assertFalse(cb.isChecked());
        click(cb);
        click(byDesc(page(), "Şimdi çalıştır"));
        android.content.Intent run = shadowOf(act).getNextStartedService();
        assertTrue(run.getBooleanExtra("notify", false));
        assertEquals("Sabah", run.getStringExtra("name"));
        click(byText(page(), "Kaydet"));
        assertTrue(Auto.find(act, 3).optBoolean("notify"));
        click(all(page(), ShortcutCard.class).get(2));
        assertTrue("düzenlerken seçili gelir", ((CheckBox) byText(page(), "Kestirme çalıştığında bildirim göster")).isChecked());
    }

    /** Kaydet çubuğu kaydırılan içeriğin dışında, hep altta. */
    @Test public void saveBarStaysOutsideScrollingContent() {
        click(byDesc(page(), "Yeni kestirme"));
        for (View v : new View[]{byText(page(), "Kaydet"), byText(page(), "Kestirme çalıştığında bildirim göster")})
            for (android.view.ViewParent p = v.getParent(); p != null; p = p.getParent())
                assertFalse("alt çubuk kaymamalı", p instanceof ScrollView);
    }

    /** Kaydet ve ▶ yalnız isim ve en az bir adım varken etkin. */
    @Test public void saveAndRunNeedNameAndAStep() {
        click(byDesc(page(), "Yeni kestirme"));
        assertNotNull(byText(page(), "Yeni kestirme"));
        View save = byText(page(), "Kaydet"), run = byDesc(page(), "Şimdi çalıştır");
        assertFalse(save.isEnabled()); assertFalse(run.isEnabled());
        click(save); click(run); // pasifken hiçbir şey olmaz
        assertNotNull(byText(page(), "Yeni kestirme"));
        assertNull(shadowOf(act).getNextStartedService());

        name("  "); pickStep("Wi-Fi aç"); // yalnız boşluk isim sayılmaz
        assertFalse(save.isEnabled()); assertFalse(run.isEnabled());
        name("Sabah"); steps0();
        assertFalse("adımsız", save.isEnabled());
        pickStep("Wi-Fi aç");
        assertTrue(save.isEnabled()); assertTrue(run.isEnabled());
        name("");
        assertFalse("isimsiz", save.isEnabled());
    }

    /** Formdaki isim kutusuna yazar. */
    void name(String s) { all(page(), EditText.class).get(0).setText(s); }

    /** Formdaki tüm "Wi-Fi aç" adımlarını siler. */
    void steps0() { while (byDesc(page(), "Adımı sil: Wi-Fi aç") != null) click(byDesc(page(), "Adımı sil: Wi-Fi aç")); }

    /** + butonuyla eklenen kestirme varsayılanları (09:00, hafta içi) alır. */
    @Test public void fabAddsNewShortcutWithDefaults() {
        click(byDesc(page(), "Yeni kestirme"));
        name("Sabah"); pickStep("Wi-Fi aç");
        click(byText(page(), "Kaydet"));
        assertEquals(3, all(page(), ShortcutCard.class).size()); // listeye döndü
        JSONObject o = Auto.find(act, 3);
        assertEquals("Sabah", o.optString("name"));
        assertEquals(9, o.optInt("h"));
        assertEquals(0b0011111, o.optInt("days"));
        assertEquals("[\"WIFI_ON\"]", o.optJSONArray("steps").toString());
    }

    /** Düzenleme: ad, saat, gün, sıra değiştirme, adım silme ve kaydetme. */
    @Test public void editRenameTimeDaysReorderDeleteAndSave() throws Exception {
        click(all(page(), ShortcutCard.class).get(0));
        assertNotNull(byText(page(), "Kestirmeyi düzenle"));

        all(page(), EditText.class).get(0).setText("Sabah");

        click(byText(page(), "Değiştirmek için dokun").getParent());
        com.batu.androcuts.ui.dialog.TimeSheet tp = (com.batu.androcuts.ui.dialog.TimeSheet) ShadowDialog.getLatestDialog();
        assertEquals(9, tp.hours.getValue()); // mevcut saatle açılır
        tp.hours.setValue(7); tp.minutes.setValue(45);
        click(byText(tp.getWindow().getDecorView(), "Vazgeç")); // vazgeçince değişmez
        assertNotNull(byText(page(), "09:00"));
        click(byText(page(), "Değiştirmek için dokun").getParent());
        tp = (com.batu.androcuts.ui.dialog.TimeSheet) ShadowDialog.getLatestDialog();
        tp.hours.setValue(7); tp.minutes.setValue(45);
        click(byText(tp.getWindow().getDecorView(), "Tamam"));
        assertFalse(tp.isShowing());
        assertNotNull(byText(page(), "07:45"));

        click(byText(page(), "Hafta içi").getParent());
        com.batu.androcuts.ui.dialog.DaySheet ds = (com.batu.androcuts.ui.dialog.DaySheet) ShadowDialog.getLatestDialog();
        assertTrue(ds.boxes[0].isChecked()); assertFalse(ds.boxes[5].isChecked()); // mevcut günlerle açılır
        click(ds.boxes[5]); // Cumartesi
        assertNotNull("özet canlı güncellenir", byText(ds.getWindow().getDecorView(), "Pzt Sal Çar Per Cum Cmt"));
        assertNotNull("Tamam'a basmadan forma yansımaz", byText(page(), "Hafta içi"));
        click(byText(ds.getWindow().getDecorView(), "Tamam"));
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

    /** Erişilebilir yukarı/aşağı eylemleri uçlarda sunulmaz. */
    @Test public void moveUpAndEdgesHaveNoInvalidMoves() {
        click(all(page(), ShortcutCard.class).get(0));
        View first = (View) byText(page(), "Wi-Fi aç").getParent();
        assertFalse(first.performAccessibilityAction(R.id.step_up, null)); // en üstte yukarı yok
        View screen = (View) byText(page(), "Ekranı aç").getParent();
        assertTrue(screen.performAccessibilityAction(R.id.step_up, null));
        click(byText(page(), "Kaydet"));
        assertEquals("SCREEN_ON", Auto.find(act, 1).optJSONArray("steps").optString(0));
    }

    /** Geri tuşu formdaki değişiklikleri kaydetmeden çıkar. */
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

    /** Adım seçiciyle her adım türü eklenebilir. */
    @Test public void stepPickerAddsEveryStepType() {
        StepsTest.installLauncherApp("com.ornek", "Örnek");
        click(byDesc(page(), "Yeni kestirme"));
        name("Hepsi");
        assertNotNull(byText(page(), "Henüz adım yok. Aşağıdan ekle."));
        String[] simple = {"Wi-Fi aç", "Wi-Fi kapat", "Bluetooth aç", "Bluetooth kapat", "Ekranı aç", "Ekranı kapat",
                "Feneri aç", "Feneri kapat", "Rahatsız Etmeyin aç", "Rahatsız Etmeyin kapat", "Tüm uygulamaları kapat"};
        for (String s : simple) { pickStep(s); assertNotNull(s, byText(page(), s)); }

        pickStep("Uygulama aç"); pickItem("Örnek");
        assertNotNull(byText(page(), "Örnek aç"));
        pickStep("Uygulama kapat"); pickItem("Örnek");
        assertNotNull(byText(page(), "Örnek kapat"));
        pickStep("Bekle"); type("5");
        assertNotNull(byText(page(), "5 sn bekle"));
        pickStep("Titret"); type("2");
        assertNotNull(byText(page(), "2 sn titret"));
        pickStep("Ekran zaman aşımı ayarla"); type("30");
        assertNotNull(byText(page(), "Ekran zaman aşımı 30 sn"));
        pickStep("Parlaklık ayarla"); type("150"); // 100'e çekilir
        assertNotNull(byText(page(), "Parlaklık %100"));
        pickStep("Zil modu"); pickItem("Sessiz");
        assertNotNull(byText(page(), "Zil modu: Sessiz"));
        pickStep("Ses seviyesi"); pickItem("Medya"); type("40");
        assertNotNull(byText(page(), "Medya sesi %40"));
        pickStep("Medya kontrolü"); pickItem("Sonraki");
        assertNotNull(byText(page(), "Medya: Sonraki"));
        pickStep("Bağlantı aç"); type("teams.microsoft.com"); // şema yoksa https eklenir
        assertNotNull(byText(page(), "Bağlantı aç: https://teams.microsoft.com"));
        pickStep("Bildirim göster"); type("Mesai bitti");
        assertNotNull(byText(page(), "Bildirim: Mesai bitti"));

        click(byText(page(), "Kaydet"));
        JSONArray expected = new JSONArray();
        for (String c : new String[]{"WIFI_ON", "WIFI_OFF", "BT_ON", "BT_OFF", "SCREEN_ON", "SCREEN_OFF", "FLASH_ON", "FLASH_OFF",
                "DND_ON", "DND_OFF", "CLOSE_ALL", "OPEN:com.ornek", "CLOSE:com.ornek", "WAIT:5", "VIBRATE:2", "TIMEOUT:30", "BRIGHTNESS:100",
                "RINGER:SILENT", "VOLUME:MEDIA:40", "MEDIA:NEXT", "URL:https://teams.microsoft.com", "NOTIFY:Mesai bitti"}) expected.put(c);
        assertEquals(expected.toString(), Auto.find(act, 3).optJSONArray("steps").toString());
    }

    /** Seçicide her adım kodu bulunur. */
    @Test public void pickerCoversEveryStepCode() {
        // Seçicideki her satır bir adım ekler; yeni kod eklenip seçiciye bağlanmazsa bu test yakalar.
        StepsTest.installLauncherApp("com.ornek", "Örnek");
        click(byDesc(page(), "Yeni kestirme"));
        String[] labels = act.getResources().getStringArray(R.array.step_types);
        assertEquals(Steps.STEP_CODES.length, labels.length);
        for (int i = 0; i < labels.length; i++) {
            pickStep(labels[i]);
            AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
            for (int guard = 0; d != null && d.isShowing() && guard < 3; guard++) { // alt soruları yanıtla
                if (d.getListView() == null && all(d.getWindow().getDecorView(), EditText.class).isEmpty()) d.dismiss(); // izin sorusu
                else if (all(d.getWindow().getDecorView(), EditText.class).isEmpty()) { shadowOf(d).clickOnItem(d.getListView().getCount() - 1); idle(); }
                else type("7");
                d = ShadowAlertDialog.getLatestAlertDialog();
            }
            List<String> rows = new ArrayList<>();
            for (View v : all(page(), View.class))
                if (String.valueOf(v.getContentDescription()).startsWith("Adımı sil: ")) rows.add(v.getContentDescription().toString());
            assertEquals(labels[i] + " adım eklemedi", i + 1, rows.size());
            assertFalse(labels[i] + " ham kod gösteriyor: " + rows.get(i), rows.get(i).matches("Adımı sil: [A-Z_]+(:.*)?"));
        }
    }

    /** Seçici gruplu ve her kod tam bir grupta. */
    @Test public void pickerIsGroupedAndEveryCodeInExactlyOneGroup() {
        List<String> seen = new ArrayList<>();
        for (String[] g : StepPicker.GROUPS) seen.addAll(Arrays.asList(g));
        Collections.sort(seen);
        List<String> codes = new ArrayList<>(Arrays.asList(Steps.STEP_CODES));
        Collections.sort(codes);
        assertEquals(codes, seen);
        assertEquals(StepPicker.GROUPS.length, act.getResources().getStringArray(R.array.step_groups).length);

        click(byDesc(page(), "Yeni kestirme"));
        click(byText(page(), null, "Adım ekle"));
        assertEquals(StepPicker.GROUPS.length, shadowOf(ShadowAlertDialog.getLatestAlertDialog()).getItems().length);
        pickItem("Wi-Fi"); // açmak mı kapatmak mı ikinci seçimde
        assertEquals(Arrays.asList("Wi-Fi aç", "Wi-Fi kapat"), Arrays.asList(shadowOf(ShadowAlertDialog.getLatestAlertDialog()).getItems()));
        AlertDialog sub = ShadowAlertDialog.getLatestAlertDialog();
        click(byDesc(sub.getWindow().getDecorView(), "Geri")); // ← grup listesine döner
        assertFalse(sub.isShowing());
        assertEquals(StepPicker.GROUPS.length, shadowOf(ShadowAlertDialog.getLatestAlertDialog()).getItems().length);
        pickItem("Wi-Fi");
        pickItem("Wi-Fi kapat");
        assertNotNull(byText(page(), "Wi-Fi kapat"));
    }

    /** Seçicinin her alt penceresinde ← bir öncekine döner. */
    @Test public void everyFollowUpDialogHasBackToPrevious() {
        StepsTest.installLauncherApp("com.ornek", "Örnek");
        click(byDesc(page(), "Yeni kestirme"));
        assertEquals("Adım ekle", byText(page(), null, "Adım ekle").getContentDescription().toString());
        click(byText(page(), null, "Adım ekle"));
        assertHeader("Adım", false); // ilk listede geri yok, başlık çizgiyle ayrık
        // Ses → Ses seviyesi → Medya → yüzde; her ← bir öncekine
        pickItem("Ses");
        assertHeader("Ses", true); pickItem("Ses seviyesi"); pickItem("Medya");
        assertFalse(all(top().getWindow().getDecorView(), EditText.class).isEmpty());
        back(); assertItems("Medya", "Zil", "Alarm");
        back(); assertItems("Zil modu", "Ses seviyesi");
        back(); assertEquals(StepPicker.GROUPS.length, shadowOf(top()).getItems().length);
        // tek seçenekli grup (Medya kontrolü) ve sayı soran (Bekle) doğrudan grup listesine döner
        pickItem("Medya kontrolü"); back();
        assertEquals(StepPicker.GROUPS.length, shadowOf(top()).getItems().length);
        pickItem("Bekle"); back();
        assertEquals(StepPicker.GROUPS.length, shadowOf(top()).getItems().length);
        // uygulama seçici → Uygulama alt listesi
        pickItem("Uygulama"); pickItem("Uygulama aç");
        assertTrue(Arrays.asList(shadowOf(top()).getItems()).contains("Örnek"));
        back(); assertItems("Uygulama aç", "Uygulama kapat", "Tüm uygulamaları kapat");
        pickItem("Uygulama kapat"); pickItem("Örnek"); // ileri yol hâlâ çalışıyor
        assertNotNull(byText(page(), "Örnek kapat"));
    }

    /** Pencerenin kendi başlığı var, geri oku (isteniyorsa) var ve altında ayırıcı çizgi var. */
    void assertHeader(String title, boolean hasBack) {
        View root = top().getWindow().getDecorView();
        TextView t = byText(root, title);
        assertNotNull(title, t);
        assertEquals(hasBack, byDesc(root, "Geri") != null);
        ViewGroup box = (ViewGroup) t.getParent().getParent();
        View line = box.getChildAt(1);
        assertTrue("başlığın altında ince çizgi yok", line != null && line.getLayoutParams().height > 0 && line.getLayoutParams().height <= 3);
    }

    /** En son açılan (en üstteki) pencere. */
    AlertDialog top() { return ShadowAlertDialog.getLatestAlertDialog(); }

    /** En üstteki penceredeki ← okuna basar. */
    void back() {
        AlertDialog d = top();
        click(byDesc(d.getWindow().getDecorView(), "Geri"));
        assertFalse(d.isShowing());
        idle();
    }

    /** En üstteki pencerenin seçeneklerini sırasıyla doğrular. */
    void assertItems(String... items) { assertEquals(Arrays.asList(items), Arrays.asList(shadowOf(top()).getItems())); }

    /** Boş ya da geçersiz giriş adım eklemez. */
    @Test public void emptyOrInvalidInputsAddNothing() {
        click(byDesc(page(), "Yeni kestirme"));
        pickStep("Bekle"); type("");
        pickStep("Titret"); type("99999999999999999999"); // long'a sığmaz
        pickStep("Bağlantı aç"); type("   ");
        pickStep("Bildirim göster"); type("");
        assertNotNull(byText(page(), "Henüz adım yok. Aşağıdan ekle."));
    }

    // --- yardımcılar ---

    /** Adımı step_types metniyle seçer: önce grubunu, grupta birden çok seçenek varsa sonra kendisini. */
    void pickStep(String label) {
        click(byText(page(), null, "Adım ekle"));
        String code = Steps.STEP_CODES[Arrays.asList(act.getResources().getStringArray(R.array.step_types)).indexOf(label)];
        for (int g = 0; g < StepPicker.GROUPS.length; g++) {
            if (!Arrays.asList(StepPicker.GROUPS[g]).contains(code)) continue;
            pickItem(act.getResources().getStringArray(R.array.step_groups)[g]);
            if (StepPicker.GROUPS[g].length > 1) pickItem(label);
        }
    }

    /** Açık soru penceresine yazıp Tamam'a basar. */
    void type(String text) {
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        all(d.getWindow().getDecorView(), EditText.class).get(0).setText(text);
        click(d.getButton(DialogInterface.BUTTON_POSITIVE));
    }

    /** En üstteki pencerede adı verilen seçeneğe dokunur. */
    void pickItem(String label) {
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        CharSequence[] items = shadowOf(d).getItems();
        int i = Arrays.asList(items).indexOf(label);
        assertTrue("seçenek yok: " + label, i >= 0);
        shadowOf(d).clickOnItem(i);
        idle();
    }

    /** Ekranda görünen sayfanın kök görünümü. */
    View page() { return ((ViewGroup) act.findViewById(android.R.id.content)).getChildAt(0); }

    /** Ana iş parçacığında bekleyen işleri (tıklama sonuçları, pencereler) çalıştırır. */
    static void idle() { shadowOf(Looper.getMainLooper()).idle(); }

    /** Görünüme dokunur ve sonuçların işlenmesini bekler; görünüm yoksa test düşer. */
    static void click(Object v) {
        assertNotNull(v);
        ((View) v).performClick();
        idle();
    }

    /** Metni tam eşleşen ilk TextView; yoksa null. */
    static TextView byText(View root, String exact) { return byText(root, exact, null); }

    /** exact verilirse tam eşleşen, yoksa contains içeren ilk TextView. */
    static TextView byText(View root, String exact, String contains) {
        for (TextView t : all(root, TextView.class)) {
            String s = t.getText().toString();
            if (exact != null ? s.equals(exact) : s.contains(contains)) return t;
        }
        return null;
    }

    /** Erişilebilirlik açıklaması (contentDescription) eşleşen ilk görünüm; yoksa null. */
    static View byDesc(View root, String desc) {
        for (View v : all(root, View.class)) if (desc.contentEquals(String.valueOf(v.getContentDescription()))) return v;
        return null;
    }

    /** Ağaçtaki verilen türden tüm görünümler, yukarıdan aşağı sırayla. */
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
