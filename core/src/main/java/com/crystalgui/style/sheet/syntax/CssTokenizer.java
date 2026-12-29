package com.crystalgui.style.sheet.syntax;
import java.util.regex.Pattern;
import java.util.Set;
import java.util.Locale;

/**
 * Splits CSS text into tokens, each a range of that text. Nothing is copied, so every offset is one into the source.
 *
 * <pre>{@code
 * CssTokenizer tokens = new CssTokenizer("color: #FFF; // white", true);
 * while (tokens.next() != CssToken.EOF) {
 *     System.out.println(tokens.type() + " " + tokens.start() + "-" + tokens.end());
 * }
 * }</pre>
 *
 * <p>CSS Syntax 3's tokenizer, ported from Blink's {@code css_tokenizer.cc} (BSD-3-Clause). It keeps ranges where
 * Blink keeps values, so it decodes no escape. It answers comments as tokens, for a caller that keeps them.</p>
 *
 * <ul>
 *   <li>{@code lineComments} also takes {@code // ...}, which CSS does not have, as a comment: outside strings,
 *       {@code url()} and parentheses only. Leave it off for a value on its own, where {@code //} may be a path.</li>
 *   <li>A string left open ends at its line, as {@link CssToken#BAD_STRING}.</li>
 * </ul>
 */
public final class CssTokenizer {

    /**
     * A name as CSS writes one, escapes included: {@code gold}, {@code --brand}, {@code -x}, {@code a\ b}.
     *
     * <pre>{@code
     * CssTokenizer.NAME.matcher(word).matches() && !CssTokenizer.isReserved(word)
     * }</pre>
     */
    public static final Pattern NAME =
            // A hex escape takes the space that ends it
            Pattern.compile("(?:--|-?(?:[A-Za-z_\\u0080-\\uFFFF]|\\\\(?:[0-9a-fA-F]{1,6}\\s?|.)))"
                    + "(?:[\\w\\-\\u0080-\\uFFFF]|\\\\(?:[0-9a-fA-F]{1,6}\\s?|.))*");

    private static final Set<String> RESERVED =
            Set.of("initial", "inherit", "unset", "revert", "revert-layer", "revert-rule", "default");

    /** Whether {@code word} is one an author can't name anything with: a CSS-wide keyword or {@code default}. */
    public static boolean isReserved(String word) {
        return RESERVED.contains(word.toLowerCase(Locale.ROOT));
    }

    private final String source;
    private final boolean lineComments;
    private final int limit;

    private int at;
    /** Open parentheses and square brackets, where {@code //} is not a comment. */
    private int brackets;

    private CssToken type = CssToken.EOF;
    private int start;

    public CssTokenizer(String source, boolean lineComments) {
        this.source = source;
        this.lineComments = lineComments;
        this.limit = source.length();
    }

    /** The token {@link #next} last read. */
    public CssToken type() {
        return type;
    }

    /** Where it starts. */
    public int start() {
        return start;
    }

    /** Where it ends, and the next one starts. */
    public int end() {
        return at;
    }

    /** Its text as written. */
    public String text() {
        return source.substring(start, at);
    }

    /** Reads the next token; {@link CssToken#EOF} at the end, and again after it. */
    public CssToken next() {
        start = at;
        return type = read();
    }

    private CssToken read() {
        if (at >= limit) return CssToken.EOF;
        char c = source.charAt(at++);
        switch (c) {
            case ' ': case '\t': case '\n': case '\r': case '\f':
                while (isWhitespace(peek(0))) at++;
                return CssToken.WHITESPACE;
            case '"': case '\'':
                return string(c);
            case '#':
                if (isNameChar(peek(0)) || isEscape(peek(0), peek(1))) {
                    name();
                    return CssToken.HASH;
                }
                return CssToken.DELIMITER;
            case '(':
                brackets++;
                return CssToken.LEFT_PARENTHESIS;
            case ')':
                if (brackets > 0) brackets--;
                return CssToken.RIGHT_PARENTHESIS;
            case '[':
                brackets++;
                return CssToken.LEFT_BRACKET;
            case ']':
                if (brackets > 0) brackets--;
                return CssToken.RIGHT_BRACKET;
            // A brace ends whatever a missing parenthesis left open, or one typing slip would turn every
            // line comment after it into CSS.
            case '{':
                brackets = 0;
                return CssToken.LEFT_BRACE;
            case '}':
                brackets = 0;
                return CssToken.RIGHT_BRACE;
            case ',':
                return CssToken.COMMA;
            case ':':
                return CssToken.COLON;
            case ';':
                return CssToken.SEMICOLON;
            case '/':
                if (peek(0) == '*') {
                    int close = source.indexOf("*/", at + 1);
                    at = close < 0 ? limit : close + 2;
                    return CssToken.COMMENT;
                }
                if (lineComments && brackets == 0 && peek(0) == '/') {
                    while (at < limit && !isNewline(source.charAt(at))) at++;
                    return CssToken.COMMENT;
                }
                return CssToken.DELIMITER;
            case '@':
                if (startsName(peek(0), peek(1), peek(2))) {
                    name();
                    return CssToken.AT_KEYWORD;
                }
                return CssToken.DELIMITER;
            default:
                at--;
                if (startsNumber(c, peek(1), peek(2))) return number();
                if (startsName(c, peek(1), peek(2))) return identLike();
                at++;
                return CssToken.DELIMITER;
        }
    }

