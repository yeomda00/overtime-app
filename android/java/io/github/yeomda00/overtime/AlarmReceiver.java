package io.github.yeomda00.overtime;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        SharedPreferences.Editor e = Alarms.prefs(c).edit();
        if (i.getBooleanExtra("extra", false)) e.remove("again");
        else e.putLong("fired", i.getLongExtra("t", System.currentTimeMillis()));
        e.commit();
        RingService.hold(c);
        c.startForegroundService(new Intent(c, RingService.class)
            .putExtra("label", i.getStringExtra("label")).putExtra("count", i.getIntExtra("count", 0)));
        Alarms.schedule(c);
    }
}
