package com.cart3r.gamespace;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return true; // only the bundled page may use the bridge
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    }

    class Bridge {
        @JavascriptInterface public String apps() {
            JSONArray list = new JSONArray();
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo r : getPackageManager().queryIntentActivities(i, 0)) {
                String pkg = r.activityInfo.packageName;
                if (pkg.equals(getPackageName())) continue;
                try {
                    list.put(new JSONObject().put("pkg", pkg)
                            .put("name", r.loadLabel(getPackageManager()).toString()));
                } catch (Exception ignored) { }
            }
            return list.toString();
        }

        @JavascriptInterface public void launch(String pkg) {
            runOnUiThread(() -> {
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) startActivity(i);
                else Toast.makeText(MainActivity.this, "Aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show();
            });
        }

        @JavascriptInterface public void floating(boolean on) {
            runOnUiThread(() -> {
                Intent service = new Intent(MainActivity.this, FloatService.class);
                if (!on) { stopService(service); return; }
                if (!Settings.canDrawOverlays(MainActivity.this)) {
                    Toast.makeText(MainActivity.this, "Izinkan 'Tampil di atas aplikasi lain', lalu coba lagi", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                    return;
                }
                startForegroundService(service);
            });
        }
    }
}
