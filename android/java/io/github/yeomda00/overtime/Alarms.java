package io.github.yeomda00.overtime;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.json.JSONArray;
import org.json.JSONObject;

/** 웹 화면이 계산해 준 알람 목록을 보관하고, 그중 가장 가까운 하나를 안드로이드에 예약한다. */
final class Alarms {
    static final long GRACE = 15 * 60_000L; // 재부팅 중에 지나간 알람은 15분 안이면 바로 울린다.

    /** 잠금 해제 전에도 읽을 수 있는 저장소. */
    static SharedPreferences prefs(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences("alarms", Context.MODE_PRIVATE);
    }

    /** json: [{"t":"2026-12-26T04:00","label":"6시 출근"}, ...] 잘못된 목록이면 예외를 던지고 기존 예약을 지킨다. */
    static void save(Context c, String json) throws Exception {
        JSONArray a = new JSONArray(json);
        for (int i = 0; i < a.length(); i++) millis(a.getJSONObject(i).getString("t"));
        prefs(c).edit().putString("list", json).commit();
        schedule(c);
    }

    static long millis(String local) {
        return LocalDateTime.parse(local).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    static synchronized long schedule(Context c) {
        SharedPreferences p = prefs(c);
        long now = System.currentTimeMillis(), last = Math.min(p.getLong("fired", 0), now);
        long floor = Math.max(last, now - GRACE), best = Long.MAX_VALUE;
        String label = "";
        try {
            JSONArray a = new JSONArray(p.getString("list", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long t = millis(o.getString("t"));
                if (t > floor && t < best) { best = t; label = o.optString("label"); }
            }
        } catch (Exception e) { android.util.Log.e("overtime", "bad list", e); }
        int count = 0;
        boolean extra = false;
        long again = p.getLong("again", 0);
        if (again > now - GRACE && again > 0 && again < best) {
            best = again; label = p.getString("againLabel", ""); count = p.getInt("againCount", 0); extra = true;
        }
        AlarmManager am = c.getSystemService(AlarmManager.class);
        Intent i = new Intent(c, AlarmReceiver.class).putExtra("t", best).putExtra("label", label)
            .putExtra("count", count).putExtra("extra", extra);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (best == Long.MAX_VALUE) { am.cancel(pi); return 0; }
        PendingIntent show = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try { am.setAlarmClock(new AlarmManager.AlarmClockInfo(best, show), pi); }
        catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, best, pi); }
        android.util.Log.i("overtime", "next " + best + " " + label);
        return best;
    }

    /** 다시 울림(또는 시험 울림)을 예약한다. */
    static void again(Context c, long at, String label, int count) {
        prefs(c).edit().putLong("again", at).putString("againLabel", label).putInt("againCount", count).commit();
        schedule(c);
    }
}
