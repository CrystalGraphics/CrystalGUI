package com.crystalgui.style.sheet.syntax;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssParsingUtil;

/**
 * A stylesheet's structure: its rules, their selectors and their declarations, each with where it is in the text. The
 * cascade and the UI builder's editing both read a sheet through this, so they agree on what it holds.
 *
 * <pre>{@code
 * for (CssSyntax.Rule rule : CssSyntax.rules(".price { color: gold; --size: 12px; }")) {
 *     rule.selectors().get(0).text();          // ".price"
 *     rule.declarations().get(1).name();       // "--size"
 *     rule.declarations().get(1).value();      // "12px"
 * }
 *
 * CssSyntax.declarations("width: 80px; color: red !important");     // a block with no braces
 * }</pre>
 *
 * <p>It knows no property and no selector: a name nothing registered and a selector nothing can parse are still here.
 * Nothing throws. As in CSS Syntax 3, a mistake costs the declaration or the rule it is in:</p>
 *
 * <ul>
 *   <li>a declaration with no {@code :} or no value is skipped to its {@code ;}. A custom property may be empty;</li>
 *   <li>{@code @layer}'s rules are read, each with its {@link Rule#layer};</li>
 *   <li>{@code @media}'s, {@code @container}'s and {@code @starting-style}'s rules are read, each with its
 *       {@link Rule#media};</li>
 *   <li>{@code @supports}'s rules are read, or left out by {@link #rules(String, java.util.function.Predicate)};</li>
 *   <li>{@code @scope}'s rules are read, and numbered with the rest, whatever its brackets say. Each has its
 *       {@link Rule#scope}. A declaration in it that is in no rule is a {@link Rule} that {@link Rule#isStray};</li>
 *   <li>any other at-rule is skipped with its block, and is a {@link Rule} with {@link Rule#atRule} and nothing
 *       else;</li>
 *   <li>a rule nested in another is read as a rule of its own, after its parent, its selectors written out against the
 *       parent's: {@code .card { &:hover { } .title { } }} is {@code .card:hover} and {@code .card .title}. A nested
 *       at-rule is skipped;</li>
 *   <li>what the end of the text left open, it closes.</li>
 * </ul>
 */
public final class CssSyntax {

    /** One selector of a rule's list, trimmed, its comments left out of {@code text}. */
    public record Selector(String text, int start, int end) {
    }

    /**
     * One {@code name: value}.
     *
     * @param value      what it says: no comments, no {@code !important}, trimmed
     * @param start      the end of whatever came before it, its own indentation included
     * @param end        after its {@code ;}
     * @param valueStart where the value is as written, its {@code !important} included; {@code valueEnd} where that ends
     * @param valueLimit where it could have ended: its {@code ;}, or the block's end
     */
    public record Declaration(String name, String value, boolean important, int start, int end,
                              int nameStart, int nameEnd, int valueStart, int valueEnd, int valueLimit) {

        /** Whether it defines a custom property, {@code --name}. */
        public boolean isCustom() {
            return CssSyntax.isCustomProperty(name);
        }
    }

    /**
     * One {@code @scope}, with what is in its brackets as written. Two of them are never equal, whatever they say.
     *
     * @param outer  the one it is in, or null
     * @param start  what is in {@code (...)}, or null
     * @param limits what is in {@code to (...)}, or null
     * @param valid  whether that is all it says
     */
    public record Scope(@Nullable Scope outer, @Nullable String start, @Nullable String limits, boolean valid) {

        private int depth() {
            return outer == null ? 1 : outer.depth() + 1;
        }

        @Override
        public boolean equals(Object other) {
            return this == other;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(this);
        }
    }

    /** {@code @scope}s nested deeper than this are skipped, rather than overflow the stack. */
    private static final int MAX_NESTED_SCOPES = 128;

