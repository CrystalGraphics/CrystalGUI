package com.crystalgui.style.sheet.syntax;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
 *   <li>{@code @scope}'s rules are read, and numbered with the rest, whatever its brackets say. Each has its
 *       {@link Rule#scope}. A declaration in it that is in no rule is a {@link Rule} that {@link Rule#isStray};</li>
 *   <li>any other at-rule is skipped with its block, and is a {@link Rule} with {@link Rule#atRule} and nothing
 *       else;</li>
 *   <li>a rule nested in another is skipped with its block;</li>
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
     */
    public record Rule(int order, List<Selector> selectors, List<Declaration> declarations,
                       int start, int bodyStart, int bodyEnd, int end, @Nullable String atRule,
                       @Nullable Scope scope) {

        static Rule at(String name, int start, int end) {
            return new Rule(-1, List.of(), List.of(), start, end, end, end, name, null);
        }

        private static Rule stray(int start, int end, Scope scope) {
            return new Rule(-1, List.of(), List.of(), start, -1, -1, end, null, scope);
        }

        /** Whether it is only text that is in an {@code @scope} and in no rule: a declaration with no selector. */
        public boolean isStray() {
            return bodyStart < 0;
        }
    }

    private final String source;
    private final CssTokenizer tokens;
    private int order;

    private CssSyntax(String source) {
        this.source = source;
        this.tokens = new CssTokenizer(source, true);
    }

    /** Every rule of a stylesheet, in order. */
    public static List<Rule> rules(String source) {
        CssSyntax parser = new CssSyntax(source);
        List<Rule> out = new ArrayList<>();
        parser.tokens.next();
        parser.rules(out, null);
        return out;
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
            if (scope != null && tokens.type().blank()) {
                tokens.next();
            } else if (scope != null && tokens.type() == CssToken.RIGHT_BRACE) {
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
                tokens.next();
                return Rule.at(atRule, start, tokens.start());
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
        if (atRule != null && (atRule.equalsIgnoreCase("@font-face")
                || atRule.equalsIgnoreCase("@font-palette-values")) && scope == null) {
            // Its descriptors read as declarations; it chooses nothing, so it has no order
            int bodyStart = tokens.end();
            tokens.next();
            List<Declaration> descriptors = block(bodyStart);
            int bodyEnd = tokens.start();
            int end = tokens.end();
            if (tokens.type() == CssToken.RIGHT_BRACE) tokens.next();
            return new Rule(-1, List.of(), descriptors, start, bodyStart, bodyEnd, end, atRule, null);
        }
        if (atRule != null) {
            skipBlock();
            return Rule.at(atRule, start, tokens.start());
        }
        select(selectors, from, tokens.start());
        int bodyStart = tokens.end();
        tokens.next();
        List<Declaration> declarations = block(bodyStart);
        int bodyEnd = tokens.start();
        int end = tokens.end();
        if (tokens.type() == CssToken.RIGHT_BRACE) tokens.next();
        boolean kept = !selectors.isEmpty() && !declarations.isEmpty();
        return new Rule(kept ? order++ : -1, selectors, declarations,
                selectors.isEmpty() ? start : selectors.get(0).start(), bodyStart, bodyEnd, end, null, scope);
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
        List<Declaration> out = new ArrayList<>();
        int start = from;
        while (true) {
            while (tokens.type().blank()) tokens.next();
            if (tokens.type() == CssToken.EOF || tokens.type() == CssToken.RIGHT_BRACE) return out;
            if (tokens.type() != CssToken.SEMICOLON) {
                Declaration declaration = tokens.type() == CssToken.IDENT ? declaration(start) : null;
                if (declaration != null) out.add(declaration);
                else skipDeclaration();
            }
            if (tokens.type() == CssToken.SEMICOLON) tokens.next();
            start = tokens.start();
        }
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

    /** Skips what is not a declaration: to its {@code ;}, past a nested rule's block, or to the block's end. */
    private void skipDeclaration() {
        int depth = 0;
        while (true) {
            CssToken type = tokens.type();
            if (type == CssToken.EOF || type == CssToken.RIGHT_BRACE) return;
            if (type == CssToken.SEMICOLON && depth == 0) return;
            if (type == CssToken.LEFT_BRACE) {
                skipBlock();
                return;
            }
            if (type.opens()) depth++;
            else if (type.closes() && depth > 0) depth--;
            tokens.next();
        }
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
