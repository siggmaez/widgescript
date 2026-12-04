package com.widgescript;

import android.text.Editable;
import android.text.style.ForegroundColorSpan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Подсветка синтаксиса для HTML, CSS, JS и JSON. Простые регулярные выражения, порядок важен. */
final class Highlighter {

    static final int COMMENT = 0xFF6B7280;
    static final int STRING = 0xFFA3E635;
    static final int KEYWORD = 0xFFC084FC;
    static final int NUMBER = 0xFFFB923C;
    static final int TAG = 0xFF7DD3FC;
    static final int ATTR = 0xFFFDE68A;
    static final int PROP = 0xFF67E8F9;
    static final int SELECTOR = 0xFFF9A8D4;

    private static final String STRING_RE =
            "\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'|`[^`]*`";

    private static final class Rule {
        final Pattern p;
        final int color;
        final int group;

        Rule(String re, int color, int group) {
            this.p = Pattern.compile(re);
            this.color = color;
            this.group = group;
        }
    }

    private static final Rule[] HTML = {
            new Rule("</?[a-zA-Z][\\w-]*", TAG, 0),
            new Rule("\\s([a-zA-Z_:@-][\\w:.-]*)(?=\\s*=)", ATTR, 1),
            new Rule(STRING_RE, STRING, 0),
            new Rule("<!--[\\s\\S]*?-->", COMMENT, 0),
    };

    private static final Rule[] CSS = {
            new Rule("[^{}\\n;]+(?=\\{)", SELECTOR, 0),
            new Rule("([a-zA-Z-]+)\\s*(?=:)", PROP, 1),
            new Rule("-?\\b\\d+(?:\\.\\d+)?(?:px|em|rem|vh|vw|vmin|vmax|%|s|ms|deg)?", NUMBER, 0),
            new Rule(STRING_RE, STRING, 0),
            new Rule("/\\*[\\s\\S]*?\\*/", COMMENT, 0),
    };

    private static final Rule[] JS = {
            new Rule("\\b(?:const|let|var|function|return|if|else|for|while|do|switch|case|break|"
                    + "continue|class|extends|new|this|import|export|from|default|async|await|try|"
                    + "catch|finally|throw|typeof|instanceof|in|of|true|false|null|undefined)\\b", KEYWORD, 0),
            new Rule("\\b\\d+(?:\\.\\d+)?\\b", NUMBER, 0),
            new Rule(STRING_RE, STRING, 0),
            new Rule("//[^\\n]*|/\\*[\\s\\S]*?\\*/", COMMENT, 0),
    };

    private static final Rule[] JSON = {
            new Rule("-?\\b\\d+(?:\\.\\d+)?\\b", NUMBER, 0),
            new Rule(STRING_RE, STRING, 0),
    };

    private static final Rule[] NONE = new Rule[0];

    private Highlighter() {
    }

    private static Rule[] rulesFor(String file) {
        if (file.endsWith(".html")) return HTML;
        if (file.endsWith(".css")) return CSS;
        if (file.endsWith(".js")) return JS;
        if (file.endsWith(".json")) return JSON;
        return NONE;
    }

    /** Заново раскрашивает весь текст. Для файлов виджетов это быстро. */
    static void apply(Editable e, String file) {
        for (ForegroundColorSpan s : e.getSpans(0, e.length(), ForegroundColorSpan.class)) {
            e.removeSpan(s);
        }
        String text = e.toString();
        for (Rule r : rulesFor(file)) {
            Matcher m = r.p.matcher(text);
            while (m.find()) {
                int s = m.start(r.group);
                int end = m.end(r.group);
                if (s >= 0 && end > s) {
                    e.setSpan(new ForegroundColorSpan(r.color), s, end,
                            Editable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        }
    }
}
