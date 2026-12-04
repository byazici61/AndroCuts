package com.batu.otomasyon;

import android.app.Activity;
import android.os.Bundle;
import com.batu.otomasyon.ui.Screen;
import com.batu.otomasyon.ui.screen.HomeScreen;
import java.util.ArrayDeque;

/** Sayfa yığınını tutan tek Activity; içerik ui/screen altındaki Screen'lerden gelir. */
public class MainActivity extends Activity {
    private final ArrayDeque<Screen> stack = new ArrayDeque<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        stack.push(new HomeScreen(this));
        setContentView(stack.peek().build()); // veriyi onResume dolduruyor
    }

    @Override protected void onResume() {
        super.onResume();
        Auto.scheduleAll(this); // ilk kurulumda örnekler de zamanlansın
        stack.peek().onResume();
    }

    public void open(Screen s) {
        stack.push(s);
        show(s);
    }

    @Override public void onBackPressed() {
        if (stack.size() > 1) { stack.pop(); show(stack.peek()); }
        else super.onBackPressed();
    }

    private void show(Screen s) {
        setContentView(s.build());
        s.onResume();
    }
}