    private CssToken identLike() {
        int from = at;
        name();
        if (peek(0) != '(') return CssToken.IDENT;
        boolean url = at - from == 3 && source.regionMatches(true, from, "url", 0, 3);
        at++;
        if (url) {
            int first = at;
            while (isWhitespace(peek(first - at))) first++;
            char quote = first < limit ? source.charAt(first) : 0;
            if (quote != '"' && quote != '\'') return url(first);
        }
        brackets++;
        return CssToken.FUNCTION;
    }

    private CssToken url(int from) {
        at = from;
        while (at < limit) {
            char c = source.charAt(at++);
            if (c == ')') return CssToken.URL;
            if (isWhitespace(c)) {
                while (isWhitespace(peek(0))) at++;
                if (at >= limit) return CssToken.URL;
                if (source.charAt(at) == ')') {
                    at++;
                    return CssToken.URL;
                }
                return badUrl();
            }
            if (c == '"' || c == '\'' || c == '(' || c < ' ' || c == 0x7F) return badUrl();
            if (c == '\\') {
                if (!isEscape(c, peek(0))) return badUrl();
                at++;
            }
        }
        return CssToken.URL;
    }

    private CssToken badUrl() {
        while (at < limit) {
            char c = source.charAt(at++);
            if (c == ')') break;
            if (isEscape(c, peek(0))) at++;
        }
        return CssToken.BAD_URL;
    }

    private CssToken string(char quote) {
        while (at < limit) {
            char c = source.charAt(at);
            if (c == quote) {
                at++;
                return CssToken.STRING;
            }
            if (isNewline(c)) return CssToken.BAD_STRING;
            at++;
            // An escaped newline goes on to the next line, and a carriage return with its line feed is one newline
            if (c == '\\' && at < limit) {
                if (source.charAt(at) == '\r' && peek(1) == '\n') at++;
                at++;
            }
        }
        return CssToken.STRING;
    }

    /** A number, a percentage or a dimension: which of them is its property's business. */
    private CssToken number() {
        char sign = peek(0);
        if (sign == '+' || sign == '-') at++;
        while (isDigit(peek(0))) at++;
        if (peek(0) == '.' && isDigit(peek(1))) {
            at += 2;
            while (isDigit(peek(0))) at++;
        }
        char exponent = peek(0);
        if (exponent == 'e' || exponent == 'E') {
            boolean signed = peek(1) == '+' || peek(1) == '-';
            if (isDigit(peek(signed ? 2 : 1))) {
                at += signed ? 3 : 2;
                while (isDigit(peek(0))) at++;
            }
        }
        if (startsName(peek(0), peek(1), peek(2))) name();
        else if (peek(0) == '%') at++;
        return CssToken.NUMBER;
    }

    private void name() {
        while (at < limit) {
            char c = source.charAt(at);
            if (isNameChar(c)) at++;
            else if (isEscape(c, peek(1))) at += 2;
            else break;
        }
    }

    /** The character {@code ahead} of the next one, or 0 past the end. */
    private char peek(int ahead) {
        int index = at + ahead;
        return index < limit ? source.charAt(index) : 0;
    }

    private static boolean startsNumber(char first, char second, char third) {
        if (isDigit(first)) return true;
        if (first == '.') return isDigit(second);
        return (first == '+' || first == '-') && (isDigit(second) || second == '.' && isDigit(third));
    }

    private static boolean startsName(char first, char second, char third) {
        if (first == '-') return isNameStart(second) || second == '-' || isEscape(second, third);
        return isNameStart(first) || isEscape(first, second);
    }

    private static boolean isEscape(char first, char second) {
        return first == '\\' && second != 0 && !isNewline(second);
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isNameStart(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c == '_' || c >= 0x80;
    }

    /** Whether {@code c} can continue a name: what decides whether two pieces of text would join into one token. */
    public static boolean isNameChar(char c) {
        return isNameStart(c) || isDigit(c) || c == '-';
    }

    static boolean isWhitespace(char c) {
        return c == ' ' || c == '\t' || isNewline(c);
    }

    private static boolean isNewline(char c) {
        return c == '\n' || c == '\r' || c == '\f';
    }
}
