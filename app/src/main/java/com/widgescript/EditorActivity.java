package com.widgescript;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Редактор виджета: вкладки файлов, номера строк, подсветка синтаксиса,
 * автоотступ, панель символов для телефона и автосохранение.
 */
public class EditorActivity extends Activity {

    static final String EXTRA_ID = "id";
    static final String[] FILES = {"index.html", "style.css", "script.js", "manifest.json"};
    private static final String[] TAB_LABELS = {"HTML", "CSS", "JS", "JSON"};
    private static final String[] KEYS = {"<", ">", "/", "=", "\"", "'", "{", "}", "(", ")",
            "[", "]", ";", ":", ".", ",", "#", "tab"};

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private WidgetStore store;
    private String id;
    private int current = 0;
    private CodeEdit code;
    private TextView gutter;
    private final TextView[] tabViews = new TextView[FILES.length];
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autosave = this::saveCurrent;
    private boolean loading = false;
    private int newlineAt = -1;

    /** Поле ввода, которое сообщает о прокрутке, чтобы синхронно прокрутить номера строк. */
    static final class CodeEdit extends EditText {
        interface ScrollListener {
            void onScrolled(int y);
        }

        private ScrollListener listener;

        CodeEdit(Context c) {
            super(c);
        }

        void setScrollListener(ScrollListener l) {
            listener = l;
        }

        @Override
        protected void onScrollChanged(int h, int v, int oldH, int oldV) {
            super.onScrollChanged(h, v, oldH, oldV);
            if (listener != null) listener.onScrolled(v);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new WidgetStore(this);
        id = getIntent().getStringExtra(EXTRA_ID);
        if (id == null || !store.exists(id)) {
            finish();
            return;
        }
        getWindow().setStatusBarColor(Ui.BG);

        int pad = Ui.dp(this, 12);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        // Верхняя панель: назад, название, запуск
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(pad, Ui.dp(this, 32), pad, pad);
        TextView back = Ui.flatButton(this, "←", Ui.MUTED);
        back.setOnClickListener(v -> finish());
        TextView title = Ui.text(this, store.readName(id), 16, Ui.TEXT, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(pad, 0, pad, 0);
        TextView run = Ui.flatButton(this, "▶  Запуск", Ui.ACCENT2);
        run.setOnClickListener(v -> runWidget());
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1f));
        top.addView(run);
        root.addView(top);

        // Вкладки файлов
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setPadding(pad, 0, pad, pad);
        for (int i = 0; i < FILES.length; i++) {
            final int idx = i;
            TextView tab = Ui.text(this, TAB_LABELS[i], 13, Ui.TEXT, true);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            tab.setOnClickListener(v -> switchTo(idx));
            tabViews[i] = tab;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
            lp.setMargins(0, 0, Ui.dp(this, 6), 0);
            tabRow.addView(tab, lp);
        }
        root.addView(tabRow);

        // Номера строк и текст
        LinearLayout area = new LinearLayout(this);
        area.setOrientation(LinearLayout.HORIZONTAL);
        area.setBackground(Ui.rounded(Ui.SURFACE, 14, this));
        LinearLayout.LayoutParams areaLp = new LinearLayout.LayoutParams(MATCH, 0, 1f);
        areaLp.setMargins(pad, 0, pad, 0);