    /**
     * One rule.
     *
     * @param order     its place among the rules that can do something, or -1 for one with no selector or no
     *                  declaration. Every reader numbers rules by this
     * @param start     its first selector, or where its text starts when it has none
     * @param bodyStart after its opening brace; {@code bodyEnd} is its closing one
     * @param end       after its closing brace
     * @param atRule    {@code @media}, {@code @import}: the name of an at-rule, else null
     * @param scope     the innermost {@code @scope} it is in, or null
     * @param media     the conditions of the {@code @media} blocks it is in, a line each, or null
     * @param layer     the {@code @layer} it is in, outer names first, joined by dots, or null. An {@code @layer} rule
     *                  holds the names it declares, joined by commas
     */
    public record Rule(int order, List<Selector> selectors, List<Declaration> declarations,
                       int start, int bodyStart, int bodyEnd, int end, @Nullable String atRule,
                       @Nullable Scope scope, @Nullable String layer, @Nullable String media) {

        static Rule at(String name, int start, int end) {
            return at(name, start, end, null);
        }

        static Rule at(String name, int start, int end, @Nullable String layer) {
            return new Rule(-1, List.of(), List.of(), start, end, end, end, name, null, layer, null);
        }

        private static Rule stray(int start, int end, Scope scope) {
            return new Rule(-1, List.of(), List.of(), start, -1, -1, end, null, scope, null, null);
        }

        /** Whether it is only text that is in an {@code @scope} and in no rule: a declaration with no selector. */
        public boolean isStray() {
            return bodyStart < 0;
        }
    }

    /** Rules nested deeper than this are skipped, rather than overflow the stack. */
    private static final int MAX_NESTING = 32;

    private final String source;
    private final CssTokenizer tokens;
    private int order;
    /** The {@code @layer} block being read, its names joined by dots, or null. */
    private String layer;
    private static final AtomicLong UNNAMED_LAYERS = new AtomicLong();

    /** A name for a layer written without one. Unique across sheets, whose layers merge by name. */
    public static String unnamedLayer() {
        return "#" + UNNAMED_LAYERS.incrementAndGet();
    }
    private Predicate<String> supported = condition -> true;
    /** How many {@code @supports} and {@code @media} blocks are being read. */
    private int conditions;
    /** The {@code @media} blocks being read, their conditions a line each, or null. */
    private String media;
    /** The {@code @mixin} rules of this text, by name: found before the rules are, so one may come after its use. */
    private Map<String, Mixins.Mixin> mixins = new LinkedHashMap<>();
    /** Whether it is only finding the mixins: an {@code @apply} is passed over. */
    private boolean collecting;

    private CssSyntax(String source) {
        this.source = source;
        this.tokens = new CssTokenizer(source, true);
    }

    /** Every rule of a stylesheet, in order, those in every {@code @supports} block among them. */
    public static List<Rule> rules(String source) {
        return rules(source, condition -> true);
    }

    /**
     * Every rule, leaving out those in an {@code @supports} block whose condition {@code supported} says no to. They
     * are numbered as if they were there, so every reader agrees on each rule's number.
     */
    public static List<Rule> rules(String source, Predicate<String> supported) {
        CssSyntax parser = new CssSyntax(source);
        parser.supported = supported;
        if (source.contains("@apply") && source.contains("@mixin")) parser.mixins = mixinsOf(source);
        List<Rule> out = new ArrayList<>();
        parser.tokens.next();
        parser.rules(out, null);
        return out;
    }

    /** The {@code @mixin} rules {@code source} holds, by name, the last of a name winning. */
    public static Map<String, Mixins.Mixin> mixinsOf(String source) {
        if (!source.contains("@mixin")) return Map.of();
        CssSyntax parser = new CssSyntax(source);
        parser.collecting = true;
        parser.tokens.next();
        parser.rules(new ArrayList<>(), null);
        return parser.mixins;
    }

    /** The declarations of a block written without its braces, as an element's inline style is. */
    public static List<Declaration> declarations(String block) {
        CssSyntax parser = new CssSyntax(block);
        parser.tokens.next();
        return parser.block(0);
    }

    /** Whether {@code name} is a custom property's: {@code --} and something after it. */
    public static boolean isCustomProperty(String name) {
        return name.length() > 2 && name.startsWith("--");
    }

    /** Whether {@code text} is one CSS name, with no escape in it: {@code locked}, {@code --locked}, {@code not-yet}. */
    public static boolean isName(String text) {
        CssTokenizer tokens = new CssTokenizer(text, false);
        return tokens.next() == CssToken.IDENT && tokens.end() == text.length() && text.indexOf('\\') < 0;
    }

    // Each method starts on its first token and leaves the one after it current.

    /** Every rule up to the end of the text, or of {@code scope}'s block. */
    private void rules(List<Rule> out, @Nullable Scope scope) {
        while (tokens.type() != CssToken.EOF) {
            if (inside(scope) && tokens.type().blank()) {
                tokens.next();
            } else if (inside(scope) && tokens.type() == CssToken.RIGHT_BRACE) {
                tokens.next();
                return;
            } else {
                Rule rule = rule(out, scope);
                if (rule != null) out.add(rule);
            }
        }
    }

