package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS {@code quotes}: the marks {@code open-quote} and {@code close-quote} write, a pair for each depth, the last pair
 * serving every depth below it.
 *
 * <pre>{@code
 * text.speech { quotes: "«" "»" "‹" "›"; }
 * text.speech::before { content: open-quote; }
 * text.speech::after  { content: close-quote; }
 * }</pre>
 *
 * {@code auto} is “ ” then ‘ ’, whatever the language; {@code none} writes nothing.
 */
public record Quotes(List<String> marks) {

    public static final Quotes AUTO = new Quotes(List.of("“", "”", "‘", "’"));
    public static final Quotes NONE = new Quotes(List.of());

    public String open(int depth) {
        return mark(depth, 0);
    }

    public String close(int depth) {
        return mark(depth, 1);
    }

    private String mark(int depth, int side) {
        return marks.isEmpty() ? "" : marks.get(Math.min(depth, marks.size() / 2 - 1) * 2 + side);
    }

    @Nullable
    public static Quotes parse(String raw) {
        String value = raw.trim();
        if (value.equalsIgnoreCase("auto")) return AUTO;
        if (value.equalsIgnoreCase("none")) return NONE;
        List<String> marks = new ArrayList<>();
        for (int i = 0; i < value.length(); ) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c != '"' && c != '\'') return null;
            StringBuilder out = new StringBuilder();
            i = CssStrings.read(value, i + 1, c, out);
            if (i < 0) return null;
            marks.add(out.toString());
        }
        return marks.isEmpty() || marks.size() % 2 != 0 ? null : new Quotes(List.copyOf(marks));
    }

    @Override
    public String toString() {
        if (equals(AUTO)) return "auto";
        if (marks.isEmpty()) return "none";
        StringBuilder out = new StringBuilder();
        for (String mark : marks) {
            if (!out.isEmpty()) out.append(' ');
            out.append(CssStrings.write(mark));
        }
        return out.toString();
    }

    public static final class Value extends StyleValue<Quotes> {
        public Value(String raw) {
            super(raw);
        }

        @Override
        @Nullable
        protected Quotes doCompute(String raw) {
            return Quotes.parse(raw);
        }
    }
}
