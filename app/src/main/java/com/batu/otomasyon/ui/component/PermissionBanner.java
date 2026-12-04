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
        if (!admin) miss.append("✗ Ekran kapatma izni yok\n");
        if (!overlay) miss.append("✗ Arka plandan uygulama açma izni yok\n");
        if (!battery) miss.append("✗ Pil kısıtlaması açık\n");
        if (ClickService.instance == null) miss.append("✗ Uygulama kapatma (erişilebilirlik) kapalı\n");
        setText(miss.length() == 0 ? "" : miss + "Bilgisayarda kur.sh'yi çalıştır.");
        setVisibility(miss.length() == 0 ? View.GONE : View.VISIBLE);
    }
}