    /** One rule, or null when it is nothing, or an {@code @scope}, whose rules it adds to {@code out}. */
    @Nullable
    private Rule rule(List<Rule> out, @Nullable Scope scope) {
        if (tokens.type() == CssToken.AT_KEYWORD && tokens.text().equalsIgnoreCase("@apply")) {
            applyHere(out, scope);
            return null;
        }
        int start = tokens.start();
        List<Selector> selectors = new ArrayList<>();
        String atRule = null;
        int atRuleEnd = start;
        boolean anything = false;
        int from = start;
        int depth = 0;
        while (true) {
            CssToken type = tokens.type();
            if (type == CssToken.EOF) return null;
            if (type == CssToken.AT_KEYWORD && !anything) {
                atRule = tokens.text();
                start = tokens.start();
                atRuleEnd = tokens.end();
            }
            if (atRule != null && type == CssToken.SEMICOLON && depth == 0) {
                String names = atRule.equalsIgnoreCase("@layer") && scope == null
                        ? named(source.substring(atRuleEnd, tokens.start())) : null;
                tokens.next();
                return Rule.at(atRule, start, tokens.start(), names);
            }
            // A declaration in an @scope ends here, or it would be read as part of the next rule's selector
            if (scope != null && type == CssToken.SEMICOLON && depth == 0) {
                tokens.next();
                return anything ? Rule.stray(start, tokens.start(), scope) : null;
            }
            if (scope != null && type == CssToken.RIGHT_BRACE) {
                // It closes the scope
                return anything && atRule == null ? Rule.stray(start, tokens.start(), scope) : null;
            }
            if (type == CssToken.LEFT_BRACE) break;
            // It closes the layer or the @supports
            if (type == CssToken.RIGHT_BRACE && (layer != null || conditions > 0)) return null;
            if (type == CssToken.RIGHT_BRACE) {
                // One too many closes nothing: the rule after it is whole.
                tokens.next();
                return null;
            }
            if (type.opens()) depth++;
            else if (type.closes()) depth--;
            else if (type == CssToken.COMMA && depth == 0) {
                select(selectors, from, tokens.start());
                from = tokens.end();
            }
            if (!type.blank()) anything = true;
            tokens.next();
        }
        if (atRule != null && atRule.equalsIgnoreCase("@scope") && (scope == null || scope.depth() < MAX_NESTED_SCOPES)) {
            Scope inner = scope(scope, atRuleEnd, tokens.start());
            tokens.next();
            rules(out, inner);
            return null;
        }
        if (atRule != null && atRule.equalsIgnoreCase("@supports") && depth == 0
                && conditions < MAX_NESTED_SCOPES) {
            boolean holds = supported.test(source.substring(atRuleEnd, tokens.start()).trim());
            tokens.next();
            conditions++;
            List<Rule> inner = new ArrayList<>();
            rules(inner, scope);
            conditions--;
            if (holds) out.addAll(inner);
            return null;
        }
        if (atRule != null && (atRule.equalsIgnoreCase("@media") || atRule.equalsIgnoreCase("@container")
                || atRule.equalsIgnoreCase("@navigation")
                || atRule.equalsIgnoreCase(STARTING) && source.substring(atRuleEnd, tokens.start()).isBlank())
                && depth == 0 && conditions < MAX_NESTED_SCOPES) {
            String outer = media;
            String written = source.substring(atRuleEnd, tokens.start()).trim();
            // A container's question keeps its keyword, which says what to ask it of
            if (atRule.equalsIgnoreCase("@container")) written = CONTAINER + written;
            if (atRule.equalsIgnoreCase("@navigation")) written = NAVIGATION + written;
            if (atRule.equalsIgnoreCase(STARTING)) written = STARTING;
            media = outer == null ? written : outer + "\n" + written;
            tokens.next();
            conditions++;
            rules(out, scope);
            conditions--;
            media = outer;
            return null;
        }
        // One name before a block; a list, or a space in one, leaves it to be skipped as unreadable
        if (atRule != null && atRule.equalsIgnoreCase("@layer") && scope == null && depth == 0
                && (source.substring(atRuleEnd, tokens.start()).isBlank()
                || isLayerName(source.substring(atRuleEnd, tokens.start()).trim()))) {
            String written = source.substring(atRuleEnd, tokens.start()).trim();
            String outer = layer;
            // An unnamed one is a layer of its own
            layer = (outer == null ? "" : outer + ".") + (written.isEmpty() ? unnamedLayer() : written);
            out.add(Rule.at(atRule, start, tokens.end(), layer));
            tokens.next();
            rules(out, null);
            layer = outer;
            return null;
        }
        if (atRule != null && (atRule.equalsIgnoreCase("@font-face")
                || atRule.equalsIgnoreCase("@font-palette-values") || atRule.equalsIgnoreCase("@property")
                || atRule.equalsIgnoreCase("@position-try") || atRule.equalsIgnoreCase("@counter-style")
                || atRule.equalsIgnoreCase("@function") || atRule.equalsIgnoreCase("@mixin")
                || atRule.equalsIgnoreCase("@location") || atRule.equalsIgnoreCase("@view-transition")) && scope == null) {
            // Its descriptors read as declarations; it chooses nothing, so it has no order
            int bodyStart = tokens.end();
            String prelude = source.substring(atRuleEnd, tokens.start());
            tokens.next();
            // A mixin's body is read as its own text, the declarations being only what a block makes of it
            boolean mixin = atRule.equalsIgnoreCase("@mixin");
            boolean was = collecting;
            collecting = true;
            List<Declaration> descriptors = block(bodyStart);
            collecting = was;
            int bodyEnd = tokens.start();
            if (mixin) {
                Mixins.Mixin made = Mixins.parse(prelude, source.substring(bodyStart, bodyEnd));
                if (made != null) mixins.put(made.name(), made);
            }
            int end = tokens.end();
            if (tokens.type() == CssToken.RIGHT_BRACE) tokens.next();
            return new Rule(-1, List.of(), descriptors, start, bodyStart, bodyEnd, end, atRule, null, null, null);
        }
        if (atRule != null) {
            skipBlock();
            return Rule.at(atRule, start, tokens.start());
        }
        select(selectors, from, tokens.start());
        int bodyStart = tokens.end();
        tokens.next();
        List<Rule> nested = new ArrayList<>();
        List<Declaration> declarations = block(bodyStart, selectors, nested, scope, 1);
        int bodyEnd = tokens.start();
        int end = tokens.end();
        if (tokens.type() == CssToken.RIGHT_BRACE) tokens.next();
        out.add(numbered(new Rule(0, selectors, declarations,
                selectors.isEmpty() ? start : selectors.get(0).start(), bodyStart, bodyEnd, end, null, scope, layer, media)));
        for (Rule each : nested) out.add(numbered(each));
        return null;
    }

