package com.batu.otomasyon;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Auto.scheduleAll(c); }
}
