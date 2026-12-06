// BootReceiver.java — Telefon yeniden başlayınca alarmlar silinir; bu alıcı açılışta hepsini yeniden kurar.
package com.batu.androcuts;
import android.content.*;
/** BOOT_COMPLETED yayınını alır (manifestte tanımlı). */
public class BootReceiver extends BroadcastReceiver {
    /** Açılışta tüm etkin kestirmelerin bir sonraki alarmını kurar. */
    @Override public void onReceive(Context c, Intent i) { Auto.scheduleAll(c); }
}
