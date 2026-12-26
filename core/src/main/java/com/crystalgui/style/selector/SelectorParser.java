package com.crystalgui.style.selector;

import java.util.Arrays;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a {@link Selector} from {@link CssTokenizer}'s tokens.
 *
 * <p>Ported from Blink's {@code CSSSelectorParser} ({@code css_selector_parser.cc}, BSD-3-Clause): a selector that
 * cannot be read is dropped from {@code :is()} and {@code :where()}, and makes the whole of a {@code :not()} invalid.
 * It differs after {@code ::part()}: a class or an id can follow too, and nothing there can have a combinator.</p>
 */
final class SelectorParser {

    /** The web's states that no element here has, with why. A control that gains the feature adds its state then. */
    private static final Map<String, String> UNSUPPORTED_STATES = Map.of();

    /**
     * Chromium's states that it accepts and that no element here has, so that a sheet written for the web loads whole and
     * the rule never matches, as on a page with no such element: media that plays, fullscreen, a link followed, a
     * value the player has changed, text found by a search, a scrollbar's buttons. A control that gains one adds it then.
     */
    private static final Set<String> NEVER_STATES = Set.of(
            "visited", "target-within", "user-valid", "user-invalid", "in-range", "out-of-range", "autofill",
            "-webkit-autofill", "-webkit-drag", "fullscreen", "-webkit-full-screen", "-webkit-full-screen-ancestor",
            "-webkit-full-page-media", "picture-in-picture", "xr-overlay", "window-inactive", "current", "past", "future",
            "playing", "paused", "muted", "seeking", "stalled", "buffering", "volume-locked", "active-option",
            "animated-image", "corner-present", "decrement", "increment", "double-button", "single-button", "no-button",
            "horizontal", "vertical", "start", "end", "granted", "interest-source", "interest-target",
            "navigation-source", "overscroll-closed", "overscroll-open", "tool-form-active", "tool-submit-active",
            "filtered", "link-to", "unbounded", "skeleton");

    /** Chromium's pseudo-elements that nothing here draws or generates: they read, and style nothing. */
    private static final Set<String> NEVER_ELEMENTS = Set.of(
            "-webkit-resizer", "-webkit-scrollbar", "-webkit-scrollbar-button", "-webkit-scrollbar-corner",
            "-webkit-scrollbar-thumb", "-webkit-scrollbar-track", "-webkit-scrollbar-track-piece", "checkmark", "column",
            "cue", "details-content", "expand-icon", "file-selector-button", "first-letter", "first-line",
            "grammar-error", "interest-button", "permission-icon", "picker-icon", "search-text",
            "spelling-error", "target-text", "select-listbox");

    /** A state name no {@code setState} can set, since a CSS name has no space: what a never-matching state is. */
    private static SimpleSelector never(String name) {
        return SimpleSelector.named(SimpleSelector.Kind.STATE, "unsupported " + name);
    }

    /** {@code ::backdrop}'s name among the highlights: a real element behind a modal dialog. */
    private static final String BACKDROP = "::backdrop";

    /** Brackets nested deeper than this make the selector invalid, rather than overflow the stack. */
    private static final int MAX_NESTING = 64;

    /** Where a selector is, which limits what it can hold. */
    private enum Place {
        TOP,
        /** In another selector's brackets. */
        BRACKETS,
        /** In brackets that follow a {@code ::part()}. */
        BRACKETS_AFTER_PART,
        /** In a {@code :has()}, however deep: no other {@code :has()} can be. */
        IN_HAS
    }

    /** What a selector is read from, when it can start with a combinator. */
    private enum Lead {
        NONE,
        /** An {@code @scope}'s root, which it is below unless it says where. */
        SCOPE,
        /** A {@code :has()}'s anchor, which it always starts from. */
        ANCHOR
    }

    private static final Pattern ATTRIBUTE = Pattern.compile(
            "([\\w-]+)(?:\\s*([~|^$*]?=)\\s*(?:\"([^\"]*)\"|'([^']*)'|([\\w-]+))(?:\\s+([iIsS]))?)?");

    private final String text;
    private final List<CssToken> types = new ArrayList<>();
    private final List<Integer> starts = new ArrayList<>();
    private final List<Integer> ends = new ArrayList<>();

    /** Type names written without a namespace that stand for one with it, as {@code text} for {@code svg:text}. */
    private final Map<String, String> typeNames;

    /** The token being read. */
    private int at;

    private SelectorParser(String written, Map<String, String> typeNames) {
        this.typeNames = typeNames;
        this.text = viewTransitions(written);
        CssTokenizer tokens = new CssTokenizer(this.text, false);
        while (tokens.next() != CssToken.EOF) {
            if (tokens.type() == CssToken.COMMENT) continue;
            types.add(tokens.type());
            starts.add(tokens.start());
            ends.add(tokens.end());
        }
    }

