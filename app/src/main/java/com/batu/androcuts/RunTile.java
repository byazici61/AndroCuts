package com.batu.androcuts;
import android.app.AlertDialog;
import android.content.Context;
import android.service.quicksettings.TileService;
import android.widget.Toast;
import org.json.JSONArray;
/** Hızlı ayarlar kutucuğu: dokununca kestirme listesi açılır, seçilen hemen çalışır. */
public class RunTile extends TileService {
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(AppPrefs.wrap(base)); }
    @Override public void onClick() { unlockAndRun(this::choose); } // kilitliyken listeyi göstermeden önce kilidi aç
    private void choose() {
        JSONArray a = Auto.load(this);
        if (a.length() == 0) { Toast.makeText(this, R.string.no_shortcuts_yet, Toast.LENGTH_SHORT).show(); return; }
        String[] names = new String[a.length()];
        for (int i = 0; i < names.length; i++) names[i] = a.optJSONObject(i).optString("name");
        showDialog(new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(R.string.tile_label)
                .setItems(names, (d, i) -> {
                    Auto.start(this, a.optJSONObject(i).optInt("id"));
                    Toast.makeText(this, getString(R.string.running, names[i]), Toast.LENGTH_SHORT).show();
                }).create());
    }
}
