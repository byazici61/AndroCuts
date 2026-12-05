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
import com.batu.otomasyon.ui.component.SwipeToDelete;
import com.batu.otomasyon.ui.dialog.StepPicker;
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
        StoreTest.seed(RuntimeEnvironment.getApplication(), "Mesai başı", "Mesai sonu");
        ctl = Robolectric.buildActivity(MainActivity.class).setup();
        act = ctl.get();
    }
    @After public void tearDown() { ClickService.instance = null; }

    // --- Ana sayfa ---

    @Test public void emptyHomeShowsHint() {
        assertNull(visible(byText(page(), "Henüz kestirme yok")));
        Auto.save(act, new JSONArray());
        ctl.pause().resume();
        assertNotNull(visible(byText(page(), "Henüz kestirme yok")));
        assertEquals(0, all(page(), ShortcutCard.class).size());
    }

    static View visible(View v) { return v != null && v.isShown() ? v : null; }

    @Test public void homeListsShortcuts() {
        assertEquals(2, all(page(), ShortcutCard.class).size());
        assertNotNull(byText(page(), "Mesai başı · Hafta içi"));
    }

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

    @Test public void switchDisablesShortcut() {
        click(all(page(), Switch.class).get(0));
        assertFalse(Auto.find(act, 1).optBoolean("enabled"));
        assertFalse(all(page(), Switch.class).get(0).isChecked()); // liste tazelendi
    }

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

    void tapCard(View row) {
        long t = android.os.SystemClock.uptimeMillis();
        row.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 20, 20, 0));
        row.dispatchTouchEvent(MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_UP, 20, 20, 0));
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));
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
        shadowOf(act.getSystemService(NotificationManager.class)).setNotificationPolicyAccessGranted(true);
        ClickService.instance = Robolectric.setupService(ClickService.class);
        ctl.pause().resume();
        assertEquals(View.GONE, banner.getVisibility());
    }

    @Test public void bannerOnlyListsPermissionsSavedShortcutsNeed() {
        Auto.save(act, new JSONArray());
        ctl.pause().resume();
        assertNull("kestirme yokken izin uyarısı çıkmamalı", byText(page(), null, "izni yok"));
        Auto.save(act, new JSONArray().put(Auto.make(1, "A", 9, 0, 1, "BRIGHTNESS:50")));
        ctl.pause().resume();
        TextView banner = byText(page(), null, "Pil kısıtlaması açık");
        assertNull(byText(page(), null, "Ekran kapatma izni yok")); // bu kestirme ekranı kapatmıyor
        click(banner); // dokununca ilk eksik izin istenir
        assertEquals(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, shadowOf(act).getNextStartedActivity().getAction());
    }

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

    void name(String s) { all(page(), EditText.class).get(0).setText(s); }

    void steps0() { while (byDesc(page(), "Adımı sil: Wi-Fi aç") != null) click(byDesc(page(), "Adımı sil: Wi-Fi aç")); }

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

    @Test public void editRenameTimeDaysReorderDeleteAndSave() throws Exception {
        click(all(page(), ShortcutCard.class).get(0));
        assertNotNull(byText(page(), "Kestirmeyi düzenle"));

        all(page(), EditText.class).get(0).setText("Sabah");

        click(byText(page(), "Değiştirmek için dokun").getParent());
        com.batu.otomasyon.ui.dialog.TimeSheet tp = (com.batu.otomasyon.ui.dialog.TimeSheet) ShadowDialog.getLatestDialog();
        assertEquals(9, tp.hours.getValue()); // mevcut saatle açılır
        tp.hours.setValue(7); tp.minutes.setValue(45);
        click(byText(tp.getWindow().getDecorView(), "Vazgeç")); // vazgeçince değişmez
        assertNotNull(byText(page(), "09:00"));
        click(byText(page(), "Değiştirmek için dokun").getParent());
        tp = (com.batu.otomasyon.ui.dialog.TimeSheet) ShadowDialog.getLatestDialog();
        tp.hours.setValue(7); tp.minutes.setValue(45);
        click(byText(tp.getWindow().getDecorView(), "Tamam"));
        assertFalse(tp.isShowing());
        assertNotNull(byText(page(), "07:45"));

        click(byText(page(), "Hafta içi").getParent());
        com.batu.otomasyon.ui.dialog.DaySheet ds = (com.batu.otomasyon.ui.dialog.DaySheet) ShadowDialog.getLatestDialog();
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

    @Test public void pickerCoversEveryStepCode() {
        // Seçicideki her satır bir adım ekler; yeni kod eklenip seçiciye bağlanmazsa bu test yakalar.
        StepsTest.installLauncherApp("com.ornek", "Örnek");
        click(byDesc(page(), "Yeni kestirme"));
        String[] labels = act.getResources().getStringArray(R.array.step_types);
        assertEquals(Auto.STEP_CODES.length, labels.length);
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

    @Test public void pickerIsGroupedAndEveryCodeInExactlyOneGroup() {
        List<String> seen = new ArrayList<>();
        for (String[] g : StepPicker.GROUPS) seen.addAll(Arrays.asList(g));
        Collections.sort(seen);
        List<String> codes = new ArrayList<>(Arrays.asList(Auto.STEP_CODES));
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

    AlertDialog top() { return ShadowAlertDialog.getLatestAlertDialog(); }

    void back() {
        AlertDialog d = top();
        click(byDesc(d.getWindow().getDecorView(), "Geri"));
        assertFalse(d.isShowing());
        idle();
    }

    void assertItems(String... items) { assertEquals(Arrays.asList(items), Arrays.asList(shadowOf(top()).getItems())); }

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
        String code = Auto.STEP_CODES[Arrays.asList(act.getResources().getStringArray(R.array.step_types)).indexOf(label)];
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

    void pickItem(String label) {
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        CharSequence[] items = shadowOf(d).getItems();
        int i = Arrays.asList(items).indexOf(label);
        assertTrue("seçenek yok: " + label, i >= 0);
        shadowOf(d).clickOnItem(i);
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
