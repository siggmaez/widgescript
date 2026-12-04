package com.widgescript;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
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
 * 1) WebView создаётся ровно под размер виджета, поэтому vw/vh и вёрстка совпадают с экраном.
 * 2) Пустые края страницы обрезаются автоматически.
 * 3) Содержимое вписывается в размер виджета с сохранением пропорций.
 */
class WidgetRenderer {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** Сколько ждать после загрузки страницы, чтобы JS успел отрисоваться, мс. */
    private static final long SETTLE_MS = 500;
    /** Если страница не загрузилась за это время, снимаем что есть, мс. */
    private static final long TIMEOUT_MS = 6000;
    /** Насколько цвет может отличаться от фона, чтобы считаться пустым. */
    private static final int BG_TOLERANCE = 24;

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
                Bitmap raw = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888);
                web.draw(new Canvas(raw));
                Bitmap fitted = fitInto(cropEdges(raw), wPx, hPx);
                RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_home);
                rv.setImageViewBitmap(R.id.widget_image, fitted);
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

    /** Обрезает однотонные края. Фон берётся из левого верхнего угла. */
    static Bitmap cropEdges(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int bg = src.getPixel(0, 0);
        int step = Math.max(1, Math.min(w, h) / 120);
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                if (differs(src.getPixel(x, y), bg)) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0) return src;
        minX = Math.max(0, minX - step);
        minY = Math.max(0, minY - step);
        maxX = Math.min(w - 1, maxX + step);
        maxY = Math.min(h - 1, maxY + step);
        return Bitmap.createBitmap(src, minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static boolean differs(int a, int b) {
        int dr = Math.abs(((a >> 16) & 0xFF) - ((b >> 16) & 0xFF));
        int dg = Math.abs(((a >> 8) & 0xFF) - ((b >> 8) & 0xFF));
        int db = Math.abs((a & 0xFF) - (b & 0xFF));
        int da = Math.abs((a >>> 24) - (b >>> 24));
        return dr + dg + db > BG_TOLERANCE || da > BG_TOLERANCE;
    }

    /** Вписывает картинку в tw x th с сохранением пропорций, по центру, прозрачный фон. */
    static Bitmap fitInto(Bitmap src, int tw, int th) {
        Bitmap out = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float scale = Math.min(tw / (float) src.getWidth(), th / (float) src.getHeight());
        float dw = src.getWidth() * scale;
        float dh = src.getHeight() * scale;
        float left = (tw - dw) / 2f;
        float top = (th - dh) / 2f;
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        c.drawBitmap(src, null, new RectF(left, top, left + dw, top + dh), p);
        return out;
    }
}
