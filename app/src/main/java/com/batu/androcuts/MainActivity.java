package com.batu.androcuts;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import com.batu.androcuts.ui.Screen;
import com.batu.androcuts.ui.screen.HomeScreen;
import java.util.ArrayDeque;

/** Sayfa yığınını tutan tek Activity; içerik ui/screen altındaki Screen'lerden gelir. */
public class MainActivity extends Activity {
    private final ArrayDeque<Screen> stack = new ArrayDeque<>();

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(AppPrefs.wrap(base)); // seçili dil ve tema
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        stack.push(new HomeScreen(this));
        setContentView(stack.peek().build()); // veriyi onResume dolduruyor
        if (b != null) stack.peek().onRestore(b);
    }

    @Override protected void onResume() {
        super.onResume();
        Auto.scheduleAll(this);
        stack.peek().onResume();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        stack.peek().onSave(out);
    }

    /** Ayarlar panelindeki yedek düğmelerinin seçtiği dosya. */
    @Override protected void onActivityResult(int req, int res, android.content.Intent data) {
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            if (req == com.batu.androcuts.ui.component.SettingsDrawer.EXPORT) {
                try (java.io.OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
                    out.write(Auto.export(this).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                com.batu.androcuts.ui.Ui.toast(this, getString(R.string.export_done));
            } else if (req == com.batu.androcuts.ui.component.SettingsDrawer.IMPORT) {
                String text;
                try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) {
                    java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream(); // readAllBytes API 33+
                    byte[] chunk = new byte[8192];
                    for (int n; (n = in.read(chunk)) > 0; ) buf.write(chunk, 0, n);
                    text = buf.toString("UTF-8");
                }
                int n = Auto.importJson(this, text);
                com.batu.androcuts.ui.Ui.toast(this, getString(R.string.import_done, n));
                stack.peek().onResume(); // liste tazelensin
            }
        } catch (Exception e) {
            android.util.Log.e("AndroCuts", "yedek hatası", e);
            com.batu.androcuts.ui.Ui.toast(this, getString(req == com.batu.androcuts.ui.component.SettingsDrawer.IMPORT ? R.string.import_failed : R.string.export_failed));
        }
    }

    public void open(Screen s) {
        stack.push(s);
        show(s);
    }

    @Override public void onBackPressed() {
        if (stack.peek().onBack()) return;
        if (stack.size() > 1) { stack.pop(); show(stack.peek()); }
        else super.onBackPressed();
    }

    private void show(Screen s) {
        setContentView(s.build());
        s.onResume();
    }
}
