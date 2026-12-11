package com.crystalgui.style.property.visual.text;

/** A CSS string inside a value, read and written. */
public final class CssStrings {

    private CssStrings() {
    }

    /** Reads to the closing {@code quote}, with CSS's escapes; the index after it, or -1 for an open string. */
    public static int read(String value, int from, char quote, StringBuilder out) {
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

    public static String write(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
