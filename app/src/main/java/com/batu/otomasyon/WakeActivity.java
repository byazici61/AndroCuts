package com.batu.otomasyon;
import android.app.*;
import android.os.*;
/** Ekranı açar ve (PIN yoksa) kilit ekranını geçer, sonra kapanır. */
public class WakeActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getSystemService(KeyguardManager.class).requestDismissKeyguard(this, null);
        new Handler(Looper.getMainLooper()).postDelayed(this::finish, 1500);
    }
}
