package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlAttribute;

import javax.annotation.Nullable;

/**
 * Cuts a page into tags, text and comments: the HTML standard's state machine, after Blink's {@code html_tokenizer.cc}
 * (BSD-2-Clause, © 2008 Apple Inc., 2009 Torch Mobile Inc., 2010 Google Inc.). The whole text is here, so a state that
 * only repeats is a loop, and a token is made where it ends.
 *
 * <pre>{@code
 * HtmlTokenizer tokens = new HtmlTokenizer(text);
 * for (HtmlToken token = tokens.next(); token.type != HtmlToken.Type.EOF; token = tokens.next()) ...
 * }</pre>
 *
 * <p>What follows some tags is read another way, and only the tree knows which: {@link HtmlTreeBuilder} calls
 * {@link #read} for them, and says through {@link #foreign} whether {@code <![CDATA[} means anything.</p>
 */
final class HtmlTokenizer {

    /** How the text up to the next tag is read. */
    enum Mode { DATA, RCDATA, RAWTEXT, SCRIPT, PLAINTEXT, CDATA }

    private static final char REPLACEMENT = '\uFFFD';

    private final String text;
    private final int length;
    private int at;
    private Mode mode = Mode.DATA;
    /** The tag whose end the mode waits for; null where only the text's end does. */
    @Nullable
    private String until;
    /** Whether the element being filled is SVG's or MathML's. */
    boolean foreign;

    /** Where the text starts in the page's own. */
    private final int base;

    HtmlTokenizer(String text) {
        this(text, 0);
    }

    HtmlTokenizer(String text, int base) {
        this.text = text;
        this.length = text.length();
        this.base = base;
    }

    /** A byte order mark is the encoding's, not the page's. */
    void skipByteOrderMark() {
        if (length > 0 && text.charAt(0) == '\uFEFF') at = 1;
    }

    /** Reads what comes next as {@code mode}, up to the end tag of {@code tag}, or to the end where it is null. */
    void read(Mode mode, @Nullable String tag) {
        this.mode = mode;
        this.until = tag;
    }

    HtmlToken next() {
        while (true) {
            int start = at;
            StringBuilder out = new StringBuilder();
            HtmlToken tag = null;
            loop:
            while (at < length) {
                char c = text.charAt(at);
                switch (mode) {
                    case DATA -> {
                        if (c == '<') {
                            if (opensSomething()) break loop;
                            out.append('<');
                            at++;
                        } else if (c == '&') {
                            reference(out);
                        } else {
                            take(out, false);
                        }
                    }
                    case RCDATA, RAWTEXT -> {
                        if (c == '<' && closes()) break loop;
                        if (c == '&' && mode == Mode.RCDATA) reference(out);
                        else take(out, true);
                    }
                    case SCRIPT -> {
                        script(out);
                        break loop;
                    }
                    case PLAINTEXT -> take(out, true);
                    case CDATA -> {
                        if (text.startsWith("]]>", at)) {
                            at += 3;
                            mode = Mode.DATA;
                            // Text before it and after it is one text
                            continue;
                        }
                        take(out, false);
                    }
                }
            }
            if (out.length() > 0) {
                HtmlToken token = new HtmlToken(HtmlToken.Type.TEXT);
                token.data = out.toString();
                token.from = base + start;
                token.to = base + at;
                return token;
            }
            if (at >= length) {
                HtmlToken token = new HtmlToken(HtmlToken.Type.EOF);
                token.from = token.to = base + length;
                return token;
            }
            start = at;
            tag = markup();
            if (tag != null) {
                tag.from = base + start;
                tag.to = base + at;
                return tag;
            }
        }
    }

    // ── Characters ──────────────────────────────────────────────────────────────

    /** The character here, a line's end as one {@code \n}; -1 at the end. */
    private int peek() {
        if (at >= length) return -1;
        char c = text.charAt(at);
        return c == '\r' ? '\n' : c;
    }

    private void advance() {
        if (text.charAt(at) == '\r' && at + 1 < length && text.charAt(at + 1) == '\n') at++;
        at++;
    }

    private void take(StringBuilder out, boolean replaceNull) {
        char c = (char) peek();
        out.append(c == 0 && replaceNull ? REPLACEMENT : c);
        advance();
    }

    private void reference(StringBuilder out) {
        int end = HtmlEntities.read(text, at, false, out);
        if (end < 0) {
            out.append('&');
            end = at + 1;
        }
        at = end;
    }

    static boolean space(int c) {
        return c == ' ' || c == '\n' || c == '\t' || c == '\f' || c == '\r';
    }

    private static boolean letter(int c) {
        return (c | 0x20) >= 'a' && (c | 0x20) <= 'z';
    }

    /** Lower case, for the letters of ASCII alone, and no null. */
    private static char lower(int c) {
        return c >= 'A' && c <= 'Z' ? (char) (c + 32) : c == 0 ? REPLACEMENT : (char) c;
    }

