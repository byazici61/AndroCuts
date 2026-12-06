// ClickService.java — Erişilebilirlik servisi. Ekrandaki düğmelere metinden bulup basar:
// uygulama kapatma ("Durmaya zorla") ve tüm uygulamaları kapatma ("Tümünü kapat") adımları bunu kullanır.
package com.batu.androcuts;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.accessibility.*;
import java.util.List;

/** Ayarlar'daki "Zorla durdur" düğmesine basarak uygulamayı gerçekten kapatır (root gerektirmez). */
public class ClickService extends AccessibilityService {
    /** Servis bağlıyken kendisi, değilse null; adımlar ve izin kontrolü buradan bakar. */
    public static volatile ClickService instance;
    /** Kullanıcı erişilebilirlik iznini açınca sistem bağlar. */
    @Override protected void onServiceConnected() { instance = this; }
    /** Servis kapanınca (izin kapatıldı ya da uygulama zorla durduruldu) referansı bırakır. */
    @Override public void onDestroy() { instance = null; super.onDestroy(); }
    /** Olayları dinlemeye gerek yok: ekran yalnız istenince okunur. */
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    /** Sistem geri bildirimi kesmek isteyince çağrılır; yapılacak bir şey yok. */
    @Override public void onInterrupt() {}

    /** Arka plan iş parçacığından çağrılır. Başarılıysa true. */
    boolean forceStop(String pkg) throws InterruptedException {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        // Samsung'da dil Türkçe ya da İngilizce olabilir.
        boolean ok = click(5000, "Durmaya zorla", "Zorla durdur", "Force stop") && click(3000, "Tamam", "OK");
        performGlobalAction(GLOBAL_ACTION_HOME);
        return ok;
    }

    /** "Son uygulamalar"ı açıp "Tümünü kapat / Clear all" butonuna basar. Buton görünmüyorsa listeyi kaydırarak arar. */
    boolean clearRecents() throws InterruptedException {
        performGlobalAction(GLOBAL_ACTION_RECENTS);
        Thread.sleep(1000);
        // Samsung: "Tümünü kapat" / "Close all"; Pixel: "Tümünü temizle" / "Clear all" (Pixel'de listenin en ucunda)
        String[] texts = {"Tümünü kapat", "Tümünü temizle", "Close all", "Clear all"};
        for (int i = 0; i < 12; i++) {
            if (click(500, texts)) return true;
            AccessibilityNodeInfo list = scrollable(getRootInActiveWindow());
            if (list == null) break;
            list.performAction(i < 6 ? AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD : AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            Thread.sleep(400);
        }
        performGlobalAction(GLOBAL_ACTION_HOME); // liste boşsa ya da buton yoksa
        return false;
    }

    /** Ağaçta ilk kaydırılabilir düğümü (son uygulamalar listesi) derinlemesine arar; yoksa null. */
    private static AccessibilityNodeInfo scrollable(AccessibilityNodeInfo n) {
        if (n == null) return null;
        if (n.isScrollable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) { AccessibilityNodeInfo f = scrollable(n.getChild(i)); if (f != null) return f; }
        return null;
    }

    /**
     * Metinlerden biriyle TAM eşleşen tıklanabilir düğüme basar; timeoutMs boyunca ekranın gelmesini bekler.
     * Bastıysa true.
     */
    private boolean click(long timeoutMs, String... texts) throws InterruptedException {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) for (String t : texts) {
                List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(t);
                for (AccessibilityNodeInfo n : nodes) {
                    if (!t.equalsIgnoreCase(String.valueOf(n.getText()))) continue; // tam eşleşme
                    while (n != null && !n.isClickable()) n = n.getParent();
                    if (n != null && n.isEnabled() && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        Thread.sleep(700);
                        return true;
                    }
                }
            }
            Thread.sleep(250);
        }
        return false;
    }
}
