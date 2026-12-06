// WakeActivity.java — "Ekranı aç" adımında kısa süre açılan görünmez sayfa: ekranı yakar,
// PIN/desen yoksa kilit ekranını geçer ve 1,5 sn sonra kendini kapatır.
package com.batu.androcuts;
import android.app.*;
import android.os.*;
/** Ekranı açar ve (PIN yoksa) kilit ekranını geçer, sonra kapanır. */
public class WakeActivity extends Activity {
    /** Kilit ekranının üstünde gösterilir, ekranı açar, kilidi kaldırmayı ister, sonra kapanır. */
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getSystemService(KeyguardManager.class).requestDismissKeyguard(this, null);
        new Handler(Looper.getMainLooper()).postDelayed(this::finish, 1500);
    }
}
