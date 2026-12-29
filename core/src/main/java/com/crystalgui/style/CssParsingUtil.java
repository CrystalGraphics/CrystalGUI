package com.crystalgui.style;

import com.crystalgui.style.sheet.syntax.CssTokenizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small shared helpers for parsing CSS-shaped style values. */
public final class CssParsingUtil {

    /**
     * An identifier followed by one non-nested paren group, or any run of non-whitespace.
     *
     * <p>The first alternative winning is the whole point: it keeps {@code cubic-bezier(0.4, 0, 0.2, 1)}
     * and {@code translate(10px, 5px)} as single tokens despite the spaces inside them.</p>
     */
    private static final Pattern FUNCTION_OR_WORD = Pattern.compile("[^\\s()]+\\([^()]*\\)|\\S+");

    private CssParsingUtil() {
    }

    /**
     * Splits a space-separated value into tokens, treating a whole {@code name(...)} call as one token
     * even when its arguments contain spaces.
     *
     * <pre>
     *   "translate(10px, 5px) scale(2) rotate(45deg)"  -> ["translate(10px, 5px)", "scale(2)", "rotate(45deg)"]
     *   "opacity 200ms cubic-bezier(0.4, 0, 0.2, 1)"   -> ["opacity", "200ms", "cubic-bezier(0.4, 0, 0.2, 1)"]
     * </pre>
     *
     * <p>Nested calls are NOT supported — the paren group may not itself contain parens, so a
     * {@code translate(calc(...))} would tokenise wrongly. Nothing in this engine's grammar nests
     * today; if that changes this needs a depth counter rather than a regex.</p>
     */
    public static List<String> splitFunctionList(String raw) {
        List<String> tokens = new ArrayList<>();
        Matcher m = FUNCTION_OR_WORD.matcher(raw);
        while (m.find()) tokens.add(m.group());
        return tokens;
    }

    /**
     * Splits {@code raw} on whitespace outside parentheses and quotes, at any nesting depth.
     *
     * <pre>
     *   "1px solid rgb(0, 0, 0)"                     -> ["1px", "solid", "rgb(0, 0, 0)"]
     *   "asset(\"crystalgui:ore\", \"button\") #222"  -> ["asset(\"crystalgui:ore\", \"button\")", "#222"]
     * </pre>
     */
    public static List<String> splitTopLevelSpaces(String raw) {
        List<String> tokens = new ArrayList<>();
        int depth = 0;
        char quote = 0;
        int start = -1;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                // An escape, its space included, is part of the word it is in
                if (start < 0) start = i;
                i = escapeEnd(raw, i) - 1;
                continue;
            }
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth = Math.max(0, depth - 1);
            } else if (depth == 0 && Character.isWhitespace(c)) {
                if (start >= 0) tokens.add(raw.substring(start, i));
                start = -1;
                continue;
            }
            if (start < 0) start = i;
        }
        if (start >= 0) tokens.add(raw.substring(start));
        return tokens;
    }

    /**
     * Splits {@code raw} into CSS component values: on whitespace outside brackets, and after a function, which needs
     * no whitespace before what follows. Brackets nest to any depth.
     *
     * <pre>
     *   "blur(2px)sepia(1)"           -> ["blur(2px)", "sepia(1)"]
     *   "drop-shadow(1px 2px red)"    -> ["drop-shadow(1px 2px red)"]
     *   "rgb(0, 0, 0)1px 2px"         -> ["rgb(0, 0, 0)", "1px", "2px"]
     * </pre>
     */
    public static List<String> splitComponents(String raw) {
        List<String> tokens = new ArrayList<>();
        int depth = 0, start = -1;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (depth == 0 && Character.isWhitespace(c)) {
                if (start >= 0) tokens.add(raw.substring(start, i));
                start = -1;
                continue;
            }
            if (start < 0) start = i;
            if (c == '(') {
                depth++;
            } else if (c == ')' && depth > 0 && --depth == 0) {
                tokens.add(raw.substring(start, i + 1));
                start = -1;
            }
        }
        if (start >= 0) tokens.add(raw.substring(start));
        return tokens;
    }

    /**
     * Splits {@code raw} on top-level commas only — commas nested inside {@code func(...)} calls
     * (e.g. {@code cubic-bezier(a,b,c,d)}, {@code sprite(path, 1 2 3 4, ...)}) don't split entries.
     */
    public static List<String> splitTopLevelCommas(String raw) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        char quote = 0;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (quote != 0) {
                // A string's commas and brackets are text
                if (c == '\\') i++;
                else if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') quote = c;
            else if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ',' && depth == 0) {
                parts.add(raw.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(raw.substring(start));
        return parts;
    }

    /** Just past the CSS escape starting at {@code at}: {@code \x}, or up to six hex digits and one space after them. */
    /**
     * Where the escape starting with the backslash at {@code at} ends, past the space that closes a hex one.
     *
     * <pre>{@code
     * CssParsingUtil.escapeEnd("x\\79 z", 1);    // 5, the index of z
     * }</pre>
     */
    public static int escapeEnd(String text, int at) {
        int i = at + 1;
        while (i < text.length() && i < at + 7 && Character.digit(text.charAt(i), 16) >= 0) i++;
        if (i == at + 1) return Math.min(text.length(), at + 2);
        return i < text.length() && Character.isWhitespace(text.charAt(i)) ? i + 1 : i;
    }

    /**
     * {@code text} with its CSS escapes read.
     *
     * <pre>{@code
     * CssParsingUtil.unescape("\\31 st");    // 1st
     * CssParsingUtil.unescape("a\\ 8");      // a 8
     * }</pre>
     */
    public static String unescape(String text) {
        if (text.indexOf('\\') < 0) return text;
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); ) {
            char c = text.charAt(i);
            if (c != '\\' || i + 1 >= text.length()) {
                out.append(c);
                i++;
                continue;
            }
            int end = escapeEnd(text, i);
            if (Character.digit(text.charAt(i + 1), 16) < 0) out.append(text.charAt(i + 1));
            else {
                int code = Integer.parseInt(text.substring(i + 1, end).trim(), 16);
                out.appendCodePoint(code == 0 || code > Character.MAX_CODE_POINT ? 0xFFFD : code);
            }
            i = end;
        }
        return out.toString();
    }

    /**
     * Whether {@code word} is a name an author may choose, escapes included, as CSS's {@code <custom-ident>}.
     *
     * <pre>{@code
     * CssParsingUtil.isCustomIdent("\\31st");    // true: a name starting with an escaped 1
     * CssParsingUtil.isCustomIdent("31st");      // false
     * }</pre>
     */
    public static boolean isCustomIdent(String word) {
        StringBuilder plain = new StringBuilder(word.length());
        for (int i = 0; i < word.length(); ) {
            boolean escape = word.charAt(i) == '\\' && i + 1 < word.length();
            plain.append(escape ? 'a' : word.charAt(i));
            i = escape ? escapeEnd(word, i) : i + 1;
        }
        return CssTokenizer.NAME.matcher(plain).matches() && !CssTokenizer.isReserved(word);
    }
}
