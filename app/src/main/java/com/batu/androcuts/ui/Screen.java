// Screen.java — Uygulamadaki her sayfanın taban sınıfı. MainActivity sayfaları yığında tutar ve
// yaşam döngüsünü (build, onResume, onBack, onSave/onRestore) bu sınıf üzerinden çağırır.
package com.batu.androcuts.ui;

import android.os.Bundle;
import android.view.View;
import com.batu.androcuts.MainActivity;

/** Bir sayfa. Yeni sayfa: bu sınıftan türet, MainActivity.open(new XScreen(act)) ile aç; geri tuşu kapatır. */
public abstract class Screen {
    /** Sayfanın bağlı olduğu Activity: başka sayfa açmak, metin ve servis almak için. */
    protected final MainActivity act;

    /** Alt sınıflar Activity'yi verir; görünüm build() çağrılınca kurulur. */
    protected Screen(MainActivity act) { this.act = act; }

    /** Sayfanın görünümünü kurar; her gösterimde yeniden çağrılır. */
    public abstract View build();

    /** Sayfa öne geldiğinde (açılış, geri dönüş, uygulamaya dönüş) veriyi tazele. */
    public void onResume() {}

    /** Geri tuşunu sayfa kendisi işlediyse true (ör. açık paneli kapatmak). */
    public boolean onBack() { return false; }

    /** Activity yeniden kurulurken (dil/tema değişimi, döndürme) korunacak durum. */
    public void onSave(Bundle out) {}

    /** onSave ile saklanan durumu build()'den sonra geri yükler. */
    public void onRestore(Bundle in) {}
}
