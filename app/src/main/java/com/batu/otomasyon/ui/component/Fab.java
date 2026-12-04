package com.batu.otomasyon.ui.component;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import com.batu.otomasyon.R;
import static com.batu.otomasyon.ui.Ui.*;

/** Yuvarlak, yüzen eylem butonu. */
public class Fab extends TextView {
    public Fab(Context c, String symbol, String description, View.OnClickListener onClick) {
        super(c);
        setText(symbol);
        setTextSize(30);
        setGravity(Gravity.CENTER);
        setTextColor(c.getColor(R.color.vurguUzeri));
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
