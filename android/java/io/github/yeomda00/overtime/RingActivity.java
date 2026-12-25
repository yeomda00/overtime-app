package io.github.yeomda00.overtime;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

/** 잠금 화면 위에 뜨는 알람 화면. */
public class RingActivity extends Activity {
    private static RingActivity current;

    static void close() { if (current != null) current.finish(); }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!RingService.ringing) { finish(); return; }
        current = this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT < 27) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        int ink = getColor(R.color.ink), green = getColor(R.color.green);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(48), dp(24), dp(40));
        box.setBackgroundColor(getColor(R.color.bg));
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("a h:mm"); clock.setFormat24Hour("H:mm");
        clock.setTextSize(56); clock.setTypeface(Typeface.DEFAULT_BOLD); clock.setTextColor(ink); clock.setGravity(Gravity.CENTER);
        TextView text = new TextView(this);
        text.setText("일어날 시간이에요\n" + RingService.label);
        text.setTextSize(24); text.setTextColor(ink); text.setGravity(Gravity.CENTER); text.setPadding(0, dp(16), 0, 0);
        View top = new View(this), mid = new View(this);
        box.addView(top, new LinearLayout.LayoutParams(1, 0, 1));
        box.addView(clock, new LinearLayout.LayoutParams(-1, -2));
        box.addView(text, new LinearLayout.LayoutParams(-1, -2));
        box.addView(mid, new LinearLayout.LayoutParams(1, 0, 1));
        box.addView(button("끄기", green, 0xFFFFFFFF, green, RingService.STOP), row(96));
        box.addView(button("5분 뒤 다시", 0, ink, green, RingService.SNOOZE), row(72));
        setContentView(box);
    }

    private LinearLayout.LayoutParams row(int h) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(h));
        p.topMargin = dp(14);
        return p;
    }

    private Button button(String t, int fill, int ink, int line, String action) {
        Button b = new Button(this);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(22)); g.setColor(fill); g.setStroke(dp(3), line);
        b.setBackground(g); b.setBackgroundTintList((ColorStateList) null); b.setStateListAnimator(null);
        b.setText(t); b.setTextSize(26); b.setTextColor(ink); b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setOnClickListener(v -> { startService(new Intent(this, RingService.class).setAction(action)); finish(); });
        return b;
    }

    @Override public void onBackPressed() { /* 실수로 닫히지 않게 한다. 버튼으로만 끈다. */ }

    @Override protected void onDestroy() { if (current == this) current = null; super.onDestroy(); }
}
