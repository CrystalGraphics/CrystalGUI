package com.crystalgui.text;

import java.util.Locale;

import com.crystalgraphics.text.unicode.CgWords;

/**
 * Words as a web page has them: what Ctrl+arrow, Ctrl+Backspace and a double press take in a text box and in selected
 * page text. A code editor's are {@link WordOperations}', which are VS Code's.
 *
 * <pre>{@code
 * int caret = PageWords.next(text, caret);      // Ctrl+Right; Ctrl+Delete removes up to here
 * int back = PageWords.previous(text, caret);   // Ctrl+Left; Ctrl+Backspace removes from here
 * int[] word = PageWords.wordAt(text, offset);  // a double press: {from, to}
 * }</pre>
 *
 * <p>On Windows, moving right passes the spaces after a word and a double press takes them; elsewhere both stop at the
 * word's end.</p>
 *
 * <p>Ported from Chromium's {@code position_units_word.cc} (BSD), over {@link CgWords}' boundaries.</p>
 */
public final class PageWords {

    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("win");

    private PageWords() {
    }

    /**
     * The offsets between one segment and the next, without 0 and the text's length: Unicode's, but {@code .} joins
     * digits and not letters and {@code :} joins nothing, as in Chrome's ICU. So {@code example.com} is three.
     */
    public static int[] boundaries(CharSequence text) {
        return CgWords.boundaries(tailored(text));
    }

    /** {@code text} with a stand-in of the class Chrome gives each character it reclasses, offsets unchanged. */
    private static CharSequence tailored(CharSequence text) {
        StringBuilder out = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            char as = switch (c) {
                case '.', '\uFF0E' -> ',';
                case ':', '\uFE55', '\uFF1A' -> '!';
                default -> c;
            };
            if (as == c) continue;
            if (out == null) out = new StringBuilder(text.length()).append(text);
            out.setCharAt(i, as);
        }
        return out == null ? text : out;
    }

    /** Where moving right by a word lands, from {@code offset}. */
    public static int next(CharSequence text, int offset) {
        return next(text, offset, WINDOWS);
    }

    static int next(CharSequence text, int offset, boolean windows) {
        int length = text.length();
        if (offset >= length) return length;
        int[] boundaries = boundaries(text);
        // Punctuation after a space, which Windows stops at
        int punctuation = -1;
        for (int i = 0; i <= boundaries.length; i++) {
            int at = i < boundaries.length ? boundaries[i] : length;
            if (at <= offset) continue;
            boolean inside = at < length;
            if (inside && lineBreak(text.charAt(at))) {
                return skipSpaces(text, punctuation >= 0 ? punctuation : at, windows);
            }
            if (inside && punctuationOrSymbol(text.charAt(at))) {
                if (Character.isLetterOrDigit(text.charAt(at - 1))) return skipSpaces(text, at, windows);
                if (windows && punctuation < 0 && space(text.charAt(at - 1))) punctuation = at;
                continue;
            }
            if (punctuation >= 0) return skipSpaces(text, punctuation, windows);
            if (inside && (ofWord(text.charAt(at - 1))
                    || windows && space(text.charAt(at - 1)) && ofWord(text.charAt(at)))) {
                return skipSpaces(text, at, windows);
            }
        }
        return length;
    }

    /** Where moving left by a word lands, from {@code offset}. */
    public static int previous(CharSequence text, int offset) {
        if (offset <= 0) return 0;
        int[] boundaries = boundaries(text);
        int punctuation = -1;
        for (int i = boundaries.length - 1; i >= 0; i--) {
            int at = boundaries[i];
            if (at >= offset) continue;
            if (punctuationOrSymbol(text.charAt(at))) {
                if (Character.isLetterOrDigit(text.charAt(at - 1))) return at;
                punctuation = at;
                continue;
            }
            if (punctuation >= 0) return punctuation;
            if (ofWord(text.charAt(at))) return at;
        }
        return 0;
    }

    /** {@code {from, to}} of what a double press at {@code offset} takes: a word, a run of spaces or one mark. */
    public static int[] wordAt(CharSequence text, int offset) {
        return wordAt(text, offset, WINDOWS);
    }

    static int[] wordAt(CharSequence text, int offset, boolean windows) {
        int length = text.length();
        if (length == 0) return new int[] {0, 0};
        int at = Math.max(0, Math.min(offset, length - 1));
        int from = 0, to = length;
        for (int boundary : boundaries(text)) {
            if (boundary > at) {
                to = boundary;
                break;
            }
            from = boundary;
        }
        if (windows) {
            while (to < length && trailing(text.charAt(to))) to++;
        }
        return new int[] {from, to};
    }

    private static int skipSpaces(CharSequence text, int offset, boolean windows) {
        if (!windows) return offset;
        for (int at = offset; at < text.length(); at++) {
            char c = text.charAt(at);
            if (!space(c) || lineBreak(c)) return at;
        }
        return offset;
    }

    private static boolean lineBreak(char c) {
        return c == '\n' || c == '\r';
    }

    private static boolean space(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    private static boolean trailing(char c) {
        return c != '\n' && space(c);
    }

    /** A character a word movement may stop after: anything printed that is no space, a line break or {@code _}. */
    private static boolean ofWord(char c) {
        if (Character.isSurrogate(c) || lineBreak(c) || c == '_') return true;
        return switch (Character.getType(c)) {
            case Character.CONTROL, Character.FORMAT, Character.PRIVATE_USE, Character.UNASSIGNED -> false;
            default -> !space(c);
        };
    }

    private static boolean punctuationOrSymbol(char c) {
        if (Character.isSurrogate(c)) return true;
        return switch (Character.getType(c)) {
            case Character.CONNECTOR_PUNCTUATION, Character.DASH_PUNCTUATION, Character.START_PUNCTUATION,
                 Character.END_PUNCTUATION, Character.INITIAL_QUOTE_PUNCTUATION, Character.FINAL_QUOTE_PUNCTUATION,
                 Character.OTHER_PUNCTUATION, Character.MATH_SYMBOL, Character.CURRENCY_SYMBOL,
                 Character.MODIFIER_SYMBOL, Character.OTHER_SYMBOL -> true;
            default -> false;
        };
    }
}
