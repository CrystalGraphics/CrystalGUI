package com.crystalgui.text.syntax;

import com.crystalgui.text.Rope;

import java.util.ArrayList;
import java.util.List;

/**
 * YAML's colours: its keys, quoted strings, comments and marks, each as IntelliJ's {@code YAMLHighlighter} (Apache-2.0)
 * colours it. A value with no quotes is plain text there and here, and so is the text under a {@code |} or a {@code >}.
 */
public final class YamlTokenizer implements SyntaxTokenizer {

    /** How far back a line is looked for that nothing can reach over: one that starts at the edge. */
    private static final int BACK_ROWS = 400;

    @Override
    public List<SyntaxToken> tokenize(Rope document, int from, int to) {
        int length = document.length(), end = Math.min(to, length);
        if (length == 0 || from >= end) return List.of();
        int first = document.offsetToPoint(Math.max(0, from)).row(), last = document.offsetToPoint(end).row();
        int start = first;
        for (int row = first; row >= Math.max(0, first - BACK_ROWS); row--) {
            char c = charAt(document, document.lineStartOffset(row));
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == 0 || c == '#') continue;
            start = row;
            break;
        }
        Reader reader = new Reader();
        for (int row = start; row <= last; row++) {
            int at = document.lineStartOffset(row), next = row + 1 < document.lineCount() ? document.lineStartOffset(row + 1) : length;
            reader.line(document.slice(at, next).toString().stripTrailing(), at);
        }
        reader.tokens.removeIf(each -> each.end() <= from || each.start() >= end);
        return reader.tokens;
    }

    private static char charAt(Rope document, int at) {
        return at >= document.length() ? 0 : document.slice(at, at + 1).charAt(0);
    }

    private static final class Reader {

        private final List<SyntaxToken> tokens = new ArrayList<>();
        /** The indent whose deeper lines are a block of text; -1 outside one. */
        private int block = -1;
        /** How many {@code [} and <code>{</code> are open. */
        private int flow;
        /** The quote of a string that the line before left open; 0 for none. */
        private char open;

        void line(String line, int base) {
            int at = 0;
            while (at < line.length() && line.charAt(at) == ' ') at++;
            if (at == line.length()) return;
            if (open != 0) {
                int stop = closing(line, 0, open);
                add(base, 0, stop, "string");
                at = stop;
            } else if (block >= 0) {
                if (at > block) return;
                block = -1;
            }
            int indent = at;
            if (at == 0 && (line.startsWith("---") || line.startsWith("..."))) {
                add(base, 0, 3, "operator");
                at = 3;
            }
            while (at < line.length()) {
                char c = line.charAt(at);
                boolean alone = at + 1 == line.length() || line.charAt(at + 1) == ' ';
                if (c == ' ' || c == '\t') {
                    at++;
                } else if (c == '#' && (at == 0 || Character.isWhitespace(line.charAt(at - 1)))) {
                    add(base, at, line.length(), "comment.doc");
                    return;
                } else if ((c == '-' || c == '?' || c == ':') && alone || "[]{},".indexOf(c) >= 0) {
                    if (c == '[' || c == '{') flow++;
                    if (c == ']' || c == '}') flow = Math.max(0, flow - 1);
                    add(base, at, ++at, "operator");
                } else if (c == '"' || c == '\'') {
                    int stop = closing(line, at + 1, c);
                    add(base, at, stop, open == 0 && key(line, stop) ? "keyword" : "string");
                    at = stop;
                } else if (c == '&' || c == '*') {
                    add(base, at, at + 1, "operator");
                    at = word(line, at);
                } else if (c == '!') {
                    at = word(line, at);
                } else if ((c == '|' || c == '>') && flow == 0 && header(line, at)) {
                    block = indent;
                    at = word(line, at);
                } else {
                    int stop = plain(line, at);
                    if (key(line, stop)) add(base, at, stop, "keyword");
                    at = stop;
                }
            }
        }

        private void add(int base, int from, int to, String name) {
            tokens.add(new SyntaxToken(base + from, base + to, name));
        }

        /** Past the end of the quoted string that goes on at {@code at}; left {@link #open} where this line doesn't end it. */
        private int closing(String line, int at, char quote) {
            open = 0;
            for (; at < line.length(); at++) {
                char c = line.charAt(at);
                if (c == '\\' && quote == '"') at++;
                else if (c == quote && quote == '\'' && line.startsWith("''", at)) at++;
                else if (c == quote) return at + 1;
            }
            open = quote;
            return line.length();
        }

        /** The end of a value with no quotes: a key's colon, a comment, or a mark of the list it is in. */
        private int plain(String line, int at) {
            int end = at;
            for (; at < line.length(); at++) {
                char c = line.charAt(at);
                if (c == ':' && (at + 1 == line.length() || line.charAt(at + 1) == ' ' || flow > 0 && ",[]{}".indexOf(line.charAt(at + 1)) >= 0)) break;
                if (c == '#' && line.charAt(at - 1) == ' ' || flow > 0 && ",[]{}".indexOf(c) >= 0) break;
                if (c != ' ') end = at + 1;
            }
            return Math.max(end, 1);
        }

        private static boolean key(String line, int at) {
            while (at < line.length() && line.charAt(at) == ' ') at++;
            return at < line.length() && line.charAt(at) == ':' && (at + 1 == line.length() || line.charAt(at + 1) == ' ');
        }

        /** Whether nothing but how the block of text is kept follows its {@code |} or {@code >}. */
        private static boolean header(String line, int at) {
            int end = word(line, at);
            for (int i = at + 1; i < end; i++) if ("+-123456789".indexOf(line.charAt(i)) < 0) return false;
            return line.substring(end).isBlank() || line.substring(end).stripLeading().startsWith("#");
        }

        private static int word(String line, int at) {
            while (at < line.length() && !Character.isWhitespace(line.charAt(at)) && ",]}".indexOf(line.charAt(at)) < 0) at++;
            return at;
        }
    }
}
