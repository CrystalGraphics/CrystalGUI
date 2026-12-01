package com.crystalgui.style.selector;

import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssTokenizer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads a {@link Selector} from {@link CssTokenizer}'s tokens.
 *
 * <p>Ported from Blink's {@code CSSSelectorParser} ({@code css_selector_parser.cc}, BSD-3-Clause): a selector that
 * cannot be read is dropped from {@code :is()} and {@code :where()}, and makes the whole of a {@code :not()} invalid.
 * It differs after {@code ::part()}: a class or an id can follow too, and nothing there can have a combinator.</p>
 */
final class SelectorParser {

    /** Brackets nested deeper than this make the selector invalid, rather than overflow the stack. */
    private static final int MAX_NESTING = 64;

    /** Where a selector is, which limits what it can hold. */
    private enum Place {
        TOP,
        /** In another selector's brackets. */
        BRACKETS,
        /** In brackets that follow a {@code ::part()}. */
        BRACKETS_AFTER_PART
    }

    private final String text;
    private final List<CssToken> types = new ArrayList<>();
    private final List<Integer> starts = new ArrayList<>();
    private final List<Integer> ends = new ArrayList<>();

    /** The token being read. */
    private int at;

    private SelectorParser(String text) {
        this.text = text;
        CssTokenizer tokens = new CssTokenizer(text, false);
        while (tokens.next() != CssToken.EOF) {
            if (tokens.type() == CssToken.COMMENT) continue;
            types.add(tokens.type());
            starts.add(tokens.start());
            ends.add(tokens.end());
        }
    }

    static Selector parse(String text) {
        SelectorParser parser = new SelectorParser(text);
        return parser.selector(0, parser.types.size(), Place.TOP, 0);
    }

    // ── Selectors, lists and compounds ──────────────────────────────────────────────────────────

    /** Reads tokens {@code from} up to {@code to}, which are one selector. */
    private Selector selector(int from, int to, Place place, int nesting) {
        if (nesting > MAX_NESTING) throw wrong("its brackets are nested too deeply");
        int end = to;
        while (from < end && types.get(from) == CssToken.WHITESPACE) from++;
        while (end > from && types.get(end - 1) == CssToken.WHITESPACE) end--;
        if (from == end) throw wrong("a selector is missing");
        at = from;
        List<CompoundSelector> compounds = new ArrayList<>();
        List<Selector.Combinator> combinators = new ArrayList<>();
        while (true) {
            CompoundSelector compound = compound(end, place, nesting);
            compounds.add(compound);
            if (at == end) return new Selector(compounds, combinators);
            combinators.add(combinator(end));
            if (compound.pseudoElement() != null) throw wrong("nothing can be chosen from a pseudo-element");
            if (place == Place.BRACKETS_AFTER_PART) throw wrong("after '::part()', only the part itself can be tested");
        }
    }

    private Selector.Combinator combinator(int end) {
        boolean space = skipSpace(end);
        if (isDelimiter(at, '+') || isDelimiter(at, '~')) throw wrong("'" + textOf(at) + "' isn't supported");
        if (isDelimiter(at, '>')) {
            at++;
            skipSpace(end);
            if (at == end) throw wrong("nothing follows '>'");
            return Selector.Combinator.CHILD;
        }
        if (!space) throw unexpected();
        return Selector.Combinator.DESCENDANT;
    }

    /** Reads a comma-separated list. A {@code forgiving} one drops each selector that cannot be read. */
    private SelectorList list(int from, int to, boolean forgiving, Place place, int nesting) {
        if (nesting > MAX_NESTING) throw wrong("its brackets are nested too deeply");
        List<Selector> out = new ArrayList<>();
        int depth = 0;
        int start = from;
        for (int i = from; i <= to; i++) {
            if (i < to) {
                if (types.get(i).opens()) depth++;
                else if (types.get(i).closes()) depth--;
                if (depth > 0 || types.get(i) != CssToken.COMMA) continue;
            }
            try {
                out.add(selector(start, i, place, nesting));
            } catch (IllegalArgumentException unreadable) {
                if (!forgiving) throw unreadable;
            }
            start = i + 1;
        }
        return new SelectorList(out);
    }