    private static final Pattern VIEW_TRANSITION =
            Pattern.compile("(?::root|html)?::view-transition(-group-children|-group|-image-pair|-old|-new)?(?:\\(\\s*([^)]*?)\\s*\\))?(?![\\w-])");

    /**
     * {@code ::view-transition-old(card)} as the temporary element it names: {@code view-transition-old._vt-card}, and
     * {@code (*.big)} as {@code ._vtc-big}. @see com.crystalgui.ui.dom.ViewTransition
     */
    private static String viewTransitions(String selector) {
        if (!selector.contains("::view-transition")) return selector;
        Matcher found = VIEW_TRANSITION.matcher(selector);
        StringBuilder out = new StringBuilder();
        int depth = 0, scanned = 0;
        while (found.find()) {
            for (; scanned < found.start(); scanned++) {
                char c = selector.charAt(scanned);
                if (c == '(') depth++;
                else if (c == ')') depth--;
            }
            scanned = found.end();
            // In brackets it stays a pseudo-element nothing there can name: :is() drops it, :not() and :has() are refused
            if (depth > 0) continue;
            checkViewTransition(selector, found);
            // A part has no transition of its own: read as a pseudo-element that is never there
            if (selector.lastIndexOf("::part(", found.start()) > selector.lastIndexOf(',', found.start())) {
                found.appendReplacement(out, "::-webkit-resizer");
                continue;
            }
            // The temporary elements are inside the root, so what was tested on it is tested on an ancestor
            boolean onCompound = found.start() > 0 && " \t\r\n\f,>+~(".indexOf(selector.charAt(found.start() - 1)) < 0;
            StringBuilder element = new StringBuilder(onCompound ? " view-transition" : "view-transition");
            if (found.group(1) != null) element.append(found.group(1));
            String argument = found.group(2);
            if (argument != null) {
                String[] parts = argument.split("\\.");
                if (!parts[0].isEmpty() && !parts[0].equals("*")) element.append("._vt-").append(parts[0]);
                for (int i = 1; i < parts.length; i++) element.append("._vtc-").append(parts[i]);
            }
            found.appendReplacement(out, Matcher.quoteReplacement(element.toString()));
        }
        found.appendTail(out);
        return out.toString();
    }

    private static final String NAME_PART = CssTokenizer.NAME.pattern();
    private static final Pattern VIEW_TRANSITION_ARGUMENT =
            Pattern.compile("(?:\\*|" + NAME_PART + ")?(?:\\." + NAME_PART + ")*");

    /** Only the four parts take an argument, a name and classes, and only {@code :only-child}, or {@code :not()} of it, may follow one. */
    private static void checkViewTransition(String selector, Matcher found) {
        String argument = found.group(2);
        boolean part = found.group(1) != null;
        if (part != (argument != null) || argument != null && (argument.isEmpty()
                || !VIEW_TRANSITION_ARGUMENT.matcher(argument).matches() || Arrays.stream(argument.split("\\.")).anyMatch(CssTokenizer::isReserved))) {
            throw wrong("'" + found.group().trim() + "' needs a name, '*' or a class in its brackets, and only a part takes them");
        }
        int after = found.end();
        // The whole of ::view-transition takes nothing
        while (part) {
            if (selector.startsWith(":only-child", after)) after += ":only-child".length();
            // Selectors 4's logical combination of it, which window-motion.css uses
            else if (selector.startsWith(":not(:only-child)", after)) after += ":not(:only-child)".length();
            else break;
        }
        while (after < selector.length() && Character.isWhitespace(selector.charAt(after))) after++;
        if (after < selector.length() && selector.charAt(after) != ',') {
            throw wrong("only ':only-child' can follow '" + found.group().trim() + "'");
        }
    }

    static Selector parse(String text, Map<String, String> typeNames) {
        SelectorParser parser = new SelectorParser(text, typeNames);
        return parser.selector(0, parser.types.size(), Place.TOP, 0, Lead.NONE);
    }

    static Selector parseScoped(String text, Map<String, String> typeNames) {
        SelectorParser parser = new SelectorParser(text, typeNames);
        return parser.selector(0, parser.types.size(), Place.TOP, 0, Lead.SCOPE);
    }

    static SelectorList parseList(String text, boolean scoped, Map<String, String> typeNames) {
        SelectorParser parser = new SelectorParser(text, typeNames);
        return parser.list(0, parser.types.size(), false, Place.BRACKETS, 0, scoped ? Lead.SCOPE : Lead.NONE);
    }

    // ── Selectors, lists and compounds ──────────────────────────────────────────────────────────

    /** {@code :where(:scope)}: the scope's root, adding nothing to the specificity. */
    private static CompoundSelector scopeRoot() {
        SimpleSelector scope = SimpleSelector.named(SimpleSelector.Kind.SCOPE, "scope");
        SelectorList list = new SelectorList(List.of(
                new Selector(List.of(new CompoundSelector(List.of(scope), null, List.of())), List.of())));
        return new CompoundSelector(List.of(
                new SimpleSelector(SimpleSelector.Kind.WHERE, "where", null, list, null, null)), null, List.of());
    }

