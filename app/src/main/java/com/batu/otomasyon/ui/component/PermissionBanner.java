package com.batu.otomasyon.ui.component;

import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import com.batu.otomasyon.*;

/** Eksik izinleri listeler; hepsi tamamsa gizlenir. */
public class PermissionBanner extends TextView {
    public PermissionBanner(Context c) {
        super(c);
        setTextColor(c.getColor(R.color.soluk));
        setTextSize(13);
    }

    public void refresh() {
        Context c = getContext();
        boolean admin = c.getSystemService(DevicePolicyManager.class).isAdminActive(new ComponentName(c, AdminReceiver.class));
        boolean overlay = Settings.canDrawOverlays(c);
        boolean battery = c.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName());
        StringBuilder miss = new StringBuilder();
        if (!admin) miss.append(c.getString(R.string.perm_admin)).append('\n');
        if (!overlay) miss.append(c.getString(R.string.perm_overlay)).append('\n');
        if (!battery) miss.append(c.getString(R.string.perm_battery)).append('\n');
        if (!c.getSystemService(android.app.NotificationManager.class).isNotificationPolicyAccessGranted()) miss.append(c.getString(R.string.perm_dnd)).append('\n');
        if (!Settings.System.canWrite(c)) miss.append(c.getString(R.string.perm_settings)).append('\n');
        if (ClickService.instance == null) miss.append(c.getString(R.string.perm_access)).append('\n');
        setText(miss.length() == 0 ? "" : miss + c.getString(R.string.perm_fix));
        setVisibility(miss.length() == 0 ? View.GONE : View.VISIBLE);
    }
}
