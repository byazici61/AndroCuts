package com.batu.otomasyon.ui.screen;

import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import com.batu.otomasyon.*;
import com.batu.otomasyon.ui.Screen;
import com.batu.otomasyon.ui.component.*;
import org.json.JSONArray;
import static com.batu.otomasyon.ui.Ui.*;

/** Ana sayfa: izin uyarısı + kestirme listesi + yeni ekleme butonu. */
public class HomeScreen extends Screen {
    private LinearLayout list;
    private PermissionBanner banner;

    public HomeScreen(MainActivity act) { super(act); }

    @Override public View build() {
        LinearLayout root = vbox(act);
        root.setPadding(dp(act, 16), dp(act, 8), dp(act, 16), dp(act, 96)); // altta yuvarlak butona yer
        TextView title = text(act, act.getString(R.string.app_name), 26, R.color.yazi);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(dp(act, 4), dp(act, 20), 0, dp(act, 12));
        root.addView(title);
        banner = new PermissionBanner(act);
        root.addView(banner);
        list = vbox(act);
        root.addView(list);
        ScrollView sv = new ScrollView(act);
        sv.addView(root);

        FrameLayout frame = new FrameLayout(act);
        frame.addView(sv);
        frame.addView(new Fab(act, "+", act.getString(R.string.new_shortcut), v -> act.open(new EditScreen(act, null))), Fab.bottomEnd(act));
        return frame;
    }

    @Override public void onResume() {
        banner.refresh();
        list.removeAllViews();
        JSONArray a = Auto.load(act);
        for (int i = 0; i < a.length(); i++) {
            org.json.JSONObject o = a.optJSONObject(i);
            list.addView(new ShortcutCard(act, o, this::onResume, v -> act.open(new EditScreen(act, o))));
        }
    }
}