    /** {@code rule} with its number, or -1 when it can do nothing: a parent's comes before its nested rules'. */
    private Rule numbered(Rule rule) {
        boolean kept = !rule.selectors().isEmpty() && !rule.declarations().isEmpty();
        return new Rule(kept ? order++ : -1, rule.selectors(), rule.declarations(), rule.start(), rule.bodyStart(),
                rule.bodyEnd(), rule.end(), rule.atRule(), rule.scope(), rule.layer(), rule.media());
    }

    private boolean inside(@Nullable Scope scope) {
        return scope != null || layer != null || conditions > 0;
    }

    private static boolean isLayerName(String name) {
        for (String part : name.split("\\.", -1)) {
            if (!CssTokenizer.NAME.matcher(part).matches() || CssTokenizer.isReserved(part)) return false;
        }
        return true;
    }

    /** {@code a, b} as written after {@code @layer}, each under the layer being read, or null where one is no name. */
    @Nullable
    private String named(String written) {
        StringBuilder out = new StringBuilder();
        for (String each : written.split(",", -1)) {
            if (!isLayerName(each.trim())) return null;
            if (out.length() > 0) out.append(',');
            out.append(layer == null ? "" : layer + ".").append(each.trim());
        }
        return out.toString();
    }

    /** Reads {@code (start) to (limits)}, either of which can be left out, from {@code from..to}. */
    private Scope scope(@Nullable Scope outer, int from, int to) {
        CssTokenizer inside = new CssTokenizer(source.substring(from, to), true);
        nextWord(inside);
        String start = inside.type() == CssToken.LEFT_PARENTHESIS ? bracketed(inside) : null;
        String limits = null;
        if (inside.type() == CssToken.IDENT && inside.text().equalsIgnoreCase("to")) {
            nextWord(inside);
            limits = inside.type() == CssToken.LEFT_PARENTHESIS ? bracketed(inside) : "";
        }
        return new Scope(outer, start, limits, inside.type() == CssToken.EOF);
    }

    private static void nextWord(CssTokenizer tokens) {
        do tokens.next(); while (tokens.type().blank());
    }

