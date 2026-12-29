package com.crystalgui.style.animation;

import com.crystalgui.style.CssParsingUtil;
import java.util.function.Predicate;
import com.crystalgui.style.property.StyleValue;

import java.util.ArrayList;
import java.util.List;

/** The comma list every {@code animation-*} longhand holds, each item as written. */
public final class AnimationList extends StyleValue<List<String>> {

    private final Predicate<String> item;

    public AnimationList(String raw, Predicate<String> item) {
        super(raw);
        this.item = item;
    }

    @Override
    protected List<String> doCompute(String raw) {
        List<String> out = split(raw, ',');
        for (String one : out) if (one.isEmpty() || !item.test(one)) return null;
        // The keyword reads in any case and is kept in one; a name keeps its own
        out.replaceAll(one -> one.equalsIgnoreCase("none") ? "none" : one);
        return out.isEmpty() ? null : List.copyOf(out);
    }

    /** {@code text} split at {@code at} outside brackets, each part trimmed; whitespace runs for {@code ' '}. */
    static List<String> split(String text, char at) {
        List<String> out = new ArrayList<>();
        int depth = 0, from = 0;
        for (int i = 0; i <= text.length(); i++) {
            char c = i == text.length() ? at : text.charAt(i);
            // An escaped space is part of its word
            if (c == '\\' && i + 1 < text.length()) i = CssParsingUtil.escapeEnd(text, i) - 1;
            else if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (depth == 0 && (c == at || at == ' ' && Character.isWhitespace(c))) {
                String part = text.substring(from, i).trim();
                if (at != ' ' || !part.isEmpty()) out.add(part);
                from = i + 1;
            }
        }
        return out;
    }

    public static String write(List<String> items) {
        return String.join(", ", items);
    }
}
