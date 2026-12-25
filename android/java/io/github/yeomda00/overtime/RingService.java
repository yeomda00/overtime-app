package io.github.yeomda00.overtime;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** 알람 소리와 진동. 끄거나 미룰 때까지 울리고, 10분 동안 반응이 없으면 5분 뒤 다시 울린다(최대 3번). */
public class RingService extends Service {
    static final String STOP = "stop", SNOOZE = "snooze";
    static final long RING = 10 * 60_000L, PAUSE = 5 * 60_000L;
    static volatile boolean ringing;
    static String label = "";
    private static PowerManager.WakeLock lock;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private int count, oldVolume = -1;

    static synchronized void hold(Context c) {
        if (lock == null) {
            lock = c.getApplicationContext().getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "overtime:ring");
            lock.setReferenceCounted(false);
        }
        lock.acquire(RING + 60_000L);
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String a = i == null ? null : i.getAction();
        if (STOP.equals(a)) { finishRing(); return START_NOT_STICKY; }
        if (SNOOZE.equals(a)) {
            if (ringing) Alarms.again(this, System.currentTimeMillis() + PAUSE, label, 0);
            finishRing();
            return START_NOT_STICKY;
        }
        label = i == null || i.getStringExtra("label") == null ? "" : i.getStringExtra("label");
        count = i == null ? 0 : i.getIntExtra("count", 0);
        hold(this);
        Notification n = notification();
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(1, n);
        if (!ringing) { ringing = true; sound(); }
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(() -> {
            if (count < 3) Alarms.again(this, System.currentTimeMillis() + PAUSE, label, count + 1);
            finishRing();
        }, RING);
        return START_REDELIVER_INTENT;
    }

    private PendingIntent action(String a, int code) {
        return PendingIntent.getService(this, code, new Intent(this, RingService.class).setAction(a), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification notification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel("ring", "알람", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null); // 소리는 아래 sound()가 직접 낸다.
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
        PendingIntent full = PendingIntent.getActivity(this, 3, new Intent(this, RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(this, "ring").setSmallIcon(R.drawable.ic_alarm).setColor(0xFF0C9F66)
            .setContentTitle("일어날 시간이에요").setContentText(label).setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setContentIntent(full).setFullScreenIntent(full, true)
            .addAction(new Notification.Action.Builder(null, "5분 뒤 다시", action(SNOOZE, 5)).build())
            .addAction(new Notification.Action.Builder(null, "끄기", action(STOP, 4)).build());
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return b.build();
    }

    private void sound() {
        AudioManager am = getSystemService(AudioManager.class);
        try { // 알람 음량이 너무 작으면 최대의 70%까지 올리고, 끝나면 되돌린다.
            int now = am.getStreamVolume(AudioManager.STREAM_ALARM), want = Math.round(am.getStreamMaxVolume(AudioManager.STREAM_ALARM) * .7f);
            if (now < want) { oldVolume = now; am.setStreamVolume(AudioManager.STREAM_ALARM, want, 0); }
        } catch (Exception e) { oldVolume = -1; }
        Uri beep = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.beep);
        Uri tone = null;
        try { tone = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM); } catch (Exception e) { /* 기본음으로 */ }
        if (tone == null || !play(tone)) play(beep);
        getSystemService(Vibrator.class).vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 500}, 0),
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
    }

    private boolean play(Uri u) {
        MediaPlayer m = new MediaPlayer();
        try {
            m.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            m.setDataSource(this, u);
            m.setLooping(true);
            m.prepare();
            m.start();
            player = m;
            return true;
        } catch (Exception e) { m.release(); return false; }
    }

    private void finishRing() {
        handler.removeCallbacksAndMessages(null);
        if (ringing) {
            ringing = false;
            if (player != null) { try { player.stop(); } catch (Exception e) { /* 이미 멈춤 */ } player.release(); player = null; }
            getSystemService(Vibrator.class).cancel();
            if (oldVolume >= 0) { try { getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_ALARM, oldVolume, 0); } catch (Exception e) { /* 무시 */ } oldVolume = -1; }
        }
        RingActivity.close();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
        if (lock != null && lock.isHeld()) lock.release();
    }

    @Override public void onDestroy() { if (ringing) finishRing(); super.onDestroy(); }
}