    // ── Where text ends ─────────────────────────────────────────────────────────

    /** Whether the {@code <} here starts a tag or a comment; at the very end, or before a space, it is text. */
    private boolean opensSomething() {
        if (at + 1 >= length) return false;
        char c = text.charAt(at + 1);
        // </ at the end is text too
        return letter(c) || c == '!' || c == '?' || c == '/' && at + 2 < length;
    }

    /** Whether {@code </until} is here, with what may follow a name. */
    private boolean closes() {
        if (until == null) return false;
        int end = at + 2 + until.length();
        return end < length && text.charAt(at + 1) == '/' && text.regionMatches(true, at + 2, until, 0, until.length())
                && (space(text.charAt(end)) || text.charAt(end) == '/' || text.charAt(end) == '>');
    }

    /**
     * A script's text, up to its end tag. Inside {@code <!--} a {@code <script} is text and so is the end tag after it,
     * until {@code -->}.
     */
    private void script(StringBuilder out) {
        boolean escaped = false, twice = false;
        while (at < length) {
            char c = text.charAt(at);
            if (c == '<') {
                if (!twice && closes()) return;
                if (!escaped && text.startsWith("<!--", at)) {
                    escaped = true;
                    out.append("<!--");
                    at += 4;
                    // <!--> and <!---> are already closed
                    if (text.startsWith("->", at)) {
                        out.append("->");
                        at += 2;
                        escaped = false;
                    } else if (text.startsWith(">", at)) {
                        out.append('>');
                        at++;
                        escaped = false;
                    }
                    continue;
                }
                if (escaped) {
                    boolean end = text.startsWith("</", at);
                    int name = at + (end ? 2 : 1), after = name + 6;
                    if (end == twice && after < length && text.regionMatches(true, name, "script", 0, 6)
                            && (space(text.charAt(after)) || text.charAt(after) == '/' || text.charAt(after) == '>')) {
                        out.append(text, at, after);
                        at = after;
                        take(out, true);
                        twice = !twice;
                        continue;
                    }
                }
            } else if (c == '-' && escaped && text.startsWith("-->", at)) {
                out.append("-->");
                at += 3;
                escaped = twice = false;
                continue;
            }
            take(out, true);
        }
    }

    // ── Tags, comments and doctypes ─────────────────────────────────────────────

    /** What the {@code <} here starts; null where it makes nothing. */
    @Nullable
    private HtmlToken markup() {
        char c = text.charAt(at + 1);
        if (c == '/') {
            char name = text.charAt(at + 2);
            if (letter(name)) {
                at += 2;
                return tag(HtmlToken.Type.END);
            }
            at += 2;
            if (name == '>') {
                at++;
                return null;
            }
            return bogus();
        }
        if (c == '!') {
            at += 2;
            if (text.startsWith("--", at)) {
                at += 2;
                return comment();
            }
            if (text.regionMatches(true, at, "doctype", 0, 7)) {
                at += 7;
                return doctype();
            }
            if (foreign && text.startsWith("[CDATA[", at)) {
                at += 7;
                mode = Mode.CDATA;
                return null;
            }
            return bogus();
        }
        if (c == '?') {
            return instruction();
        }
        at++;
        return tag(HtmlToken.Type.START);
    }

    /** From its name's first letter. Null where the page ends inside it. */
    @Nullable
    private HtmlToken tag(HtmlToken.Type type) {
        HtmlToken made = new HtmlToken(type);
        StringBuilder name = new StringBuilder();
        int c;
        while ((c = peek()) >= 0 && !space(c) && c != '/' && c != '>') {
            name.append(lower(c));
            advance();
        }
        made.name = name.toString();
        // Whatever the text was read as ends with this tag
        mode = Mode.DATA;
        while (true) {
            while ((c = peek()) >= 0 && (space(c) || c == '/')) {
                advance();
                if (c == '/' && peek() == '>') made.selfClosing = true;
            }
            if (c < 0) return null;
            if (c == '>') {
                at++;
                return made;
            }
            if (!attribute(made)) return null;
        }
    }

    private boolean attribute(HtmlToken tag) {
        StringBuilder name = new StringBuilder();
        // A = that starts a name is part of it
        name.append(lower(peek()));
        advance();
        int c;
        while ((c = peek()) >= 0 && !space(c) && c != '/' && c != '>' && c != '=') {
            name.append(lower(c));
            advance();
        }
        while ((c = peek()) >= 0 && space(c)) advance();
        StringBuilder value = new StringBuilder();
        if (c == '=') {
            advance();
            while ((c = peek()) >= 0 && space(c)) advance();
            if (c == '"' || c == '\'') {
                advance();
                int quote = c;
                while ((c = peek()) >= 0 && c != quote) value(c, value);
                if (c < 0) return false;
                advance();
            } else {
                while ((c = peek()) >= 0 && !space(c) && c != '>') value(c, value);
            }
        }
        if (c < 0 && at >= length) return false;
        String named = name.toString();
        // The first of a name counts
        if (tag.attribute(named) == null) tag.attributes.add(new HtmlAttribute(named, value.toString()));
        return true;
    }

