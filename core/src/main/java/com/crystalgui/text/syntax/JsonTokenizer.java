package com.crystalgui.text.syntax;

import com.crystalgui.text.Rope;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON's colours, with the comments and bare names that JSON5 and most programs' settings allow. A property's name is not
 * coloured as other strings are, as in IntelliJ's {@code JsonSyntaxHighlighterFactory} (Apache-2.0).
 */
public final class JsonTokenizer implements SyntaxTokenizer {

    /** How far back a comment that reaches into the asked range is looked for. */
    private static final int BACK = 16 * 1024;

    @Override
    public List<SyntaxToken> tokenize(Rope document, int from, int to) {
        int length = document.length(), end = Math.min(to, length);
        if (length == 0 || from >= end) return List.of();
        int base = document.lineStartOffset(document.offsetToPoint(Math.max(0, from)).row());
        String before = document.slice(Math.max(0, base - BACK), base).toString();
        int open = before.lastIndexOf("/*");
        if (open > before.lastIndexOf("*/")) base = base - before.length() + open;

        // To the end of the last line: whether a string is a name shows after it
        int row = document.offsetToPoint(end).row();
        String text = document.slice(base, row + 1 < document.lineCount() ? document.lineStartOffset(row + 1) : length).toString();
        List<SyntaxToken> tokens = new ArrayList<>();
        for (int at = 0; at < text.length(); ) {
            char c = text.charAt(at);
            int stop = at + 1;
            if (c == '"' || c == '\'') {
                stop = closing(text, at);
                add(tokens, base, at, stop, named(text, stop) ? "variable.member" : "string");
                for (int i = text.indexOf('\\', at); i >= 0 && i + 1 < stop; i = text.indexOf('\\', i + 2)) {
                    add(tokens, base, i, Math.min(stop, i + (text.charAt(i + 1) == 'u' ? 6 : 2)), "string.escape");
                }
            } else if (text.startsWith("//", at)) {
                stop = endOfLine(text, at);
                add(tokens, base, at, stop, "comment");
            } else if (text.startsWith("/*", at)) {
                int close = text.indexOf("*/", at + 2);
                stop = close < 0 ? text.length() : close + 2;
                add(tokens, base, at, stop, "comment");
            } else if (Character.isDigit(c) || (c == '-' || c == '+' || c == '.') && stop < text.length() && Character.isDigit(text.charAt(stop))) {
                while (stop < text.length() && (Character.isLetterOrDigit(text.charAt(stop)) || ".+-".indexOf(text.charAt(stop)) >= 0)) stop++;
                add(tokens, base, at, stop, "number");
            } else if (Character.isJavaIdentifierStart(c)) {
                while (stop < text.length() && Character.isJavaIdentifierPart(text.charAt(stop))) stop++;
                String word = text.substring(at, stop);
                if (named(text, stop)) add(tokens, base, at, stop, "variable.member");
                else if (word.equals("true") || word.equals("false")) add(tokens, base, at, stop, "boolean");
                else if (word.equals("null")) add(tokens, base, at, stop, "constant.builtin");
            } else if ("{}[]".indexOf(c) >= 0) {
                add(tokens, base, at, stop, "punctuation.bracket");
            } else if (c == ',' || c == ':') {
                add(tokens, base, at, stop, "punctuation.delimiter");
            }
            at = stop;
        }
        tokens.removeIf(each -> each.end() <= from || each.start() >= end);
        return tokens;
    }

    private static void add(List<SyntaxToken> tokens, int base, int from, int to, String name) {
        tokens.add(new SyntaxToken(base + from, base + to, name));
    }

    /** Whether what ends at {@code at} is a property's name. */
    private static boolean named(String text, int at) {
        while (at < text.length() && Character.isWhitespace(text.charAt(at))) at++;
        return at < text.length() && text.charAt(at) == ':';
    }

    /** Past the string's closing quote, or at the end of its line where it has none. */
    private static int closing(String text, int open) {
        for (int at = open + 1; at < text.length(); at++) {
            char c = text.charAt(at);
            if (c == '\\') at++;
            else if (c == text.charAt(open)) return at + 1;
            else if (c == '\n') return at;
        }
        return text.length();
    }

    private static int endOfLine(String text, int at) {
        int end = text.indexOf('\n', at);
        return end < 0 ? text.length() : end;
    }
}
