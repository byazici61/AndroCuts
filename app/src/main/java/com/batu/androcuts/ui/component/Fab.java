// Fab.java — Ana sayfanın sağ altındaki yuvarlak "+" (yeni kestirme) butonu.
package com.batu.androcuts.ui.component;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import com.batu.androcuts.R;
import static com.batu.androcuts.ui.Ui.*;

/** Yuvarlak, yüzen eylem butonu. */
public class Fab extends ImageView {
    /** icon: R.drawable simgesi; description: ekran okuyucunun okuyacağı ad; onClick: dokununca yapılacak iş. */
    public Fab(Context c, int icon, String description, View.OnClickListener onClick) {
        super(c);
        setImageResource(icon);
        setImageTintList(android.content.res.ColorStateList.valueOf(c.getColor(R.color.vurguUzeri)));
        setScaleType(ScaleType.CENTER);
        setBackground(shape(c, GradientDrawable.OVAL, R.color.vurgu, 0));
        setElevation(dp(c, 6));
        setContentDescription(description);
        setOnClickListener(onClick);
    }

    /** FrameLayout içinde sağ alt köşe yerleşimi. */
    public static FrameLayout.LayoutParams bottomEnd(Context c) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(c, 60), dp(c, 60), Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, dp(c, 24), dp(c, 24));
        return lp;
    }
}
