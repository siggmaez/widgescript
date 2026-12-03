package com.widgescript;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.RemoteViews;

import java.io.File;

/**
 * Рисует виджет WidgeScript в картинку и отдаёт её домашнему экрану.
 * WebView создаётся вне экрана, после загрузки страницы снимается её содержимое.
 */
class WidgetRenderer {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** Сколько ждать, пока JS страницы нарисует содержимое, мс. */
    private static final long SETTLE_MS = 500;
    /** Если страница не загрузилась за это время, снимаем что есть, мс. */
    private static final long TIMEOUT_MS = 6000;

    static void render(final Context ctx, final AppWidgetManager mgr, final int appWidgetId,
                       final String widgetId, final int wPx, final int hPx) {
        final WebView web = new WebView(ctx);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new WidgetActivity.Bridge(ctx, widgetId), "ws");

        web.measure(View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY));
        web.layout(0, 0, wPx, hPx);

        final boolean[] done = {false};
        final Runnable capture = () -> {
            if (done[0]) return;
            done[0] = true;
            try {
                Bitmap bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888);
                web.draw(new Canvas(bmp));
                RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_home);
                rv.setImageViewBitmap(R.id.widget_image, bmp);
                rv.setViewVisibility(R.id.widget_hint, View.GONE);
                rv.setOnClickPendingIntent(R.id.widget_root,
                        WidgetProvider.openIntent(ctx, widgetId, appWidgetId));
                mgr.updateAppWidget(appWidgetId, rv);
            } finally {
                web.destroy();
            }
        };

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                MAIN.postDelayed(capture, SETTLE_MS);
            }
        });
        MAIN.postDelayed(capture, TIMEOUT_MS);

        File index = new File(new WidgetStore(ctx).dirOf(widgetId), "index.html");
        web.loadUrl("file://" + index.getAbsolutePath());
    }
}