        gutter = Ui.text(this, "", 13, Ui.MUTED, false);
        gutter.setTypeface(Typeface.MONOSPACE);
        gutter.setGravity(Gravity.END);
        gutter.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));

        code = new CodeEdit(this);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        code.setTextColor(Ui.TEXT);
        code.setBackground(null);
        code.setGravity(Gravity.TOP | Gravity.START);
        code.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        code.setHorizontallyScrolling(true);
        code.setScrollListener(y -> gutter.scrollTo(0, y));
        code.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                newlineAt = (!loading && count == 1 && s.charAt(start) == '\n') ? start : -1;
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (!loading && newlineAt >= 0) {
                    int at = newlineAt;
                    newlineAt = -1;
                    autoIndent(e, at);
                }
                Highlighter.apply(e, FILES[current]);
                updateGutter();
                if (!loading) scheduleSave();
            }
        });

        area.addView(gutter, new LinearLayout.LayoutParams(WRAP, MATCH));
        area.addView(code, new LinearLayout.LayoutParams(0, MATCH, 1f));
        root.addView(area, areaLp);

        // Панель символов: нужных знаков для кода нет на телефонной клавиатуре
        HorizontalScrollView keysScroll = new HorizontalScrollView(this);
        keysScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout keys = new LinearLayout(this);
        keys.setPadding(pad, Ui.dp(this, 8), pad, pad);
        for (String k : KEYS) {
            final String ins = k.equals("tab") ? "  " : k;
            TextView key = Ui.flatButton(this, k, Ui.TEXT);
            key.setTypeface(Typeface.MONOSPACE);
            key.setOnClickListener(v -> insert(ins));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
            lp.setMargins(0, 0, Ui.dp(this, 6), 0);
            keys.addView(key, lp);
        }
        keysScroll.addView(keys);
        root.addView(keysScroll);

        setContentView(root);
        switchTo(0);
    }

    @Override
    protected void onPause() {
        saveCurrent();
        WidgetProvider.refreshFor(this, id);
        super.onPause();
    }

    private void switchTo(int i) {
        saveCurrent();
        current = i;
        loading = true;
        code.setText(store.readFile(id, FILES[i]));
        loading = false;
        code.setSelection(0);
        updateTabs();
    }

    private void updateTabs() {
        for (int i = 0; i < tabViews.length; i++) {
            boolean on = i == current;
            tabViews[i].setBackground(Ui.rounded(on ? Ui.ACCENT : Ui.SURFACE2, 10, this));
            tabViews[i].setTextColor(on ? 0xFFFFFFFF : Ui.MUTED);
        }
    }

    private void updateGutter() {
        CharSequence t = code.getText();
        int lines = 1;
        for (int i = 0; i < t.length(); i++) if (t.charAt(i) == '\n') lines++;
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= lines; i++) {
            if (i > 1) sb.append('\n');
            sb.append(i);
        }
        gutter.setText(sb);
    }

    /** Новая строка получает отступ предыдущей; после «{» добавляется ещё два пробела. */
    private void autoIndent(Editable e, int nl) {
        int ls = nl - 1;
        while (ls >= 0 && e.charAt(ls) != '\n') ls--;
        ls++;
        String prev = e.subSequence(ls, nl).toString();
        StringBuilder indent = new StringBuilder();
        for (int i = 0; i < prev.length() && (prev.charAt(i) == ' ' || prev.charAt(i) == '\t'); i++) {
            indent.append(prev.charAt(i));
        }
        String extra = prev.trim().endsWith("{") ? "  " : "";
        String ins = indent.toString() + extra;
        if (ins.isEmpty()) return;
        e.insert(nl + 1, ins);
        code.setSelection(nl + 1 + ins.length());
    }

    private void insert(String s) {
        int a = Math.max(0, code.getSelectionStart());
        int b = Math.max(0, code.getSelectionEnd());
        int lo = Math.min(a, b), hi = Math.max(a, b);
        code.getText().replace(lo, hi, s);
        code.setSelection(lo + s.length());
    }

    private void scheduleSave() {
        handler.removeCallbacks(autosave);
        handler.postDelayed(autosave, 800);
    }

    private void saveCurrent() {
        handler.removeCallbacks(autosave);
        if (code != null && store.exists(id)) {
            store.writeFile(id, FILES[current], code.getText().toString());
        }
    }

    private void runWidget() {
        saveCurrent();
        WidgetProvider.refreshFor(this, id);
        startActivity(new Intent(this, WidgetActivity.class).putExtra(WidgetActivity.EXTRA_ID, id));
    }
}
