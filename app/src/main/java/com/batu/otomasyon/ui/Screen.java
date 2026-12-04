package com.batu.otomasyon.ui;

import android.view.View;
import com.batu.otomasyon.MainActivity;

/** Bir sayfa. Yeni sayfa: bu sınıftan türet, MainActivity.open(new XScreen(act)) ile aç; geri tuşu kapatır. */
public abstract class Screen {
    protected final MainActivity act;

    protected Screen(MainActivity act) { this.act = act; }

    /** Sayfanın görünümünü kurar; her gösterimde yeniden çağrılır. */
    public abstract View build();

    /** Sayfa öne geldiğinde (açılış, geri dönüş, uygulamaya dönüş) veriyi tazele. */
    public void onResume() {}
}
