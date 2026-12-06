package com.batu.androcuts;
import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.widget.Toast;
import org.json.JSONObject;
/** Ana ekran kısayolunun hedefi: görünmeden kestirmeyi başlatır ve kapanır. */
public class RunActivity extends Activity {
    public static final String ACTION = "com.batu.androcuts.RUN";
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(AppPrefs.wrap(base)); }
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