    /** The compound a {@code :has()} entry starts from, which only the element asked about passes. */
    private static CompoundSelector anchor() {
        return new CompoundSelector(List.of(SimpleSelector.named(SimpleSelector.Kind.ANCHOR, "has")), null, List.of());
    }

    /**
     * Reads tokens {@code from} up to {@code to}, which are one selector.
     *
     * @param lead what it is read from, if anything
     */
    private Selector selector(int from, int to, Place place, int nesting, Lead lead) {
        if (nesting > MAX_NESTING) throw wrong("its brackets are nested too deeply");
        int end = to;
        while (from < end && types.get(from) == CssToken.WHITESPACE) from++;
        while (end > from && types.get(end - 1) == CssToken.WHITESPACE) end--;
        if (from == end) throw wrong("a selector is missing");
        at = from;
        List<CompoundSelector> compounds = new ArrayList<>();
        List<Selector.Combinator> combinators = new ArrayList<>();
        boolean relative = lead != Lead.NONE && (isDelimiter(at, '>') || isDelimiter(at, '+') || isDelimiter(at, '~'));
        if (relative) {
            compounds.add(lead == Lead.SCOPE ? scopeRoot() : anchor());
            combinators.add(combinator(end));
        }
        while (true) {
            CompoundSelector compound = compound(end, place, nesting);
            compounds.add(compound);
            if (at == end) {
                Selector read = new Selector(compounds, combinators);
                if (lead == Lead.NONE || relative || lead == Lead.SCOPE && read.namesScope()) return read;
                compounds.add(0, lead == Lead.SCOPE ? scopeRoot() : anchor());
                combinators.add(0, Selector.Combinator.DESCENDANT);
                return new Selector(compounds, combinators);
            }
            combinators.add(combinator(end));
            if (compound.pseudoElement() != null) throw wrong("nothing can be chosen from a pseudo-element");
            if (place == Place.BRACKETS_AFTER_PART) throw wrong("after '::part()', only the part itself can be tested");
        }
    }

    private Selector.Combinator combinator(int end) {
        boolean space = skipSpace(end);
        Selector.Combinator combinator = isDelimiter(at, '>') ? Selector.Combinator.CHILD
                : isDelimiter(at, '+') ? Selector.Combinator.NEXT_SIBLING
                : isDelimiter(at, '~') ? Selector.Combinator.SUBSEQUENT_SIBLING : null;
        if (combinator == null) {
            if (!space) throw unexpected();
            return Selector.Combinator.DESCENDANT;
        }
        String written = textOf(at++);
        skipSpace(end);
        if (at == end) throw wrong("nothing follows '" + written + "'");
        return combinator;
    }

