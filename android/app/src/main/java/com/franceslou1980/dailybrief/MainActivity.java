package com.franceslou1980.dailybrief;

import android.app.Activity;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.provider.CalendarContract;
import org.json.JSONObject;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.webkit.WebViewAssetLoader;
import java.io.ByteArrayInputStream;

public final class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/assets/index.html";
    private WebView web;
    private static final int NOTIFICATION_PERMISSION = 55;
    private String pendingTime;

    private static boolean isLocal(Uri uri) {
        return "https".equals(uri.getScheme()) && HOST.equals(uri.getHost())
            && uri.getPath() != null && uri.getPath().startsWith("/assets/");
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) pendingTime = saved.getString("pendingTime");
        web = new WebView(this);
        setContentView(web);
        web.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            }
            return insets;
        });
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setSupportMultipleWindows(false);
        web.addJavascriptInterface(new LocalActions(), "DailyBriefAndroid");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                WebResourceResponse asset = isLocal(request.getUrl()) ? loader.shouldInterceptRequest(request.getUrl()) : null;
                return asset != null ? asset : new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", java.util.Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (isLocal(uri)) return false;
                if (request.isForMainFrame() && request.hasGesture() && ("https".equals(uri.getScheme()) || "mailto".equals(uri.getScheme()))) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
                    catch (ActivityNotFoundException ignored) { toast("No app can open this link."); }
                }
                return true;
            }
        });
        open(getIntent());
    }

    private void open(Intent intent) {
        web.loadUrl(HOME + (intent != null && intent.getBooleanExtra(BriefReminder.OPEN,false) ? "?daily=1" : ""));
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        open(intent);
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) refreshReminder();
    }

    private void refreshReminder() {
        web.evaluateJavascript("if(window.refreshDailyReminder)window.refreshDailyReminder()",null);
    }

    private void applyTime(String time) {
        BriefReminder.configure(this,Integer.parseInt(time.substring(0,2)),Integer.parseInt(time.substring(3)));
        refreshReminder();
    }

    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(request,permissions,results);
        if (request != NOTIFICATION_PERMISSION) return;
        if (pendingTime != null && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) applyTime(pendingTime);
        else toast("Daily notifications are off. You can allow them in Settings.");
        pendingTime = null;
        refreshReminder();
    }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    private final class LocalActions {
        @JavascriptInterface public String getReminder() {
            return "{\"enabled\":" + BriefReminder.enabled(MainActivity.this) + ",\"allowed\":" + BriefReminder.canNotify(MainActivity.this)
                + ",\"time\":" + JSONObject.quote(BriefReminder.time(MainActivity.this)) + "}";
        }
        @JavascriptInterface public void setReminder(String time) {
            if (time == null || !time.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]")) return;
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    && !getPreferences(MODE_PRIVATE).getBoolean("askedNotifications",false)) {
                    pendingTime = time;
                    getPreferences(MODE_PRIVATE).edit().putBoolean("askedNotifications",true).apply();
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION);
                } else if (!BriefReminder.canNotify(MainActivity.this)) {
                    toast("Allow Daily Brief notifications in Android Settings, then return to the app.");
                    Intent settings = Build.VERSION.SDK_INT >= 26
                       ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())
                       : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:"+getPackageName()));
                    try { startActivity(settings); } catch (ActivityNotFoundException ignored) { }
                } else applyTime(time);
            });
        }
        @JavascriptInterface public void disableReminder() {
            runOnUiThread(() -> { BriefReminder.disable(MainActivity.this); refreshReminder(); });
        }

        @JavascriptInterface public void addBillReminder(long when) {
            if (when <= System.currentTimeMillis()) return;
            runOnUiThread(() -> {
                Intent event = new Intent(Intent.ACTION_INSERT)
                    .setData(CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.Events.TITLE, "Review a bill in Daily Brief")
                    .putExtra(CalendarContract.Events.DESCRIPTION, "Open Daily Brief to review your upcoming bill. Set an alert in your calendar before saving.")
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, when)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, when + 600000L);
                try { startActivity(event); }
                catch (ActivityNotFoundException ignored) { toast("No calendar app is available. Use your daily notification to review upcoming bills."); }
            });
        }

        @JavascriptInterface public void copyText(String text) {
            if (text == null || text.length() > 5000) return;
            runOnUiThread(() -> {
                ClipboardManager clip = getSystemService(ClipboardManager.class);
                if (clip != null) clip.setPrimaryClip(ClipData.newPlainText("Daily Brief", text));
            });
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("pendingTime", pendingTime);
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        web.removeJavascriptInterface("DailyBriefAndroid");
        web.destroy();
        super.onDestroy();
    }
}

