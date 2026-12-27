package com.crystalgui.style.property.visual.text;

/** A CSS string inside a value, read and written, and an identifier's escapes. */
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

    /** An identifier's name, its escapes read: {@code a\\ b} is {@code a b}, {@code \\31 } is {@code 1}. */
    public static String identifier(String name) {
        if (name.indexOf('\\') < 0) return name;
        StringBuilder out = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c != '\\' || i + 1 >= name.length()) {
                out.append(c);
                continue;
            }
            int end = i + 1;
            while (end < name.length() && end <= i + 6 && Character.digit(name.charAt(end), 16) >= 0) end++;
            if (end == i + 1) {
                out.append(name.charAt(++i));
                continue;
            }
            int point = Integer.parseInt(name.substring(i + 1, end), 16);
            out.appendCodePoint(point == 0 || point > Character.MAX_CODE_POINT || point >= 0xD800 && point <= 0xDFFF
                    ? 0xFFFD : point);
            // One space after the digits ends the escape
            i = end < name.length() && Character.isWhitespace(name.charAt(end)) ? end : end - 1;
        }
        return out.toString();
    }

    public static String write(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
