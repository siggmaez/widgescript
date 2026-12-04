package com.widgescript;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

/** Общие цвета и заготовки элементов интерфейса. */
final class Ui {

    static final int BG = 0xFF0F1117;
    static final int SURFACE = 0xFF1A1D27;
    static final int SURFACE2 = 0xFF252A38;
    static final int ACCENT = 0xFF7C5CFF;
    static final int ACCENT2 = 0xFF22D3EE;
    static final int TEXT = 0xFFE6E8F0;
    static final int MUTED = 0xFF8A90A6;

    private Ui() {
    }

    static int dp(Context c, int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static GradientDrawable rounded(int color, int radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    static TextView text(Context c, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** Кнопка-таблетка на тёмной подложке. */
    static TextView flatButton(Context c, String label, int color) {
        TextView b = text(c, label, 14, color, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        b.setBackground(rounded(SURFACE2, 10, c));
        return b;
    }
}
