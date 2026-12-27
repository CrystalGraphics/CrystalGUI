package com.crystalgui.html.parser;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Character references, {@code &amp;eacute;} and {@code &#233;}, read as Blink's {@code html_entity_parser.cc} does
 * (BSD-2-Clause, © 2008 Apple Inc., 2009 Torch Mobile Inc., 2010 Google Inc.).
 *
 * <pre>{@code
 * HtmlEntities.decode("caf&eacute; &lt; 3");      // "café < 3"
 * }</pre>
 */
public final class HtmlEntities {

    private static final String TABLE = "/assets/crystalgui/html/entities.txt";
    /** {@code CounterClockwiseContourIntegral;} */
    private static final int LONGEST = 32;
    /** What 0x80 to 0x9F mean: Windows-1252's characters. */
    private static final char[] WINDOWS = {
            0x20AC, 0x0081, 0x201A, 0x0192, 0x201E, 0x2026, 0x2020, 0x2021, 0x02C6, 0x2030, 0x0160, 0x2039, 0x0152, 0x008D, 0x017D, 0x008F,
            0x0090, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2013, 0x2014, 0x02DC, 0x2122, 0x0161, 0x203A, 0x0153, 0x009D, 0x017E, 0x0178};

    private HtmlEntities() {
    }

    private static final class Table {
        static final Map<String, String> NAMES = read();

        private static Map<String, String> read() {
            Map<String, String> names = new HashMap<>(4096);
            try (InputStream in = HtmlEntities.class.getResourceAsStream(TABLE);
                 BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.US_ASCII))) {
                for (String line; (line = lines.readLine()) != null; ) {
                    if (line.startsWith("#")) continue;
                    String[] part = line.split(" ");
                    StringBuilder value = new StringBuilder();
                    for (int i = 1; i < part.length; i++) value.appendCodePoint(Integer.parseInt(part[i], 16));
                    names.put(part[0], value.toString());
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return names;
        }
    }

    /** The text with every reference in it read, as outside of an attribute. */
    public static String decode(String text) {
        int at = text.indexOf('&');
        if (at < 0) return text;
        StringBuilder out = new StringBuilder(text.length());
        int done = 0;
        for (; at >= 0; at = text.indexOf('&', at)) {
            out.append(text, done, at);
            int end = read(text, at, false, out);
            if (end < 0) {
                out.append('&');
                end = at + 1;
            }
            done = at = end;
        }
        return out.append(text, done, text.length()).toString();
    }

    /** One whole reference, {@code &copy;} or {@code &#169;}, as Markdown reads it: anything else as it is written. */
    public static String reference(String text) {
        if (text.length() < 3 || text.charAt(0) != '&' || text.charAt(text.length() - 1) != ';') return text;
        if (text.charAt(1) != '#') {
            String found = find(text.substring(1));
            return found == null ? text : found;
        }
        boolean hex = (text.charAt(2) | 0x20) == 'x';
        try {
            int point = Integer.parseInt(text.substring(hex ? 3 : 2, text.length() - 1), hex ? 16 : 10);
            boolean none = point <= 0 || point > 0x10FFFF || point >= 0xD800 && point <= 0xDFFF;
            return none ? "\uFFFD" : new String(Character.toChars(point));
        } catch (NumberFormatException e) {
            return "\uFFFD";
        }
    }

    /**
     * Reads the reference at {@code at}, where an {@code &} is, into {@code out}.
     *
     * @param attribute whether it is in an attribute's value, where {@code &copy=1} is an address and not a sign
     * @return where it ends, or -1 where there is none
     */
    static int read(String text, int at, boolean attribute, StringBuilder out) {
        int next = at + 1;
        if (next >= text.length()) return -1;
        char c = text.charAt(next);
        if (c == '#') return number(text, next + 1, out);
        return letter(c) || digit(c) ? name(text, next, attribute, out) : -1;
    }

    private static int number(String text, int at, StringBuilder out) {
        int radix = 10;
        if (at < text.length() && (text.charAt(at) | 0x20) == 'x') {
            radix = 16;
            at++;
        }
        int start = at, value = 0;
        for (; at < text.length(); at++) {
            char c = text.charAt(at);
            int digit = digit(c) ? c - '0' : radix == 16 && (c | 0x20) >= 'a' && (c | 0x20) <= 'f' ? (c | 0x20) - 'a' + 10 : -1;
            if (digit < 0) break;
            value = Math.min(value * radix + digit, 0x110000);
        }
        if (at == start) return -1;
        if (value == 0 || value > 0x10FFFF || value >= 0xD800 && value <= 0xDFFF) value = 0xFFFD;
        else if (value >= 0x80 && value <= 0x9F) value = WINDOWS[value - 0x80];
        out.appendCodePoint(value);
        return at < text.length() && text.charAt(at) == ';' ? at + 1 : at;
    }

    private static int name(String text, int start, boolean attribute, StringBuilder out) {
        int end = start;
        while (end < text.length() && end - start < LONGEST && (letter(text.charAt(end)) || digit(text.charAt(end)))) end++;
        if (end < text.length() && text.charAt(end) == ';') end++;
        // The longest that is one: &notit; is ¬it;
        for (int at = end; at > start; at--) {
            String found = find(text.substring(start, at));
            if (found == null) continue;
            if (attribute && text.charAt(at - 1) != ';' && at < text.length()) {
                char after = text.charAt(at);
                if (after == '=' || letter(after) || digit(after)) return -1;
            }
            out.append(found);
            return at;
        }
        return -1;
    }

    @Nullable
    private static String find(String name) {
        return Table.NAMES.get(name);
    }

    private static boolean letter(char c) {
        return (c | 0x20) >= 'a' && (c | 0x20) <= 'z';
    }

    private static boolean digit(char c) {
        return c >= '0' && c <= '9';
    }
}
