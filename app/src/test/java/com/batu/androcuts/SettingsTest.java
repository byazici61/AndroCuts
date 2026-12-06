// SettingsTest.java — Ayarlar paneli testleri: açma/kapama, izin listesi ve kırmızı nokta, dil ve tema seçimi,
// yedek dışa/içe aktarma.
package com.batu.androcuts;

import static com.batu.androcuts.UiTest.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import com.batu.androcuts.ui.component.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/** Ayarlar paneli: açma/kapama, dil ve tema seçimi, tercihlerin uygulanması. */
@RunWith(RobolectricTestRunner.class)
@Config(qualifiers = "tr")
public class SettingsTest {
    ActivityController<MainActivity> ctl;

    /** Her testte ana sayfayla açılmış yeni bir Activity. */
    @Before public void setUp() { ctl = Robolectric.buildActivity(MainActivity.class).setup(); }

    /** Şu anki Activity (dil/tema seçimi Activity'yi yeniden kurar). */
    MainActivity act() { return ctl.get(); }
    /** Ekranda görünen sayfanın kök görünümü. */
    View page() { return ((ViewGroup) act().findViewById(android.R.id.content)).getChildAt(0); }
    /** Ana sayfadaki ayarlar paneli. */
    SettingsDrawer drawer() { return all(page(), SettingsDrawer.class).get(0); }

    /** Dışa aktar dosyaya yazar; içe aktar kestirmeleri ekler; bozuk dosya hiçbir şey eklemez. */
    @Test public void backupExportsAndImportsViaFiles() throws Exception {
        StoreTest.seed(act(), "Mesai başı", "Mesai sonu");
        click(byDesc(page(), "Ayarlar"));
        java.io.File f = java.io.File.createTempFile("yedek", ".json");
        android.net.Uri uri = android.net.Uri.fromFile(f);

        click(byText(page(), "Dışa aktar"));
        android.content.Intent req = shadowOf(act()).getNextStartedActivityForResult().intent;
        assertEquals(android.content.Intent.ACTION_CREATE_DOCUMENT, req.getAction());
        shadowOf(act()).receiveResult(req, android.app.Activity.RESULT_OK, new android.content.Intent().setData(uri));
        assertEquals("Kestirmeler dışa aktarıldı", org.robolectric.shadows.ShadowToast.getTextOfLatestToast());
        assertEquals(Auto.export(act()), new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8"));

        click(byText(page(), "İçe aktar"));
        req = shadowOf(act()).getNextStartedActivityForResult().intent;
        assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT, req.getAction());
        shadowOf(act()).receiveResult(req, android.app.Activity.RESULT_OK, new android.content.Intent().setData(uri));
        assertEquals("2 kestirme eklendi", org.robolectric.shadows.ShadowToast.getTextOfLatestToast());
        assertEquals(4, Auto.load(act()).length());

        java.nio.file.Files.write(f.toPath(), "bozuk".getBytes());
        click(byText(page(), "İçe aktar"));
        req = shadowOf(act()).getNextStartedActivityForResult().intent;
        shadowOf(act()).receiveResult(req, android.app.Activity.RESULT_OK, new android.content.Intent().setData(uri));
        assertEquals("Bu dosya bir AndroCuts yedeği değil", org.robolectric.shadows.ShadowToast.getTextOfLatestToast());
        assertEquals(4, Auto.load(act()).length());
    }

    /** Dişli paneli açar; X, perde ve geri tuşu kapatır. */
    @Test public void gearOpensAndCloseButtonScrimAndBackClose() {
        assertEquals(View.GONE, drawer().getVisibility());
        click(byDesc(page(), "Ayarlar"));
        assertTrue(drawer().isOpen());
        assertEquals(View.VISIBLE, drawer().getVisibility());

        act().onBackPressed(); // geri tuşu önce paneli kapatır, uygulamadan çıkmaz
        assertFalse(drawer().isOpen());
        assertFalse(act().isFinishing());

        click(byDesc(page(), "Ayarlar"));
        for (View v : all(drawer(), android.widget.ImageView.class)) // ✕ simgesi (perdenin de açıklaması "Kapat")
            if ("Kapat".contentEquals(v.getContentDescription())) { click(v); break; }
        assertFalse(drawer().isOpen());

        click(byDesc(page(), "Ayarlar"));
        click(drawer().getChildAt(0)); // karartılmış perdeye dokunmak
        assertFalse(drawer().isOpen());
    }

    /** Her izin ✓/✗ ile listelenir ve panel her açılışta yeniden okur. */
    @Test public void permissionsListShowsEachPermissionAndRefreshesOnOpen() {
        click(byDesc(page(), "Ayarlar"));
        assertNotNull(byText(drawer(), "İZİNLER"));
        String[] names = act().getResources().getStringArray(R.array.perm_names);
        assertEquals(7, names.length);
        for (int i = 0; i < names.length; i++) assertNotNull(names[i], byDesc(drawer(), names[i] + (Perms.granted(act(), i) ? ": verildi" : ": verilmedi")));
        click(byDesc(drawer(), "Ekranı kapatma (cihaz yöneticisi): verilmedi")); // eksik izne dokununca istenir
        assertEquals(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN, shadowOf(act()).getNextStartedActivity().getAction());
        assertNotNull(byDesc(drawer(), "Uygulama kapatma (erişilebilirlik): verilmedi"));

        ClickService.instance = Robolectric.setupService(ClickService.class); // erişilebilirlik sonradan açıldı
        drawer().close(); idle();
        click(byDesc(page(), "Ayarlar"));
        assertNotNull(byDesc(drawer(), "Uygulama kapatma (erişilebilirlik): verildi"));
        assertNotNull(byDesc(drawer(), "Ekranı kapatma (cihaz yöneticisi): verilmedi"));
        ClickService.instance = null;
    }

