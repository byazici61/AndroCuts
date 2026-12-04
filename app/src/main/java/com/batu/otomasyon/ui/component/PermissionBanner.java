package com.batu.otomasyon.ui.component;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;
import com.batu.otomasyon.*;
import org.json.JSONArray;

/** Kayıtlı kestirmelerin ihtiyaç duyduğu ama verilmemiş izinleri listeler; dokununca ilkini ister. Eksik yoksa gizlenir. */
public class PermissionBanner extends TextView {
    private static final int[] MISSING = {R.string.perm_admin, R.string.perm_overlay, R.string.perm_battery,
            R.string.perm_dnd, R.string.perm_settings, R.string.perm_access, R.string.perm_notify};
    private int first = -1;

    public PermissionBanner(Activity a) {
        super(a);
        setTextColor(a.getColor(R.color.soluk));
        setTextSize(13);
        setOnClickListener(v -> { if (first >= 0) Perms.open(a, first); });
    }

    public void refresh() {
        boolean[] need = new boolean[Perms.COUNT];
        JSONArray list = Auto.load(getContext());
        for (int i = 0; i < list.length(); i++) {
            need[Perms.BATTERY] = true;
            JSONArray steps = list.optJSONObject(i).optJSONArray("steps");
            for (int j = 0; steps != null && j < steps.length(); j++) {
                int p = Perms.forStep(steps.optString(j));
                if (p >= 0) need[p] = true;
            }
        }
        StringBuilder miss = new StringBuilder();
        first = -1;
        for (int p = 0; p < Perms.COUNT; p++)
            if (need[p] && !Perms.granted(getContext(), p)) {
                if (first < 0) first = p;
                miss.append(getContext().getString(MISSING[p])).append('\n');
            }
        setText(miss.length() == 0 ? "" : miss + getContext().getString(R.string.perm_fix));
        setVisibility(miss.length() == 0 ? View.GONE : View.VISIBLE);
    }
}
