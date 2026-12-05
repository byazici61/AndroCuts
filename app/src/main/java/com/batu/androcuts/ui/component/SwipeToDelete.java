package com.batu.androcuts.ui.component;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import com.batu.androcuts.R;
import static com.batu.androcuts.ui.Ui.*;

/** İçeriği sağdan sola kaydırınca arkasından çöp kutusu çıkar; ona basınca onDelete çalışır. Açıkken içeriğe dokunmak kapatır. */
public class SwipeToDelete extends FrameLayout {
    private final View content;
    private final ImageView trash;
    private final int reveal, slop; // reveal: kartın kayacağı mesafe = çöp kutusu + aradaki boşluk
    private float downX, downY, startTx;
    private boolean dragging, open;

    public SwipeToDelete(Context c, View content, String deleteDesc, Runnable onDelete) {
        super(c);
        this.content = content;
        int trashW = dp(c, 76);
        reveal = trashW + dp(c, 10);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        trash = icon(c, R.drawable.ic_delete, R.color.tehlikeUzeri, deleteDesc, v -> { close(); onDelete.run(); });
        trash.setBackground(shape(c, GradientDrawable.RECTANGLE, R.color.tehlike, 16));
        trash.setScaleType(ImageView.ScaleType.FIT_CENTER);
        trash.setPadding(dp(c, 23), 0, dp(c, 23), 0); // 30dp simge
        trash.setVisibility(INVISIBLE); // kartın yuvarlak köşelerinden sızmasın
        addView(trash, new LayoutParams(trashW, -1, Gravity.END));
        addView(content, new LayoutParams(-1, -2));
    }

    public boolean isOpen() { return open; }

    public void close() { settle(false); }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX(); downY = e.getY(); startTx = content.getTranslationX(); dragging = false;
                return open && e.getX() < getWidth() - reveal; // açıkken karta dokunuş: düzenleme yerine kapat
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX;
                if (!dragging && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(e.getY() - downY)) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true); // dikey kaydırma araya girmesin
                    content.cancelLongPress();
                    content.setPressed(false);
                }
                return dragging;
        }
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(e.getX() - downX) > slop) dragging = true;
                if (dragging) move(Math.max(-reveal, Math.min(0, startTx + e.getX() - downX)));
                return true;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                settle(dragging ? content.getTranslationX() < -reveal / 2f : false);
                dragging = false;
                return true;
        }
        return true;
    }

    private void move(float tx) {
        content.setTranslationX(tx);
        trash.setVisibility(tx < 0 ? VISIBLE : INVISIBLE);
    }

    private void settle(boolean toOpen) {
        open = toOpen;
        if (toOpen) trash.setVisibility(VISIBLE);
        content.animate().translationX(toOpen ? -reveal : 0).setDuration(150)
                .withEndAction(() -> move(content.getTranslationX())).start();
    }
}
