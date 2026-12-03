package com.widgescript;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Экран, который открывается при добавлении виджета на домашний экран: выбор виджета WidgeScript. */
public class WidgetConfigActivity extends Activity {

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private final List<String> ids = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);

        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            appWidgetId = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID);
        }
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        WidgetStore store = new WidgetStore(this);
        ids.addAll(store.listIds());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        TextView title = new TextView(this);
        title.setText("Какой виджет показать?");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setPadding(0, 0, 0, 16);
        root.addView(title);

        if (ids.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Виджетов пока нет. Создайте их в приложении WidgeScript.");
            root.addView(empty);
        } else {
            List<String> names = new ArrayList<>();
            for (String id : ids) names.add(store.readName(id) + "  (" + id + ")");
            ListView list = new ListView(this);
            list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names));
            list.setOnItemClickListener((AdapterView<?> p, android.view.View v, int pos, long rowId) ->
                    choose(ids.get(pos)));
            root.addView(list, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        setContentView(root);
    }

    private void choose(String widgetId) {
        WidgetProvider.bind(this, appWidgetId, widgetId);
        WidgetProvider.update(this, AppWidgetManager.getInstance(this), appWidgetId);
        Intent result = new Intent();
        result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, result);
        finish();
    }
}