    private CompoundSelector compound(int end, Place place, int nesting) {
        List<SimpleSelector> simple = new ArrayList<>();
        List<SimpleSelector> after = new ArrayList<>();
        SimpleSelector pseudoElement = null;
        int first = at;
        while (at < end && types.get(at) != CssToken.WHITESPACE && !isDelimiter(at, '>') && !isDelimiter(at, '+')
                && !isDelimiter(at, '~')) {
            if (pseudoElement != null && pseudoElement.kind() == SimpleSelector.Kind.HIGHLIGHT) {
                throw wrong("nothing can follow '::highlight()'");
            }
            if (types.get(at) == CssToken.IDENT || isDelimiter(at, '*')) {
                if (at > first) throw wrong("'" + textOf(at) + "' has to come before any class, id or state");
                if (place == Place.BRACKETS_AFTER_PART) throw wrong("after '::part()', a type can't be tested");
                simple.add(type());
                continue;
            }
            SimpleSelector next = simple(end, place, pseudoElement != null, nesting);
            if (next.kind() != SimpleSelector.Kind.PART && next.kind() != SimpleSelector.Kind.HIGHLIGHT) {
                (pseudoElement == null ? simple : after).add(next);
            } else if (pseudoElement == null) {
                pseudoElement = next;
            } else {
                throw wrong("it can only have one pseudo-element");
            }
        }
        if (at == first) throw at < end ? unexpected() : wrong("a selector is missing");
        return new CompoundSelector(simple, pseudoElement, after);
    }

    private SimpleSelector type() {
        SimpleSelector type = isDelimiter(at, '*') ? SimpleSelector.named(SimpleSelector.Kind.UNIVERSAL, "*")
                : SimpleSelector.named(SimpleSelector.Kind.TYPE, name(at));
        at++;
        if (isDelimiter(at, '|')) throw wrong("'|' isn't supported");
        return type;
    }

    // ── Simple selectors ────────────────────────────────────────────────────────────────────────

    private SimpleSelector simple(int end, Place place, boolean afterPart, int nesting) {
        CssToken type = types.get(at);
        if (type == CssToken.HASH) return SimpleSelector.named(SimpleSelector.Kind.ID, name(at++).substring(1));
        if (type == CssToken.COLON) return pseudo(end, place, afterPart, nesting);
        if (type == CssToken.LEFT_BRACKET) {
            throw wrong("attribute selectors aren't supported. Use a class or ':state()'");
        }
        if (type == CssToken.NUMBER && textOf(at).startsWith(".")) {
            throw wrong("'" + textOf(at) + "': a class can't start with a number");
        }
        if (!isDelimiter(at, '.')) throw unexpected();
        at++;
        if (at == end || types.get(at) != CssToken.IDENT) throw wrong("'.' needs a class straight after it");
        return SimpleSelector.named(SimpleSelector.Kind.CLASS, name(at++));
    }

    private SimpleSelector pseudo(int end, Place place, boolean afterPart, int nesting) {
        at++;
        boolean element = at < end && types.get(at) == CssToken.COLON;
        if (element) at++;
        if (at == end || types.get(at) != CssToken.IDENT && types.get(at) != CssToken.FUNCTION) {
            throw wrong("'" + (element ? "::" : ":") + "' needs a name straight after it");
        }
        if (element && place != Place.TOP) throw wrong("a pseudo-element can't be inside brackets");
        if (types.get(at) == CssToken.IDENT) {
            String name = name(at++);
            if (element) throw unsupportedElement(name);
            return pseudoClass(name);
        }
        String called = name(at).toLowerCase(Locale.ROOT);
        String name = called.substring(0, called.length() - 1);
        int from = at + 1;
        int close = closing(at, end);
        Place inside = afterPart || place == Place.BRACKETS_AFTER_PART ? Place.BRACKETS_AFTER_PART : Place.BRACKETS;
        SimpleSelector out = element ? pseudoElement(name, from, close) : function(name, from, close, inside, nesting);
        // Reading what is inside moved this
        at = Math.min(close + 1, end);
        return out;
    }

