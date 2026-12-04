package com.widgescript;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;
import java.util.List;

/** Главный экран: список виджетов карточками, кнопка «+» для нового. */
public class MainActivity extends Activity {

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private WidgetStore store;
    private LinearLayout list;
    private TextView subtitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new WidgetStore(this);
        store.installExamplesIfMissing();
        getWindow().setStatusBarColor(Ui.BG);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 48), Ui.dp(this, 20), 0);

        col.addView(Ui.text(this, "WidgeScript", 28, Ui.TEXT, true));
        subtitle = Ui.text(this, "", 14, Ui.MUTED, false);
        subtitle.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 18));
        col.addView(subtitle);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, Ui.dp(this, 100));
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));

        TextView fab = Ui.text(this, "+", 30, 0xFFFFFFFF, false);
        fab.setGravity(Gravity.CENTER);
        fab.setBackground(Ui.oval(Ui.ACCENT));
        fab.setOnClickListener(v -> askNewWidget());
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                Ui.dp(this, 60), Ui.dp(this, 60), Gravity.BOTTOM | Gravity.END);
        fp.setMargins(0, 0, Ui.dp(this, 24), Ui.dp(this, 24));
        root.addView(fab, fp);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        list.removeAllViews();
        List<String> ids = store.listIds();
        Collections.sort(ids);
        subtitle.setText(ids.isEmpty() ? "Виджетов пока нет" : "Виджетов: " + ids.size());
        if (ids.isEmpty()) {
            TextView empty = Ui.text(this, "Нажмите «+», чтобы создать первый виджет", 15, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 40), 0, 0);
            list.addView(empty, new LinearLayout.LayoutParams(MATCH, WRAP));
            return;
        }
        for (String id : ids) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
            lp.setMargins(0, 0, 0, Ui.dp(this, 12));
            list.addView(card(id), lp);
        }
    }

    private View card(final String id) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(this, 14);
        card.setPadding(p, p, p, p);
        card.setBackground(Ui.rounded(Ui.SURFACE, 16, this));

        String name = store.readName(id);
        TextView badge = Ui.text(this, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(),
                18, 0xFFFFFFFF, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.rounded(Ui.ACCENT, 12, this));
        card.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 8), 0);
        TextView title = Ui.text(this, name, 16, Ui.TEXT, true);
        title.setSingleLine(true);
        info.addView(title);
        info.addView(Ui.text(this, id, 12, Ui.MUTED, false));
        card.addView(info, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView run = Ui.flatButton(this, "▶", Ui.ACCENT2);
        run.setOnClickListener(v -> openWidget(id));
        card.addView(run);

        card.setOnClickListener(v -> openEditor(id));
        card.setOnLongClickListener(v -> {
            confirmDelete(id);
            return true;
        });
        return card;
    }

    private void openWidget(String id) {
        startActivity(new Intent(this, WidgetActivity.class).putExtra(WidgetActivity.EXTRA_ID, id));
    }

    private void openEditor(String id) {
        startActivity(new Intent(this, EditorActivity.class).putExtra(EditorActivity.EXTRA_ID, id));
    }

    private void confirmDelete(String id) {
        new AlertDialog.Builder(this)
                .setTitle("Удалить виджет?")
                .setMessage(store.readName(id) + " (" + id + ")")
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
                    openEditor(id);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}