    /** Görülmemiş eksik izin varsa dişlide kırmızı nokta çıkar, panel açılınca kalkar. */
    @Test public void gearDotShowsUnseenMissingPermissionsUntilDrawerOpened() {
        View dot = gearDot();
        assertEquals("yeni kurulumda eksik izin var", View.VISIBLE, dot.getVisibility());
        click(byDesc(page(), "Ayarlar"));
        assertEquals("liste görülünce kalkar", View.GONE, dot.getVisibility());
        drawer().close(); idle();
        ctl.pause().resume();
        assertEquals("görülmüş eksikler için tekrar çıkmaz", View.GONE, gearDot().getVisibility());

        ClickService.instance = Robolectric.setupService(ClickService.class); // erişilebilirlik verildi…
        ctl.pause().resume();
        ClickService.instance = null; // …sonra kapandı: yeni bir eksik
        ctl.pause().resume();
        assertEquals(View.VISIBLE, gearDot().getVisibility());
    }

    /** Dişliyle aynı kutudaki nokta. */
    View gearDot() {
        android.view.ViewGroup box = (android.view.ViewGroup) byDesc(page(), "Ayarlar").getParent();
        return box.getChildAt(1);
    }

    /** Panel açıkken + butonunun üstünde kalır. */
    @Test public void drawerIsAboveFab() {
        // + butonu yükseltilmiş; panel ondan alçakta kalırsa butonun altında görünür (cihazda yaşandı).
        Fab fab = all(page(), Fab.class).get(0);
        assertTrue(drawer().getElevation() > fab.getElevation());
    }

    /** Kayıtlı dil ve tema panelde seçili görünür. */
    @Test public void currentChoicesAreSelected() {
        click(byDesc(page(), "Ayarlar"));
        assertTrue(((View) byText(drawer(), "Sistem").getParent()).isSelected());
        assertTrue(((View) byText(drawer(), "Otomatik").getParent()).isSelected());
        assertFalse(((View) byText(drawer(), "Koyu").getParent()).isSelected());
    }

    /** Dil seçilince kaydedilir, Activity yeniden kurulur ve panel açık kalır. */
    @Test public void choosingLanguageSavesRecreatesAndKeepsDrawerOpen() {
        click(byDesc(page(), "Ayarlar"));
        click(byText(drawer(), "English").getParent());
        assertEquals("en", AppPrefs.lang(act()));
        idle();
        assertNotNull("yeni dil uygulanmadı", byText(page(), "Settings"));
        assertTrue("panel açık kalmalı", drawer().isOpen());
        assertTrue(((View) byText(drawer(), "English").getParent()).isSelected());
    }

    /** Tema seçilince kaydedilir ve gece modu uygulanır. */
    @Test public void choosingThemeSavesAndAppliesNightMode() {
        click(byDesc(page(), "Ayarlar"));
        click(byText(drawer(), "Koyu").getParent());
        assertEquals("dark", AppPrefs.theme(act()));
        idle();
        int night = act().getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        assertEquals(Configuration.UI_MODE_NIGHT_YES, night);
        assertTrue(drawer().isOpen());
    }

    /** AppPrefs.wrap seçili dili ve temayı bağlama uygular. */
    @Test public void wrapAppliesLanguageAndTheme() {
        Application app = RuntimeEnvironment.getApplication();
        AppPrefs.setLang(app, "en");
        AppPrefs.setTheme(app, "light");
        Context c = AppPrefs.wrap(app);
        assertEquals("Settings", c.getString(R.string.settings));
        assertEquals(Configuration.UI_MODE_NIGHT_NO, c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
        assertEquals(app.getColor(R.color.kart), c.getColor(R.color.kart)); // açık palet

        AppPrefs.setTheme(app, "dark");
        assertEquals(Configuration.UI_MODE_NIGHT_YES, AppPrefs.wrap(app).getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
        assertNotEquals(app.getColor(R.color.kart), AppPrefs.wrap(app).getColor(R.color.kart)); // koyu palet

        AppPrefs.setLang(app, "");
        AppPrefs.setTheme(app, "auto"); // sistem neyse o
        Context sys = AppPrefs.wrap(app);
        assertEquals("Ayarlar", sys.getString(R.string.settings));
        assertEquals(app.getResources().getConfiguration().uiMode, sys.getResources().getConfiguration().uiMode);
    }

    /** Servisin "çalışıyor" bildirimi seçili dilde çıkar. */
    @Test public void runNotificationUsesChosenLanguage() {
        AppPrefs.setLang(RuntimeEnvironment.getApplication(), "en");
        RunService s = Robolectric.buildService(RunService.class).create().get();
        s.onStartCommand(new android.content.Intent(), 0, 1);
        android.app.Notification n = shadowOf(s).getLastForegroundNotification();
        assertEquals("Shortcut running", n.extras.getString(android.app.Notification.EXTRA_TITLE));
        assertEquals(R.drawable.ic_notify, n.getSmallIcon().getResId()); // uygulama ikonuyla uyumlu simge
    }
}