    /** What is between the bracket {@code tokens} are on and the one that closes it, which they are left after. */
    private static String bracketed(CssTokenizer tokens) {
        StringBuilder text = new StringBuilder();
        int depth = 1;
        while (tokens.next() != CssToken.EOF) {
            if (tokens.type().opens()) depth++;
            else if (tokens.type().closes() && --depth == 0) {
                nextWord(tokens);
                return text.toString();
            }
            text.append(tokens.type() == CssToken.COMMENT ? " " : tokens.text());
        }
        // Nothing closes it. An empty list can't be read, so neither can the scope
        return "";
    }

    /** Adds what {@code from..to} says, unless it says nothing. */
    private void select(List<Selector> into, int from, int to) {
        CssTokenizer inside = new CssTokenizer(source.substring(from, to), true);
        StringBuilder text = new StringBuilder();
        int first = -1, last = -1;
        while (inside.next() != CssToken.EOF) {
            if (inside.type() == CssToken.COMMENT) {
                text.append(' ');
                continue;
            }
            text.append(inside.text());
            if (inside.type() == CssToken.WHITESPACE) continue;
            if (first < 0) first = from + inside.start();
            last = from + inside.end();
        }
        if (first >= 0) into.add(new Selector(text.toString().trim(), first, last));
    }

    /** Declarations up to the brace that ends the block, or the end of the text. */
    private List<Declaration> block(int from) {
        return block(from, List.of(), null, null, 0);
    }

    /** As {@link #block(int)}, adding the rules nested in it to {@code nested}, written out against {@code parents}. */
    private List<Declaration> block(int from, List<Selector> parents, @Nullable List<Rule> nested,
                                    @Nullable Scope scope, int depth) {
        List<Declaration> out = new ArrayList<>();
        int start = from;
        while (true) {
            while (tokens.type().blank()) tokens.next();
            if (tokens.type() == CssToken.EOF || tokens.type() == CssToken.RIGHT_BRACE) return out;
            if (tokens.type() != CssToken.SEMICOLON) {
                int item = tokens.start();
                if (tokens.type() == CssToken.AT_KEYWORD && tokens.text().equalsIgnoreCase("@apply")) {
                    apply(item, out, parents, nested, scope, depth);
                    if (tokens.type() == CssToken.SEMICOLON) tokens.next();
                    start = tokens.start();
                    continue;
                }
                Declaration declaration = tokens.type() == CssToken.IDENT ? declaration(start) : null;
                if (declaration != null) out.add(declaration);
                else if (skipDeclaration(nested != null && !parents.isEmpty() && depth <= MAX_NESTING
                        && (source.charAt(item) != '@' || source.regionMatches(true, item, "@media", 0, 6)
                        || source.regionMatches(true, item, "@supports", 0, 9)
                        || source.regionMatches(true, item, "@container", 0, 10)
                        || source.regionMatches(true, item, STARTING, 0, STARTING.length())))) {
                    if (source.charAt(item) == '@') nestCondition(item, parents, nested, scope, depth);
                    else nest(item, parents, nested, scope, depth);
                }
            }
            if (tokens.type() == CssToken.SEMICOLON) tokens.next();
            start = tokens.start();
        }
    }

    /** One {@code @apply}: what it names and passes, and where it ends. */
    private record Application(String prelude, @Nullable String contents, int end) {
    }

    /** Reads the {@code @apply} the tokens are on, to its {@code ;} or block, which are left current. */
    private Application scanApply() {
        tokens.next();
        int preludeStart = tokens.start();
        int depth = 0;
        while (true) {
            CssToken type = tokens.type();
            if (type == CssToken.EOF || type == CssToken.RIGHT_BRACE && depth == 0) break;
            if (depth == 0 && (type == CssToken.SEMICOLON || type == CssToken.LEFT_BRACE)) break;
            if (type.opens()) depth++;
            else if (type.closes()) depth--;
            tokens.next();
        }
        String prelude = source.substring(preludeStart, tokens.start()).trim();
        String contents = null;
        if (tokens.type() == CssToken.LEFT_BRACE) {
            int from = tokens.end();
            int braces = 1;
            while (tokens.next() != CssToken.EOF) {
                if (tokens.type().opens()) braces++;
                else if (tokens.type().closes() && --braces == 0) break;
            }
            contents = source.substring(from, Math.min(tokens.start(), source.length()));
            if (tokens.type() == CssToken.RIGHT_BRACE) tokens.next();
        }
        return new Application(prelude, contents, Math.min(tokens.start(), source.length()));
    }