    private void value(int c, StringBuilder out) {
        if (c == '&') {
            int end = HtmlEntities.read(text, at, true, out);
            if (end >= 0) {
                at = end;
                return;
            }
        }
        take(out, true);
    }

    /** Anything up to the next {@code >}. */
    private HtmlToken bogus() {
        StringBuilder out = new StringBuilder();
        while (at < length && text.charAt(at) != '>') take(out, true);
        if (at < length) at++;
        return comment(out);
    }

    /** {@code <?name data>}, or with {@code ?>}. Null where the page ends inside it. */
    @Nullable
    private HtmlToken instruction() {
        int name = at + 2, end = name;
        while (end < length && (letter(text.charAt(end)) || text.charAt(end) == '_'
                || end > name && (text.charAt(end) == '-' || text.charAt(end) >= '0' && text.charAt(end) <= '9'))) end++;
        String target = text.substring(name, end);
        if (end >= length) {
            at = length;
            return null;
        }
        char after = text.charAt(end);
        if (end == name || !space(after) && after != '>' && after != '?' || target.equalsIgnoreCase("xml")
                || target.equalsIgnoreCase("xml-stylesheet")) return bogusAt(at + 1);
        at = end;
        spaces();
        StringBuilder out = new StringBuilder();
        while (at < length && text.charAt(at) != '>') {
            if (text.startsWith("?>", at)) at++;
            else take(out, true);
        }
        if (at >= length) return null;
        at++;
        HtmlToken made = new HtmlToken(HtmlToken.Type.INSTRUCTION);
        made.name = target;
        made.data = out.toString();
        return made;
    }

    private HtmlToken bogusAt(int from) {
        at = from;
        return bogus();
    }

    private static HtmlToken comment(CharSequence data) {
        HtmlToken made = new HtmlToken(HtmlToken.Type.COMMENT);
        made.data = data.toString();
        return made;
    }

    /** From past {@code <!--}. {@code -->} ends it, and so does {@code --!>}. */
    private HtmlToken comment() {
        StringBuilder out = new StringBuilder();
        if (text.startsWith(">", at)) {
            at++;
            return comment(out);
        }
        if (text.startsWith("->", at)) {
            at += 2;
            return comment(out);
        }
        while (at < length) {
            if (text.charAt(at) == '-' && text.startsWith("--", at)) {
                if (text.startsWith("-->", at)) {
                    at += 3;
                    return comment(out);
                }
                if (text.startsWith("--!>", at)) {
                    at += 4;
                    return comment(out);
                }
                // The page ends inside what would have closed it
                if (at + 2 >= length || text.startsWith("--!", at) && at + 3 >= length) {
                    at = length;
                    return comment(out);
                }
            } else if (text.charAt(at) == '-' && at + 1 >= length) {
                at = length;
                return comment(out);
            }
            take(out, true);
        }
        return comment(out);
    }

    /** From past {@code <!doctype}. */
    private HtmlToken doctype() {
        HtmlToken made = new HtmlToken(HtmlToken.Type.DOCTYPE);
        spaces();
        StringBuilder name = new StringBuilder();
        int c;
        while ((c = peek()) >= 0 && !space(c) && c != '>') {
            name.append(lower(c));
            advance();
        }
        made.name = name.toString();
        made.forceQuirks = name.length() == 0;
        spaces();
        if (text.regionMatches(true, at, "public", 0, 6)) {
            at += 6;
            made.publicId = identifier(made);
            // An identifier the page broke off inside ends the doctype there
            if (made.publicId != null && !made.forceQuirks) {
                spaces();
                if (peek() == '"' || peek() == '\'') made.systemId = identifier(made);
                else if (peek() != '>') made.forceQuirks = true;
            }
        } else if (text.regionMatches(true, at, "system", 0, 6)) {
            at += 6;
            made.systemId = identifier(made);
        } else if (peek() >= 0 && peek() != '>') {
            made.forceQuirks = true;
        }
        spaces();
        if (at >= length) made.forceQuirks = true;
        while (at < length && text.charAt(at) != '>') at++;
        if (at < length) at++;
        return made;
    }

    private void spaces() {
        while (at < length && space(text.charAt(at))) at++;
    }

    @Nullable
    private String identifier(HtmlToken doctype) {
        spaces();
        int quote = peek();
        if (quote != '"' && quote != '\'') {
            doctype.forceQuirks = true;
            return null;
        }
        advance();
        StringBuilder out = new StringBuilder();
        int c;
        while ((c = peek()) >= 0 && c != quote && c != '>') take(out, true);
        if (c == quote) advance();
        else doctype.forceQuirks = true;
        return out.toString();
    }
}