    /** Reads a comma-separated list. A {@code forgiving} one drops each selector that cannot be read. */
    private SelectorList list(int from, int to, boolean forgiving, Place place, int nesting, Lead lead) {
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
                out.add(selector(start, i, place, nesting, lead));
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
        boolean inert = false;
        int first = at;
        while (at < end && types.get(at) != CssToken.WHITESPACE && !isDelimiter(at, '>') && !isDelimiter(at, '+')
                && !isDelimiter(at, '~')) {
            if (types.get(at) == CssToken.IDENT || isDelimiter(at, '*')) {
                if (at > first) throw wrong("'" + textOf(at) + "' has to come before any class, id or state");
                if (place == Place.BRACKETS_AFTER_PART) throw wrong("after '::part()', a type can't be tested");
                simple.add(type());
                continue;
            }
            SimpleSelector next = simple(end, place, pseudoElement != null, nesting);
            if (!next.isPseudoElement()) {
                if (pseudoElement != null && !takesState(pseudoElement, next, after)) {
                    throw wrong("'" + textOf(at - 1) + "' can't follow '" + written(pseudoElement) + "'");
                }
                (pseudoElement == null ? simple : after).add(next);
            } else if (pseudoElement != null && inert(pseudoElement, next)) {
                inert = true;
            } else if (pseudoElement == null) {
                pseudoElement = next;
            } else if (followsElement(pseudoElement, next)) {
                after.add(next);       // `::part(label)::before`, `::slotted(p)::marker`
            } else {
                throw wrong("it can only have one pseudo-element");
            }
        }
        if (at == first) throw at < end ? unexpected() : wrong("a selector is missing");
        if (inert) {
            simple.add(never("pseudo-element"));
            // Filed as an ordinary rule, which the state above keeps from matching
            if (pseudoElement.kind() != SimpleSelector.Kind.HIGHLIGHT) {
                pseudoElement = SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, "::never");
            }
        }
        return new CompoundSelector(simple, pseudoElement, after);
    }

    /** A pseudo-element as a sheet writes it, for a message. */
    private static String written(SimpleSelector pseudoElement) {
        return switch (pseudoElement.kind()) {
            case PART -> "::part()";
            case SLOTTED -> "::slotted()";
            default -> pseudoElement.name().startsWith("::") ? pseudoElement.name() : "::highlight()";
        };
    }

    /** Whether {@code next} can be written after {@code first}, both pseudo-elements, though nothing draws the pair. */
    private static boolean inert(SimpleSelector first, SimpleSelector next) {
        String name = next.name();
        if (first.kind() == SimpleSelector.Kind.PART) {
            return name.equals(BACKDROP) || name.equals("::-webkit-resizer");
        }
        return switch (first.name()) {
            case "::picker" -> name.equals("::before") || name.equals("::after") || name.equals("::picker")
                    || name.equals("placeholder") || name.equals(GeneratedContent.MARKER);
            case "::before", "::after" -> name.equals(GeneratedContent.MARKER);
            case "::column" -> name.equals("::scroll-marker");
            default -> false;
        };
    }

    /** Whether {@code next} is a pseudo-element of the element that {@code first} chooses in another tree. */
    private static boolean followsElement(SimpleSelector first, SimpleSelector next) {
        String name = next.name();
        if (next.kind() != SimpleSelector.Kind.HIGHLIGHT || name.equals(BACKDROP)) return false;
        if (first.kind() == SimpleSelector.Kind.PART) return true;
        return first.kind() == SimpleSelector.Kind.SLOTTED
                && (name.startsWith("::") || name.equals("placeholder"))
                // A slotted element's first letter and line are not its to style
                && !name.startsWith("::first-");
    }

    /** Whether the state or class {@code next} can follow {@code pseudoElement}, with {@code after} already there. */
    private static boolean takesState(SimpleSelector pseudoElement, SimpleSelector next, List<SimpleSelector> after) {
        if (pseudoElement.kind() == SimpleSelector.Kind.PART) {
            // `::part(a)::before:state(x)`: the generated element is no custom element
            return next.kind() != SimpleSelector.Kind.STATE || next.name().startsWith("unsupported ")
                    || after.stream().noneMatch(each -> each.kind() == SimpleSelector.Kind.HIGHLIGHT);
        }
        String name = pseudoElement.name();
        if (pseudoElement.kind() == SimpleSelector.Kind.SLOTTED) {
            // `:is()` and `:where()` of nothing, which match nothing
            return (next.kind() == SimpleSelector.Kind.IS || next.kind() == SimpleSelector.Kind.WHERE)
                    && next.list().selectors().isEmpty();
        }
        boolean state = next.kind() != SimpleSelector.Kind.CLASS && next.kind() != SimpleSelector.Kind.ID
                && next.kind() != SimpleSelector.Kind.ATTRIBUTE;
        // A search's text takes one state: whether it is the current find, or not
        if (name.equals("::search-text")) return after.isEmpty() && isCurrent(next);
        return name.startsWith("::scroll-") || name.equals("::file-selector-button") && state;
    }

    private static boolean isCurrent(SimpleSelector test) {
        if (test.kind() == SimpleSelector.Kind.NOT) {
            List<Selector> of = test.list().selectors();
            return of.size() == 1 && of.get(0).compounds().size() == 1
                    && of.get(0).compounds().get(0).simple().size() == 1
                    && isCurrent(of.get(0).compounds().get(0).simple().get(0));
        }
        return test.kind() == SimpleSelector.Kind.STATE && test.name().equals("unsupported current");
    }

    private SimpleSelector type() {
        SimpleSelector type = isDelimiter(at, '*') ? SimpleSelector.named(SimpleSelector.Kind.UNIVERSAL, "*")
                : SimpleSelector.named(SimpleSelector.Kind.TYPE, name(at));
        at++;
        if (!isDelimiter(at, '|')) {
            String full = type.kind() == SimpleSelector.Kind.TYPE ? typeNames.get(type.name()) : null;
            return full == null ? type : SimpleSelector.named(SimpleSelector.Kind.TYPE, full);
        }
        // A namespace: `mymod|gauge` is the type mymod:gauge, a mod's own element. There's no @namespace to declare it
        if (type.kind() == SimpleSelector.Kind.UNIVERSAL) {
            if (!isDelimiter(at + 1, '*')) {
                throw wrong("'*|' takes '*' alone: name the namespace, as in 'mymod|gauge'");
            }
            at += 2;
            return type;
        }
        at++;
        if (at >= types.size() || types.get(at) != CssToken.IDENT) throw wrong("'|' needs a type straight after it");
        String local = name(at);
        at++;
        return SimpleSelector.named(SimpleSelector.Kind.TYPE, type.name() + ":" + local);
    }

    // ── Simple selectors ────────────────────────────────────────────────────────────────────────

    private SimpleSelector simple(int end, Place place, boolean afterPart, int nesting) {
        CssToken type = types.get(at);
        if (type == CssToken.HASH) return SimpleSelector.named(SimpleSelector.Kind.ID, name(at++).substring(1));
        if (type == CssToken.COLON) return pseudo(end, place, afterPart, nesting);
        if (type == CssToken.LEFT_BRACKET) return attribute(end);
        if (type == CssToken.NUMBER && textOf(at).startsWith(".")) {
            throw wrong("'" + textOf(at) + "': a class can't start with a number");
        }
        if (!isDelimiter(at, '.')) throw unexpected();
        at++;
        if (at == end || types.get(at) != CssToken.IDENT) throw wrong("'.' needs a class straight after it");
        return SimpleSelector.named(SimpleSelector.Kind.CLASS, name(at++));
    }

    /** {@code [name]}, {@code [name=value]} and the other operators, with an {@code i} after to ignore case. */
    private SimpleSelector attribute(int end) {
        int open = at++;
        int close = open;
        while (close < end && types.get(close) != CssToken.RIGHT_BRACKET) close++;
        if (close == end) throw wrong("'[' needs its ']'");
        String inside = text.substring(ends.get(open), starts.get(close)).trim();
        at = close + 1;
        // No attribute has a namespace, so "any" and "none" are both the name alone
        if (inside.startsWith("*|")) inside = inside.substring(2);
        else if (inside.startsWith("|")) inside = inside.substring(1);
        Matcher read = ATTRIBUTE.matcher(inside);
        if (!read.matches()) throw wrong("'[" + inside + "]' isn't an attribute selector");
        String name = read.group(1);
        if (name.equalsIgnoreCase("id")) throw wrong("write an id as '#name'");
        if (name.equalsIgnoreCase("class")) name = "class";
        if (read.group(2) == null) return SimpleSelector.attribute(name, null);
        String value = read.group(3) != null ? read.group(3) : read.group(4) != null ? read.group(4) : read.group(5);
        return SimpleSelector.attribute(name,
                new SimpleSelector.Value(read.group(2), value, "i".equalsIgnoreCase(read.group(6))));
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
            // `::before` and `::after`, one colon too, as CSS 2 wrote them
            if (name.equalsIgnoreCase("before") || name.equalsIgnoreCase("after")) {
                return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, "::" + name.toLowerCase(Locale.ROOT));
            }
            // `::placeholder` and `::selection` are paint-only on the field they are written for, as a highlight is
            if (element && (name.equalsIgnoreCase("placeholder") || name.equalsIgnoreCase("selection"))) {
                return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, name.toLowerCase(Locale.ROOT));
            }
            if (element && name.equalsIgnoreCase("marker")) {
                return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, GeneratedContent.MARKER);
            }
            if (element && (name.equalsIgnoreCase("scroll-marker") || name.equalsIgnoreCase("scroll-marker-group"))) {
                return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, "::" + name.toLowerCase(Locale.ROOT));
            }
            if (element && name.equalsIgnoreCase("backdrop")) {
                return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, BACKDROP);
            }
            if (element && NEVER_ELEMENTS.contains(name.toLowerCase(Locale.ROOT))) {
                return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, "::" + name.toLowerCase(Locale.ROOT));
            }
            if (element) throw unsupportedElement(name);
            boolean ofPart = afterPart || place == Place.BRACKETS_AFTER_PART;
            // A printed page's sides, which a part is not
            if (ofPart && (name.equalsIgnoreCase("first") || name.equalsIgnoreCase("left")
                    || name.equalsIgnoreCase("right"))) {
                throw notOfPart(name);
            }
            return pseudoClass(name, afterPart || place == Place.BRACKETS_AFTER_PART);
        }
        String called = name(at).toLowerCase(Locale.ROOT);
        String name = called.substring(0, called.length() - 1);
        int from = at + 1;
        int close = closing(at, end);
        Place inside = afterPart || place == Place.BRACKETS_AFTER_PART ? Place.BRACKETS_AFTER_PART
                : place == Place.IN_HAS ? Place.IN_HAS : Place.BRACKETS;
        SimpleSelector out = element ? pseudoElement(name, from, close, nesting)
                : function(name, from, close, inside, nesting);
        // Reading what is inside moved this
        at = Math.min(close + 1, end);
        return out;
    }

    private SimpleSelector pseudoClass(String name, boolean ofPart) {
        SimpleSelector structural;
        switch (name.toLowerCase(Locale.ROOT)) {
            case "is": case "where": case "not": case "has": case "state": case "nth-child": case "nth-last-child":
            case "nth-of-type": case "nth-last-of-type":
                throw wrong("':" + name + "' needs brackets, with something in them");
            case "first-child": structural = first(name, Nth.Side.START, false); break;
            case "last-child": structural = first(name, Nth.Side.END, false); break;
            case "only-child": structural = first(name, Nth.Side.BOTH, false); break;
            case "first-of-type": structural = first(name, Nth.Side.START, true); break;
            case "last-of-type": structural = first(name, Nth.Side.END, true); break;
            case "only-of-type": structural = first(name, Nth.Side.BOTH, true); break;
            case "empty": structural = SimpleSelector.named(SimpleSelector.Kind.EMPTY, name); break;
            case "scope": structural = SimpleSelector.named(SimpleSelector.Kind.SCOPE, name); break;
            case "host": structural = SimpleSelector.named(SimpleSelector.Kind.HOST, name); break;
            // A state the document holds while one runs, so a part may be asked about it
            case "active-view-transition":
                return SimpleSelector.named(SimpleSelector.Kind.STATE, name.toLowerCase(Locale.ROOT));
            default: structural = null;
        }
        if (structural != null) {
            if (ofPart) throw notOfPart(name);
            return structural;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        // Read as the attribute the engine's elements carry for them, so a change to it re-matches as any attribute does
        switch (lower) {
            case "link": case "any-link": case "-webkit-any-link":
                return SimpleSelector.attribute("href", null);
            case "required":
                return SimpleSelector.attribute("required", null);
            case "default":
                return SimpleSelector.attribute("default", null);
            case "optional":
                return optional();
            case "target":
                return SimpleSelector.attribute("is-target", null);
            default:
                if (NEVER_STATES.contains(lower)) return never(lower);
        }
        PseudoClasses state;
        try {
            state = PseudoClasses.lookup(name);
        } catch (IllegalArgumentException unknown) {
            String why = UNSUPPORTED_STATES.get(name);
            if (why != null) throw wrong("':" + name + "' isn't supported: " + why);
            throw wrong("':" + name + "' isn't supported. A state of an element's own is ':state(" + name + ")'");
        }
        return new SimpleSelector(SimpleSelector.Kind.PSEUDO_CLASS, name, state, null, null, null);
    }

    /** {@code :optional}: a control the player can type into that is not marked {@code required}. */
    private static SimpleSelector optional() {
        SimpleSelector required = SimpleSelector.attribute("required", null);
        SimpleSelector notRequired = new SimpleSelector(SimpleSelector.Kind.NOT, "not", null, new SelectorList(List.of(
                new Selector(List.of(new CompoundSelector(List.of(required), null, List.of())), List.of()))), null, null);
        SimpleSelector writable = new SimpleSelector(SimpleSelector.Kind.PSEUDO_CLASS, "read-write", PseudoClasses.READ_WRITE,
                null, null, null);
        return new SimpleSelector(SimpleSelector.Kind.IS, "is", null, new SelectorList(List.of(
                new Selector(List.of(new CompoundSelector(List.of(writable, notRequired), null, List.of())), List.of()))),
                null, null);
    }

    private static SimpleSelector first(String name, Nth.Side side, boolean ofType) {
        return new SimpleSelector(SimpleSelector.Kind.NTH, name, null, null, new Nth(0, 1, side, ofType, null), null);
    }

    private static IllegalArgumentException notOfPart(String name) {
        return wrong("':" + name + "' can't follow '::part()': where a part is in its tree is private");
    }

    private SimpleSelector function(String name, int from, int close, Place inside, int nesting) {
        SimpleSelector.Kind kind;
        switch (name) {
            case "nth-child": case "nth-last-child": case "nth-of-type": case "nth-last-of-type":
                if (inside == Place.BRACKETS_AFTER_PART) throw notOfPart(name);
                return nth(name, from, close, inside, nesting);
            case "host":
                if (inside == Place.BRACKETS_AFTER_PART) throw notOfPart(name);
                SelectorList host = oneCompound(":host(.open)", from, close, inside, nesting);
                if (notWithCombinator(host)) throw wrong("':not()' inside ':host()' can't have a space, '>', '+' or '~'");
                return new SimpleSelector(SimpleSelector.Kind.HOST, name, null, host, null, null);
            case "has":
                if (inside == Place.BRACKETS_AFTER_PART) throw notOfPart(name);
                if (inside == Place.IN_HAS) throw wrong("':has()' can't be used inside ':has()'");
                // Not forgiving: one entry that can't be read drops the selector
                return new SimpleSelector(SimpleSelector.Kind.HAS, name, null,
                        list(from, close, false, Place.IN_HAS, nesting + 1, Lead.ANCHOR), null, null);
            case "is": kind = SimpleSelector.Kind.IS; break;
            case "where": kind = SimpleSelector.Kind.WHERE; break;
            case "not": kind = SimpleSelector.Kind.NOT; break;
            case "active-view-transition-type": return transitionTypes(from, close);
            case "-webkit-any": kind = SimpleSelector.Kind.IS; break;
            // No element has a direction but left to right
            case "dir": {
                String direction = close - from == 1 && types.get(from) == CssToken.IDENT
                        ? name(from).toLowerCase(Locale.ROOT) : "";
                if (!direction.equals("ltr") && !direction.equals("rtl")) throw wrong("':dir()' takes 'ltr' or 'rtl'");
                return direction.equals("ltr") ? new SimpleSelector(SimpleSelector.Kind.PSEUDO_CLASS, "defined",
                        PseudoClasses.DEFINED, null, null, null) : never(name);
            }
            case "lang": {
                // A list of language tags, bare or quoted
                StringBuilder codes = new StringBuilder();
                for (int i = from; i < close; i++) {
                    if (types.get(i) == CssToken.WHITESPACE || types.get(i) == CssToken.COMMA) continue;
                    if (types.get(i) != CssToken.IDENT && types.get(i) != CssToken.STRING) throw wrong("':lang()' takes language tags");
                    if (codes.length() > 0) codes.append(',');
                    codes.append(name(i).replace("\"", "").replace("'", "").toLowerCase(Locale.ROOT));
                }
                if (codes.length() == 0) throw wrong("':lang()' takes a language tag");
                return SimpleSelector.named(SimpleSelector.Kind.LANG, codes.toString());
            }
            // No host is above a tree, so this asks about nothing
            case "host-context":
                if (inside == Place.BRACKETS_AFTER_PART) throw notOfPart(name);
                oneCompound(":host-context(.dark)", from, close, inside, nesting);
                return never(name);
            case "state": return SimpleSelector.named(SimpleSelector.Kind.STATE, onlyName(":state(locked)", from, close));
            default: throw wrong("':" + name + "()' isn't supported");
        }
        boolean forgiving = kind != SimpleSelector.Kind.NOT;
        return new SimpleSelector(kind, name, null, list(from, close, forgiving, inside, nesting + 1, Lead.NONE), null, null);
    }

    /** {@code :active-view-transition-type(slide, fade)}: any of the types the document holds, as states. */
    private SimpleSelector transitionTypes(int from, int to) {
        List<Selector> any = new ArrayList<>();
        boolean named = false;
        for (int i = from; i < to; i++) {
            CssToken token = types.get(i);
            if (token == CssToken.WHITESPACE) continue;
            if (token == CssToken.IDENT && !named) {
                SimpleSelector state = SimpleSelector.named(SimpleSelector.Kind.STATE, "view-transition-type-" + name(i));
                any.add(new Selector(List.of(new CompoundSelector(List.of(state), null, List.of())), List.of()));
            } else if (token != CssToken.COMMA || !named) {
                throw wrong("':active-view-transition-type()' takes names with commas between them");
            }
            named = token == CssToken.IDENT;
        }
        if (!named) throw wrong("':active-view-transition-type()' takes names with commas between them");
        return any.size() == 1 ? any.get(0).compounds().get(0).simple().get(0)
                : new SimpleSelector(SimpleSelector.Kind.IS, "is", null, new SelectorList(any), null, null);
    }

    /** Whether a {@code :not()} in {@code list}'s one compound holds a combinator, which CSS refuses inside {@code :host()}. */
    private static boolean notWithCombinator(SelectorList list) {
        for (SimpleSelector simple : list.selectors().get(0).compounds().get(0).simple()) {
            if (simple.kind() != SimpleSelector.Kind.NOT) continue;
            for (Selector each : simple.list().selectors()) {
                if (each.compounds().size() > 1) return true;
            }
        }
        return false;
    }

    /** What is in brackets that take one compound, and nothing else. */
    private SelectorList oneCompound(String example, int from, int close, Place place, int nesting) {
        SelectorList list = list(from, close, false, place, nesting + 1, Lead.NONE);
        if (list.selectors().size() != 1 || list.selectors().get(0).compounds().size() != 1) {
            throw wrong("it takes one selector, with no space, '>', '+' or '~', as '" + example + "' does");
        }
        return list;
    }

    /** {@code An+B}: {@code 2n + 1}, {@code -n+3}, {@code 4}. A sign and what it is the sign of are never apart. */
    private static final Pattern AN_PLUS_B =
            Pattern.compile("([+-]?\\d*)n(?:\\s*([+-])\\s*(\\d+))?|([+-]?\\d+)", Pattern.CASE_INSENSITIVE);

    private SimpleSelector nth(String name, int from, int close, Place inside, int nesting) {
        int of = from;
        while (of < close && !(types.get(of) == CssToken.IDENT && textOf(of).equalsIgnoreCase("of"))) of++;
        StringBuilder written = new StringBuilder();
        for (int i = from; i < of; i++) written.append(textOf(i));
        String formula = written.toString().trim().toLowerCase(Locale.ROOT);
        boolean ofType = name.endsWith("of-type");
        SelectorList list = null;
        if (of < close) {
            if (ofType) throw wrong("':" + name + "()' can't have 'of'. ':nth-child(2 of .done)' can");
            list = list(of + 1, close, false, inside, nesting + 1, Lead.NONE);
        }
        int step = 0;
        int offset;
        Matcher read = AN_PLUS_B.matcher(formula);
        if (formula.equals("odd") || formula.equals("even")) {
            step = 2;
            offset = formula.equals("odd") ? 1 : 0;
        } else if (!read.matches()) {
            throw wrong("':" + name + "(" + formula + ")' needs a number, 'odd', 'even' or a pattern such as '3n + 1'");
        } else if (read.group(4) != null) {
            offset = number(read.group(4));
        } else {
            String times = read.group(1);
            step = times.isEmpty() || times.equals("+") ? 1 : times.equals("-") ? -1 : number(times);
            offset = read.group(3) == null ? 0 : number(read.group(2) + read.group(3));
        }
        Nth.Side side = name.startsWith("nth-last") ? Nth.Side.END : Nth.Side.START;
        return new SimpleSelector(SimpleSelector.Kind.NTH, name, null, null, new Nth(step, offset, side, ofType, list), null);
    }

    /** As an int, or the nearest one. */
    private static int number(String digits) {
        BigInteger value = new BigInteger(digits.startsWith("+") ? digits.substring(1) : digits);
        return value.max(BigInteger.valueOf(Integer.MIN_VALUE)).min(BigInteger.valueOf(Integer.MAX_VALUE)).intValue();
    }

    private SimpleSelector pseudoElement(String name, int from, int close, int nesting) {
        if (name.equals("slotted")) {
            SelectorList slotted = oneCompound("::slotted(.title)", from, close, Place.BRACKETS, nesting);
            if (hasIn(slotted)) throw wrong("':has()' can't be in '::slotted()'");
            return new SimpleSelector(SimpleSelector.Kind.SLOTTED, name, null, slotted, null, null);
        }
        if (name.equals("part")) {
            return SimpleSelector.named(SimpleSelector.Kind.PART, names("::part(label)", from, close));
        }
        if (name.equals("scroll-button")) return scrollButton(from, close);
        if (name.equals("picker")) {
            if (!onlyName("::picker(select)", from, close).equalsIgnoreCase("select")) {
                throw wrong("'::picker()' takes 'select'");
            }
            return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, "::picker");
        }
        if (!name.equals("highlight")) throw unsupportedElement(name);
        // NOT A CSS NAME: it is a tree-sitter capture, and those have dots ("function.builtin"). Refusing one once lost
        // the whole user-agent sheet, so no element had a size and the window was black.
        String argument = from == close ? "" : text.substring(starts.get(from), ends.get(close - 1)).trim();
        if (argument.indexOf('\\') >= 0) {
            return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, onlyName("::highlight(keyword)", from, close));
        }
        // `*` is every highlight, which no registered name is
        if (argument.equals("*")) return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, argument);
        boolean valid = !argument.isEmpty();
        for (int i = 0; i < argument.length(); i++) {
            valid &= CssTokenizer.isNameChar(argument.charAt(i)) || argument.charAt(i) == '.';
        }
        if (!valid) throw wrong("it needs one name, as '::highlight(keyword)' has");
        return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, argument);
    }

    /** {@code ::scroll-button(down)}, its flow-relative spellings read as the sides they are here. */
    private SimpleSelector scrollButton(int from, int close) {
        String argument = from == close ? "" : text.substring(starts.get(from), ends.get(close - 1)).trim()
                .toLowerCase(Locale.ROOT);
        String side = switch (argument) {
            case "*", "up", "down", "left", "right", "prev", "next" -> argument;
            case "block-start" -> "up";
            case "block-end" -> "down";
            case "inline-start" -> "left";
            case "inline-end" -> "right";
            default -> throw wrong("it needs a way, as '::scroll-button(down)' or '::scroll-button(*)' has");
        };
        return SimpleSelector.named(SimpleSelector.Kind.HIGHLIGHT, "::scroll-button(" + side + ")");
    }

    /** The names that tokens {@code from} up to {@code to} are, one space between them. */
    private String names(String example, int from, int to) {
        StringBuilder out = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (types.get(i) == CssToken.WHITESPACE) continue;
            if (types.get(i) != CssToken.IDENT) throw wrong("it needs a name, as '" + example + "' has");
            if (!out.isEmpty()) out.append(' ');
            out.append(name(i));
        }
        if (out.isEmpty()) throw wrong("it needs a name, as '" + example + "' has");
        return out.toString();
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

    /** The token's name, its CSS escapes read: {@code a\\ b} is {@code a b}, {@code \\31 } is {@code 1}. */
    private String name(int token) {
        String name = textOf(token);
        return name.indexOf('\\') < 0 ? name : unescape(name);
    }

    private static String unescape(String name) {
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

    private static boolean hasIn(@Nullable SelectorList list) {
        if (list == null) return false;
        for (Selector each : list.selectors()) {
            for (CompoundSelector compound : each.compounds()) {
                for (SimpleSelector test : compound.simple()) {
                    if (test.kind() == SimpleSelector.Kind.HAS || hasIn(test.list())
                            || test.nth() != null && hasIn(test.nth().of())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static IllegalArgumentException unsupportedElement(String name) {
        return wrong("'::" + name + "' isn't supported, only '::part(name)', '::slotted(.name)', '::highlight(name)',"
                + " '::before', '::after', '::placeholder', '::selection' and '::backdrop' are");
    }

    private IllegalArgumentException unexpected() {
        return wrong("'" + textOf(at) + "' isn't expected there");
    }

    private static IllegalArgumentException wrong(String why) {
        return new IllegalArgumentException(why);
    }
}
