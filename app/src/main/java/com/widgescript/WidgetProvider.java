package com.widgescript;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

/**
 * Виджет на домашнем экране. Для каждого экземпляра хранится id виджета WidgeScript.
 * Размер берётся из текущих параметров экрана, поэтому виджет подстраивается при изменении размера.
 */
public class WidgetProvider extends AppWidgetProvider {

    static final String PREFS = "widget_slots";

    static String widgetIdFor(Context ctx, int appWidgetId) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getString("w" + appWidgetId, null);
    }

    static void bind(Context ctx, int appWidgetId, String widgetId) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("w" + appWidgetId, widgetId).apply();
    }

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] appWidgetIds) {
        for (int id : appWidgetIds) update(ctx, mgr, id);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int appWidgetId, Bundle newOptions) {
        update(ctx, mgr, appWidgetId);
    }

    @Override
    public void onDeleted(Context ctx, int[] appWidgetIds) {
        SharedPreferences.Editor e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        for (int id : appWidgetIds) e.remove("w" + id);
        e.apply();
    }

    /** Перерисовать один экземпляр виджета под его текущий размер. */
    static void update(Context ctx, AppWidgetManager mgr, int appWidgetId) {
        String widgetId = widgetIdFor(ctx, appWidgetId);
        if (widgetId == null || !new WidgetStore(ctx).exists(widgetId)) {
            showHint(ctx, mgr, appWidgetId);
            return;
        }
        Bundle o = mgr.getAppWidgetOptions(appWidgetId);
        boolean portrait = ctx.getResources().getConfiguration().orientation
                != Configuration.ORIENTATION_LANDSCAPE;
        int wDp = portrait ? o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
                : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 250);
        int hDp = portrait ? o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)
                : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110);
        float d = ctx.getResources().getDisplayMetrics().density;
        WidgetRenderer.render(ctx, mgr, appWidgetId, widgetId,
                Math.max(1, Math.round(wDp * d)), Math.max(1, Math.round(hDp * d)));
    }

    /** Перерисовать все экземпляры виджета с данным id, например после сохранения в редакторе. */
    static void refreshFor(Context ctx, String widgetId) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetProvider.class));
        for (int id : ids) {
            if (widgetId.equals(widgetIdFor(ctx, id))) update(ctx, mgr, id);
        }
    }

    /** Пока виджет не выбран: подсказка, нажатие открывает выбор. */
    private static void showHint(Context ctx, AppWidgetManager mgr, int appWidgetId) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_home);
        rv.setViewVisibility(R.id.widget_hint, View.VISIBLE);
        Intent cfg = new Intent(ctx, WidgetConfigActivity.class);
        cfg.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        cfg.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(ctx, appWidgetId, cfg,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.widget_root, pi);
        mgr.updateAppWidget(appWidgetId, rv);
    }

    /** Нажатие на виджет открывает его на весь экран. */
    static PendingIntent openIntent(Context ctx, String widgetId, int appWidgetId) {
        Intent i = new Intent(ctx, WidgetActivity.class);
        i.putExtra(WidgetActivity.EXTRA_ID, widgetId);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, appWidgetId, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
