package io.github.yeomda00.overtime;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;

/** 웹 화면을 보여주고, 알람 기능(window.AlarmApp)을 연결한다. 화면은 웹 주소에서 받아 늘 최신이다. */
public class MainActivity extends Activity {
    static final String HOME = "https://yeomda00.github.io/overtime-app/";
    private WebView web;
    private volatile String incoming = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Alarms.schedule(this);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.bg));
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setTextZoom(100); // 휴대폰 글자 크기 설정에 배치가 틀어지지 않게 한다.
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (r.getUrl().toString().startsWith(HOME)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) { /* 열 앱이 없음 */ }
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadDataWithBaseURL(null, "<meta name=viewport content='width=device-width'><meta name=color-scheme content='light dark'>"
                    + "<body style='font:20px sans-serif;padding:80px 24px;word-break:keep-all'><h2>인터넷에 연결해 주세요</h2><p>처음 한 번은 인터넷이 필요해요. 이미 맞춰둔 알람은 그대로 울려요.</p>"
                    + "<a style='display:block;background:#0c9f66;color:#fff;padding:18px;border-radius:18px;text-align:center;text-decoration:none' href='" + HOME + "'>다시 열기</a>", "text/html", "utf-8", null);
            }
        });
        web.addJavascriptInterface(new Bridge(), "AlarmApp");
        setContentView(web);
        take(getIntent());
        web.loadUrl(HOME);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != 0)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    private void take(Intent i) {
        Uri u = i == null ? null : i.getData();
        if (u != null && "overtimealarm".equals(u.getScheme()) && u.getQueryParameter("d") != null) {
            incoming = u.getQueryParameter("d");
            i.setData(null);
        }
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        take(i);
        web.evaluateJavascript("window.appImport&&appImport()", null);
    }

    @Override protected void onResume() {
        super.onResume();
        if (RingService.ringing) startActivity(new Intent(this, RingActivity.class));
        web.evaluateJavascript("window.appResume&&appResume()", null);
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        web.evaluateJavascript("window.appResume&&appResume()", null);
    }

    @Override public void onBackPressed() {
        web.evaluateJavascript("!!(window.appBack&&appBack())", v -> { if (!"true".equals(v)) moveTaskToBack(true); });
    }

    private boolean notif() { return getSystemService(NotificationManager.class).areNotificationsEnabled(); }
    private boolean exact() { return Build.VERSION.SDK_INT < 31 || getSystemService(AlarmManager.class).canScheduleExactAlarms(); }
    private boolean full() { return Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent(); }
    private boolean battery() { return getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()); }

    class Bridge {
        /** 성공하면 다음 알람 시각(밀리초, 없으면 0), 실패하면 -1. */
        @JavascriptInterface public String setAlarms(String json) {
            try { Alarms.save(MainActivity.this, json); return String.valueOf(Alarms.schedule(MainActivity.this)); }
            catch (Exception e) { return "-1"; }
        }
        @JavascriptInterface public String status() {
            try { return new JSONObject().put("notif", notif()).put("exact", exact()).put("full", full()).put("battery", battery()).toString(); }
            catch (Exception e) { return "{}"; }
        }
        @JavascriptInterface public void test() {
            Alarms.again(MainActivity.this, System.currentTimeMillis() + 10_000, "시험 알람", 3);
        }
        @JavascriptInterface public void copy(String s) {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("근무 기록", s));
        }
        @JavascriptInterface public String takeImport() { String s = incoming; incoming = ""; return s; }
        @JavascriptInterface public void fix(String what) {
            Uri me = Uri.parse("package:" + getPackageName());
            Intent i;
            if (what.equals("exact") && Build.VERSION.SDK_INT >= 31) i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, me);
            else if (what.equals("full") && Build.VERSION.SDK_INT >= 34) i = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, me);
            else if (what.equals("battery")) i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me);
            else i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            runOnUiThread(() -> {
                try { startActivity(i); }
                catch (Exception e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me)); }
            });
        }
    }
}
