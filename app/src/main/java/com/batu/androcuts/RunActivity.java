// RunActivity.java — Ana ekrana eklenen kestirme kısayolunun hedefi. Görünmez açılır,
// kestirmeyi RunService ile başlatır, kısa bir bilgi gösterir ve kapanır.
package com.batu.androcuts;
import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.widget.Toast;
import org.json.JSONObject;
/** Ana ekran kısayolunun hedefi: görünmeden kestirmeyi başlatır ve kapanır. */
public class RunActivity extends Activity {
    /** Kısayol Intent'inin eylemi (ShortcutManager kısayolları bir eylem ister). */
    public static final String ACTION = "com.batu.androcuts.RUN";
    /** Toast metni seçili dilde çıksın. */
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(AppPrefs.wrap(base)); }
    /** Kısayoldaki id'li kestirme hâlâ varsa çalıştırır; silinmişse hiçbir şey yapmaz. Her durumda kapanır. */
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        JSONObject o = Auto.find(this, getIntent().getIntExtra("id", -1));
        if (o != null) {
            Auto.start(this, o.optInt("id"));
            Toast.makeText(this, getString(R.string.running, o.optString("name")), Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
