package com.widgescript;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.File;

/**
 * Показывает виджет в WebView. Из JS доступен объект `ws`:
 *   ws.now()            — текущее время в мс
 *   ws.get(key)         — прочитать значение (хранилище этого виджета)
 *   ws.set(key, value)  — записать значение
 *   ws.log(text)        — вывести в лог Android (logcat, тег WidgeScript)
 */
public class WidgetActivity extends Activity {

    public static final String EXTRA_ID = "id";

    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String id = getIntent().getStringExtra(EXTRA_ID);
        WidgetStore store = new WidgetStore(this);
        setTitle(store.readName(id));

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(this, id), "ws");

        setContentView(web);
        web.loadUrl("file://" + new File(store.dirOf(id), "index.html").getAbsolutePath());
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    public static class Bridge {
        private final SharedPreferences prefs;

        Bridge(Context ctx, String id) {
            prefs = ctx.getSharedPreferences("widget_" + id, Context.MODE_PRIVATE);
        }

        @JavascriptInterface
        public long now() {
            return System.currentTimeMillis();
        }

        @JavascriptInterface
        public String get(String key) {
            return prefs.getString(key, null);
        }

        @JavascriptInterface
        public void set(String key, String value) {
            prefs.edit().putString(key, value).apply();
        }

        @JavascriptInterface
        public void log(String text) {
            android.util.Log.i("WidgeScript", String.valueOf(text));
        }
    }
}