    private SimpleSelector pseudoClass(String name) {
        switch (name.toLowerCase(Locale.ROOT)) {
            case "is": case "where": case "not": case "state":
                throw wrong("':" + name + "' needs brackets, with something in them");
            default:
        }
        PseudoClasses state;
        try {
            state = PseudoClasses.lookup(name);
        } catch (IllegalArgumentException unknown) {
            throw wrong("':" + name + "' isn't supported. A state of an element's own is ':state(" + name + ")'");
        }
        return new SimpleSelector(SimpleSelector.Kind.PSEUDO_CLASS, name, state, null);
    }

    private SimpleSelector function(String name, int from, int close, Place inside, int nesting) {
        SimpleSelector.Kind kind;
        switch (name) {
            case "is": kind = SimpleSelector.Kind.IS; break;
            case "where": kind = SimpleSelector.Kind.WHERE; break;
            case "not": kind = SimpleSelector.Kind.NOT; break;
            case "state": return SimpleSelector.named(SimpleSelector.Kind.STATE, onlyName(":state(locked)", from, close));
            default: throw wrong("':" + name + "()' isn't supported");
        }
        boolean forgiving = kind != SimpleSelector.Kind.NOT;
        return new SimpleSelector(kind, name, null, list(from, close, forgiving, inside, nesting + 1));
    }

    private SimpleSelector pseudoElement(String name, int from, int close) {
        if (name.equals("part")) {
            return SimpleSelector.named(SimpleSelector.Kind.PART, onlyName("::part(label)", from, close));
        }
        if (!name.equals("highlight")) throw unsupportedElement(name);
        // NOT A CSS NAME: it is a tree-sitter capture, and those have dots ("function.builtin"). Refusing one once lost
        // the whole user-agent sheet, so no element had a size and the window was black.
        String argument = from == close ? "" : text.substring(starts.get(from), ends.get(close - 1)).trim();
        boolean valid = !argument.isEmpty();
        for (int i = 0; i < argument.length(); i++) {
            valid &= CssTokenizer.isNameChar(argument.charAt(i)) || argument.charAt(i) == '.';
        }
        if (!valid) throw wrong("it needs one name, as '::highlight(keyword)' has");
        return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, argument);
    }

    /** The one name that tokens {@code from} up to {@code to} are, whatever space is around it. */
    private String onlyName(String example, int from, int to) {
        int end = to;
        while (from < end && types.get(from) == CssToken.WHITESPACE) from++;
        while (end > from && types.get(end - 1) == CssToken.WHITESPACE) end--;
        if (end - from != 1 || types.get(from) != CssToken.IDENT) throw wrong("it needs one name, as '" + example + "' has");
        return name(from);
    }

    // ── Tokens ──────────────────────────────────────────────────────────────────────────────────

    private String textOf(int token) {
        return text.substring(starts.get(token), ends.get(token));
    }

    private String name(int token) {
        String name = textOf(token);
        if (name.indexOf('\\') >= 0) throw wrong("'" + name + "': '\\' isn't supported");
        return name;
    }

    private boolean isDelimiter(int token, char c) {
        return token < types.size() && types.get(token) == CssToken.DELIMITER && text.charAt(starts.get(token)) == c;
    }

    private boolean skipSpace(int end) {
        int from = at;
        while (at < end && types.get(at) == CssToken.WHITESPACE) at++;
        return at > from;
    }

    /** What closes the function at {@code open}, or {@code end}: CSS closes whatever is open at the end. */
    private int closing(int open, int end) {
        int depth = 0;
        for (int i = open; i < end; i++) {
            if (types.get(i).opens()) depth++;
            else if (types.get(i).closes() && --depth == 0) return i;
        }
        return end;
    }

    private static IllegalArgumentException unsupportedElement(String name) {
        return wrong("'::" + name + "' isn't supported, only '::part(name)' and '::highlight(name)' are. Use a real"
                + " element, or an overlay, for '::before' and '::after'");
    }

    private IllegalArgumentException unexpected() {
        return wrong("'" + textOf(at) + "' isn't expected there");
    }

    private static IllegalArgumentException wrong(String why) {
        return new IllegalArgumentException(why);
    }
}