    /** A parser for {@code text}, which an expanded mixin is read with, in the state this one is in. */
    private CssSyntax reading(String text) {
        CssSyntax inner = new CssSyntax(text);
        inner.mixins = mixins;
        inner.supported = supported;
        inner.layer = layer;
        inner.media = media;
        inner.conditions = conditions;
        inner.tokens.next();
        return inner;
    }

    /** The mixin {@code call} applies, read as text, or null with a warning. {@link Mixins#leave} follows a non-null answer. */
    @Nullable
    private String expanded(Application call) {
        String prelude = call.prelude();
        int open = prelude.indexOf('(');
        String name = (open < 0 ? prelude : prelude.substring(0, open)).trim();
        Mixins.Mixin mixin = mixins.get(name);
        if (mixin == null) mixin = Mixins.find(name);
        if (mixin == null || open >= 0 && !prelude.endsWith(")")) {
            CrystalGuiCore.LOGGER.warn("'@apply {}' is skipped: no '@mixin {}' of that name, or its brackets are not closed",
                    prelude, name);
            return null;
        }
        List<String> arguments = new ArrayList<>();
        if (open >= 0) {
            String inside = prelude.substring(open + 1, prelude.length() - 1).trim();
            if (!inside.isEmpty()) {
                List<String> each = CssParsingUtil.splitTopLevelCommas(inside);
                for (int i = 0; i < each.size(); i++) {
                    if (each.get(i).isBlank() && i == each.size() - 1) continue;
                    arguments.add(each.get(i));
                }
            }
        }
        if (!Mixins.enter(mixin.name())) {
            CrystalGuiCore.LOGGER.warn("'@apply {}' is skipped: the mixin applies itself, or the applications are too deep", prelude);
            return null;
        }
        String text = Mixins.expand(mixin, arguments, call.contents());
        if (text == null) {
            Mixins.leave();
            CrystalGuiCore.LOGGER.warn("'@apply {}' is skipped: an argument is missing, or there are too many", prelude);
        }
        return text;
    }

    /**
     * {@code @apply --name(arguments) { contents }} inside a rule, put in place as the mixin's declarations and the
     * rules nested in it. They all take the {@code @apply}'s place in the text, so an editor that moves one moves the
     * line that writes it.
     */
    private void apply(int item, List<Declaration> out, List<Selector> parents, @Nullable List<Rule> nested,
                       @Nullable Scope scope, int depth) {
        Application call = scanApply();
        if (collecting) return;
        String text = expanded(call);
        if (text == null) return;
        try {
            CssSyntax inner = reading(text.replace(Mixins.SPLIT, "\n"));
            List<Rule> rules = new ArrayList<>();
            for (Declaration each : inner.block(0, parents, nested != null ? rules : null, scope, depth)) {
                out.add(movedTo(each, item, call.end()));
            }
            for (Rule each : rules) nested.add(movedTo(each, item, call.end()));
        } finally {
            Mixins.leave();
        }
    }

    /** {@code @apply} among a sheet's rules: the mixin's own rules, selectors and all. */
    private void applyHere(List<Rule> out, @Nullable Scope scope) {
        int item = tokens.start();
        Application call = scanApply();
        if (tokens.type() == CssToken.SEMICOLON) tokens.next();
        if (collecting) return;
        String text = expanded(call);
        if (text == null) return;
        try {
            // Its parameters and private names are set in each rule it holds, so they are seen there
            int split = text.indexOf(Mixins.SPLIT);
            List<Declaration> private_ = declarations(text.substring(0, split));
            List<Rule> rules = new ArrayList<>();
            reading(text.substring(split + 1)).rules(rules, scope);
            for (Rule each : rules) {
                if (!each.selectors().isEmpty() && each.atRule() == null) {
                    List<Declaration> all = new ArrayList<>(private_);
                    all.addAll(each.declarations());
                    each = new Rule(each.order(), each.selectors(), all, each.start(), each.bodyStart(), each.bodyEnd(),
                            each.end(), each.atRule(), each.scope(), each.layer(), each.media());
                }
                out.add(numbered(movedTo(each, item, call.end())));
            }
        } finally {
            Mixins.leave();
        }
    }

    private static Declaration movedTo(Declaration each, int item, int end) {
        return new Declaration(each.name(), each.value(), each.important(), item, end, item, item, item, end, end);
    }

    private static Rule movedTo(Rule each, int item, int end) {
        List<Selector> selectors = new ArrayList<>();
        for (Selector one : each.selectors()) selectors.add(new Selector(one.text(), item, end));
        List<Declaration> declarations = new ArrayList<>();
        for (Declaration one : each.declarations()) declarations.add(movedTo(one, item, end));
        return new Rule(each.order(), selectors, declarations, item, item, end, end, each.atRule(), each.scope(),
                each.layer(), each.media());
    }

