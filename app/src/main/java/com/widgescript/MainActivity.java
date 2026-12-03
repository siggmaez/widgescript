package com.widgescript;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Главный экран: список виджетов, запуск, редактирование файлов.
 */
public class MainActivity extends Activity {

    private WidgetStore store;
    private LinearLayout root;
    private ListView list;
    private ArrayAdapter<String> adapter;
    private final List<String> ids = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new WidgetStore(this);
        store.installExamplesIfMissing();

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        TextView title = new TextView(this);
        title.setText("WidgeScript");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setPadding(0, 0, 0, 16);
        root.addView(title);

        Button create = new Button(this);
        create.setText("+ Новый виджет");
        create.setOnClickListener(v -> askNewWidget());
        root.addView(create, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> openWidget(ids.get(pos)));
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            showWidgetMenu(ids.get(pos));
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        ids.clear();
        adapter.clear();
        for (String id : store.listIds()) {
            ids.add(id);
            adapter.add(store.readName(id) + "  (" + id + ")");
        }
        adapter.notifyDataSetChanged();
    }

    private void openWidget(String id) {
        Intent i = new Intent(this, WidgetActivity.class);
        i.putExtra(WidgetActivity.EXTRA_ID, id);
        startActivity(i);
    }

    private void showWidgetMenu(String id) {
        new AlertDialog.Builder(this)
                .setTitle(store.readName(id))
                .setItems(new String[]{"Запустить", "Редактировать", "Удалить"}, (d, which) -> {
                    if (which == 0) openWidget(id);
                    else if (which == 1) editWidget(id);
                    else confirmDelete(id);
                })
                .show();
    }

    private void confirmDelete(String id) {
        new AlertDialog.Builder(this)
                .setMessage("Удалить виджет " + id + "?")
                .setPositiveButton("Удалить", (d, w) -> {
                    store.delete(id);
                    reload();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void askNewWidget() {
        EditText input = new EditText(this);
        input.setHint("id, например my-clock");
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
                .setTitle("Новый виджет")
                .setView(input)
                .setPositiveButton("Создать", (d, w) -> {
                    String id = input.getText().toString().trim();
                    if (!id.matches("[a-zA-Z0-9_-]{1,40}")) {
                        Toast.makeText(this, "Только латиница, цифры, - и _", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (store.exists(id)) {
                        Toast.makeText(this, "Такой уже есть", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    store.createBlank(id);
                    reload();
                    editWidget(id);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private static final String[] FILES = {"index.html", "style.css", "script.js"};

    /** Редактор: выбор файла, поле текста, сохранение. */
    private void editWidget(String id) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 24, 24, 24);

        EditText editor = new EditText(this);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setTypeface(android.graphics.Typeface.MONOSPACE);
        editor.setText(store.readFile(id, FILES[0]));

        final String[] current = {FILES[0]};

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        for (String f : FILES) {
            Button b = new Button(this);
            b.setText(f);
            b.setOnClickListener(v -> {
                store.writeFile(id, current[0], editor.getText().toString());
                current[0] = f;
                editor.setText(store.readFile(id, f));
            });
            tabs.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        Button save = new Button(this);
        save.setText("Сохранить и открыть");
        save.setOnClickListener(v -> {
            store.writeFile(id, current[0], editor.getText().toString());
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
            openWidget(id);
        });

        box.addView(tabs);
        box.addView(editor, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        box.addView(save);

        new AlertDialog.Builder(this)
                .setTitle("Редактор: " + id)
                .setView(box)
                .setPositiveButton("Сохранить", (d, w) ->
                        store.writeFile(id, current[0], editor.getText().toString()))
                .setNegativeButton("Закрыть", null)
                .show();
    }
}
