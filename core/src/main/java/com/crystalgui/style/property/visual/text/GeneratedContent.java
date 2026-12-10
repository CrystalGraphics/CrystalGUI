package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

/**
 * CSS {@code content} on {@code ::before} and {@code ::after}: one or more strings, joined; {@code none} and
 * {@code normal} generate nothing, and {@code ""} generates an empty string.
 *
 * <pre>{@code
 * text.coins::before { content: "$ "; color: gold; }
 * text.quote::after  { content: "\\201D"; }
 * }</pre>
 *
 * Drawn by text elements. {@code attr()}, counters and {@code url()} are not read.
 *
 * @param text what is generated, or null for nothing
 */
public record GeneratedContent(@Nullable String text) {

    public static final GeneratedContent NONE = new GeneratedContent(null);

    /** The two pseudo-elements, as the names their styles are kept under: no {@code ::highlight()} can say them. */
    public static final String BEFORE = "::before", AFTER = "::after";

    @Nullable
    public static GeneratedContent parse(String raw) {
        String value = raw.trim();
        if (value.equalsIgnoreCase("none") || value.equalsIgnoreCase("normal")) return NONE;
        StringBuilder out = new StringBuilder();
        int i = 0, strings = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c != '"' && c != '\'') return null;
            i = string(value, i + 1, c, out);
            if (i < 0) return null;
            strings++;
        }
        return strings == 0 ? null : new GeneratedContent(out.toString());
    }

    /** Reads to the closing {@code quote}, with CSS's escapes; the index after it, or -1 for an open string. */
    private static int string(String value, int from, char quote, StringBuilder out) {
        for (int i = from; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == quote) return i + 1;
            if (c != '\\' || i + 1 == value.length()) {
                out.append(c);
                continue;
            }
            int end = i + 1;
            while (end < value.length() && end <= i + 6 && Character.digit(value.charAt(end), 16) >= 0) end++;
            if (end == i + 1) {
                out.append(value.charAt(++i));
                continue;
            }
            out.appendCodePoint(Integer.parseInt(value.substring(i + 1, end), 16));
            // One space after a hex escape belongs to it
            i = end < value.length() && value.charAt(end) == ' ' ? end : end - 1;
        }
        return -1;
    }

    @Override
    public String toString() {
        return text == null ? "none" : "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    public static final class Value extends StyleValue<GeneratedContent> {
        public Value(String raw) {
            super(raw);
        }

        @Override
        @Nullable
        protected GeneratedContent doCompute(String raw) {
            return GeneratedContent.parse(raw);
        }
    }
}