    @Nullable
    private Declaration declaration(int start) {
        int nameStart = tokens.start();
        int nameEnd = tokens.end();
        String name = tokens.text();
        do tokens.next(); while (tokens.type().blank());
        if (tokens.type() != CssToken.COLON) return null;
        do tokens.next(); while (tokens.type().blank());

        boolean custom = isCustomProperty(name);
        int valueStart = tokens.start();
        int valueEnd = valueStart;
        int depth = 0, braces = 0;
        // Where a last "!important" would start, and how far into one the tokens are: 1 after "!", 2 after "important"
        int bang = -1, bangText = 0, seen = 0;
        StringBuilder value = new StringBuilder();
        while (true) {
            CssToken type = tokens.type();
            if (type == CssToken.EOF || depth == 0 && (type == CssToken.SEMICOLON || type == CssToken.RIGHT_BRACE)) break;
            // A block in an ordinary value is a nested rule: "a:hover { ... }" reads as a declaration until here.
            if (type == CssToken.LEFT_BRACE && depth == 0 && !custom) return null;
            // Only a brace opened here is closed here, so an unclosed parenthesis cannot take the rest of the sheet
            if (type == CssToken.RIGHT_BRACE && braces == 0) break;
            if (type == CssToken.LEFT_BRACE) braces++;
            else if (type == CssToken.RIGHT_BRACE) braces--;
            if (type.opens()) depth++;
            else if (type.closes() && depth > 0) depth--;
            if (type == CssToken.COMMENT) {
                value.append(' ');
            } else {
                if (type != CssToken.WHITESPACE) {
                    if (depth == 0 && type == CssToken.DELIMITER && source.charAt(tokens.start()) == '!') {
                        bang = tokens.start();
                        bangText = value.length();
                        seen = 1;
                    } else {
                        seen = seen == 1 && type == CssToken.IDENT
                                && tokens.text().toLowerCase(Locale.ROOT).equals("important") ? 2 : 0;
                    }
                    valueEnd = tokens.end();
                }
                value.append(source, tokens.start(), tokens.end());
            }
            tokens.next();
        }
        boolean important = bang >= 0 && seen == 2;
        if (important) value.setLength(bangText);
        String said = value.toString().trim();
        int limit = tokens.start();
        int end = tokens.type() == CssToken.SEMICOLON ? tokens.end() : limit;
        if (said.isEmpty() && !custom) return null;
        return new Declaration(name, said, important, start, end, nameStart, nameEnd, valueStart, valueEnd, limit);
    }

    /**
     * Skips what is not a declaration: to its {@code ;}, past a block, or to the end of the block it is in. With
     * {@code stop}, it stops on a block's brace instead, and says so.
     */
    private boolean skipDeclaration(boolean stop) {
        int depth = 0;
        while (true) {
            CssToken type = tokens.type();
            if (type == CssToken.EOF || type == CssToken.RIGHT_BRACE) return false;
            if (type == CssToken.SEMICOLON && depth == 0) return false;
            if (type == CssToken.LEFT_BRACE) {
                if (stop) return true;
                skipBlock();
                return false;
            }
            if (type.opens()) depth++;
            else if (type.closes() && depth > 0) depth--;
            tokens.next();
        }
    }

    /** The rule whose selectors start at {@code from} and whose brace is current, and the rules nested in it. */
    private void nest(int from, List<Selector> parents, List<Rule> into, @Nullable Scope scope, int depth) {
        List<Selector> written = split(from, tokens.start());
        String parent = parents.size() == 1 ? parents.get(0).text() : null;
        StringBuilder list = new StringBuilder(":is(");
        for (int i = 0; i < parents.size(); i++) list.append(i == 0 ? "" : ", ").append(parents.get(i).text());
        String grouped = list.append(')').toString();
        List<Selector> selectors = new ArrayList<>(written.size());
        for (Selector each : written) {
            selectors.add(new Selector(against(each.text(), parent, grouped), each.start(), each.end()));
        }
        int bodyStart = tokens.end();
        tokens.next();
        List<Rule> inner = new ArrayList<>();
        List<Declaration> declarations = block(bodyStart, selectors, inner, scope, depth + 1);
        int bodyEnd = tokens.start();
        int end = tokens.end();
        if (tokens.type() == CssToken.RIGHT_BRACE) tokens.next();
        into.add(new Rule(0, selectors, declarations, from, bodyStart, bodyEnd, end, null, scope, layer, media));
        into.addAll(inner);
    }

