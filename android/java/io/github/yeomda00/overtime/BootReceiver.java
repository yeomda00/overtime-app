package io.github.yeomda00.overtime;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 재부팅, 앱 업데이트, 시간 변경 뒤에는 예약이 사라지거나 어긋나므로 다시 건다. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Alarms.schedule(c); }
}