    /** The {@code media} line of a rule in {@code @starting-style}: it holds only while an element's first style is read. */
    public static final String STARTING = "@starting-style";

    /** What a rule's {@code media} line starts with when it asks a container, not the screen. */
    public static final String CONTAINER = "@container ";
    /** The first words of the {@code media} line of a rule in {@code @navigation}: the rest is its condition. */
    public static final String NAVIGATION = "@navigation ";

    /**
     * {@code @media} or {@code @supports} inside a style rule: its declarations are the rule's own, under the
     * condition, and the rules nested in it are written out against the rule's selectors as any are.
     */
    private void nestCondition(int from, List<Selector> parents, List<Rule> into, @Nullable Scope scope, int depth) {
        boolean asked = source.regionMatches(true, from, "@supports", 0, 9);
        boolean container = source.regionMatches(true, from, "@container", 0, 10);
        boolean starting = source.regionMatches(true, from, STARTING, 0, STARTING.length());
        String outer = media;
        String written = starting ? STARTING
                : source.substring(from + (asked ? "@supports" : container ? "@container" : "@media").length(),
                tokens.start()).trim();
        boolean holds = !asked || supported.test(written);
        if (container) written = CONTAINER + written;
        if (starting) written = STARTING;
        if (!asked) media = outer == null ? written : outer + "\n" + written;
        int bodyStart = tokens.end();
        tokens.next();
        List<Rule> inner = new ArrayList<>();
        List<Declaration> declarations = block(bodyStart, parents, inner, scope, depth + 1);
        int bodyEnd = tokens.start();
        int end = tokens.end();
        if (tokens.type() == CssToken.RIGHT_BRACE) tokens.next();
        if (holds) {
            into.add(new Rule(0, parents, declarations, from, bodyStart, bodyEnd, end, null, scope, layer, media));
            into.addAll(inner);
        }
        media = outer;
    }

    /** What {@code from..to} says, split at its commas. */
    private List<Selector> split(int from, int to) {
        List<Selector> out = new ArrayList<>();
        CssTokenizer inside = new CssTokenizer(source.substring(from, to), true);
        int depth = 0, at = from;
        while (inside.next() != CssToken.EOF) {
            if (inside.type().opens()) depth++;
            else if (inside.type().closes()) depth--;
            else if (inside.type() == CssToken.COMMA && depth == 0) {
                select(out, at, from + inside.start());
                at = from + inside.end();
            }
        }
        select(out, at, to);
        return out;
    }

    /** Whether {@code selector} has no combinator, so it can be written wherever an {@code &} is. */
    private static boolean isCompound(String selector) {
        int depth = 0;
        for (int i = 0; i < selector.length(); i++) {
            char c = selector.charAt(i);
            if (c == '(' || c == '[') depth++;
            else if (c == ')' || c == ']') depth--;
            else if (depth == 0 && (Character.isWhitespace(c) || c == '>' || c == '+' || c == '~')) return false;
        }
        return true;
    }

    /**
     * A nested selector against its parent: each {@code &} outside a string is the parent, and one with no {@code &}
     * is below it, or after it by its leading combinator. {@code parent}, one selector, is written as it is where it
     * means the same: first, or anywhere if it has no combinator and no type name that would run into what is before
     * it. Otherwise, and for a list ({@code parent} null), it is {@code grouped}, in {@code :is()}.
     */
    private static String against(String child, @Nullable String parent, String grouped) {
        StringBuilder out = new StringBuilder();
        boolean found = false;
        char quote = 0;
        for (int i = 0; i < child.length(); i++) {
            char c = child.charAt(i);
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '&') {
                found = true;
                boolean starts = i == 0 || " >+~(,".indexOf(child.charAt(i - 1)) >= 0;
                boolean joins = parent != null && ".#:[".indexOf(parent.charAt(0)) >= 0;
                boolean plain = parent != null && (i == 0 || isCompound(parent) && (starts || joins));
                out.append(plain ? parent : grouped);
                continue;
            }
            out.append(c);
        }
        return found ? out.toString() : (parent == null ? grouped : parent) + ' ' + child;
    }

    /** From an opening brace, past the one that closes it. */
    private void skipBlock() {
        int braces = 0;
        do {
            if (tokens.type() == CssToken.LEFT_BRACE) braces++;
            else if (tokens.type() == CssToken.RIGHT_BRACE) braces--;
            else if (tokens.type() == CssToken.EOF) return;
            tokens.next();
        } while (braces > 0);
    }
}
