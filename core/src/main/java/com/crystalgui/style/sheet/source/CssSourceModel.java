package com.crystalgui.style.sheet.source;

import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssTokenizer;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgui.text.TextRange;

/**
 * A stylesheet as TEXT — where every rule, selector and declaration actually is.
 *
 * <pre>{@code
 * CssSourceModel model = CssSourceModel.parse(sheetText);
 * for (CssSourceModel.Rule rule : model.rules()) {
 *     System.out.println(rule.sourceOrder() + " " + model.textOf(rule.range()));
 * }
 * }</pre>
 *
 * <p>{@link com.crystalgui.style.sheet.StyleSheet#parse} answers what a sheet means; this says where it says it. Both
 * read it through {@link CssSyntax}, so a rule's number here is the one the cascade gives it.</p>
 *
 * <p>Comments are kept, and a rule's range still slices the original text back byte for byte.</p>
 *
 * <p>Read only: {@link CssEdits} says what to change, as edits to the text.</p>
 */
public final class CssSourceModel {

    private final String source;

    private final List<Rule> rules;

    private final List<Comment> comments;

    private CssSourceModel(String source, List<Rule> rules, List<Comment> comments) {
        this.source = source;
        this.rules = List.copyOf(rules);
        this.comments = List.copyOf(comments);
    }

    /** One comment, kept: a write-back has to put the text back with them still in it. */
    public record Comment(String text, TextRange range) {
    }

    /** One selector out of a rule's list — {@code a, b} is two, each with its own range. */
    public record Selector(String text, TextRange range) {
    }

    /**
     * One declaration, with the property and the value separately placed.
     *
     * <p>Three ranges rather than one because an edit touches one of them: changing a value must not
     * rewrite the property, and neither may disturb the whitespace between them.</p>
     */
    public record Declaration(String property, String value, boolean important,
                              TextRange range, TextRange propertyRange, TextRange valueRange) {
    }

    /**
     * One rule as written.
     *
     * @param sourceOrder what {@code StyleSheet.parse} numbers this rule, or <b>-1</b> when it has no selector or no
     *                    declaration. Every {@code StyleRule} carries this number, so it is how a matched rule is
     *                    traced back to its text.
     * @param scoped      whether it is in an {@code @scope}. Its selector alone does not say what it is for, so never
     *                    match one by its text.
     */
    public record Rule(int sourceOrder, TextRange range, TextRange selectorsRange, TextRange bodyRange,
                       List<Selector> selectors, List<Declaration> declarations, boolean scoped) {
    }

    /**
     * Reads {@code source} positionally. Never throws: text that matches nothing yields no rules, which
     * is what an inspector should show for a sheet it cannot make sense of.
     */
    public static CssSourceModel parse(String source) {
        if (source == null || source.isEmpty()) return new CssSourceModel("", List.of(), List.of());

        List<Comment> comments = new ArrayList<>();
        CssTokenizer tokens = new CssTokenizer(source, true);
        while (tokens.next() != CssToken.EOF) {
            // A line comment holds nothing switched off: the cascade has it, CSS does not.
            if (tokens.type() == CssToken.COMMENT && tokens.text().startsWith("/*")) {
                comments.add(new Comment(tokens.text(), TextRange.of(tokens.start(), tokens.end())));
            }
        }

        List<Rule> rules = new ArrayList<>();
        for (CssSyntax.Rule rule : CssSyntax.rules(source)) {
            if (rule.atRule() != null || rule.isStray()) continue;
            List<Selector> selectors = new ArrayList<>();
            for (CssSyntax.Selector each : rule.selectors()) {
                TextRange range = TextRange.of(each.start(), each.end());
                selectors.add(new Selector(slice(source, range), range));
            }
            List<Declaration> declarations = new ArrayList<>();
            for (CssSyntax.Declaration each : rule.declarations()) {
                TextRange value = withTouchingComments(source, comments, range(each.valueStart(), each.valueEnd()),
                        each.valueStart(), each.valueLimit());
                if (value == null) value = TextRange.of(each.valueStart(), each.valueStart());
                declarations.add(new Declaration(each.name(), slice(source, value), each.important(),
                        TextRange.of(each.start(), each.end()), TextRange.of(each.nameStart(), each.nameEnd()), value));
            }
            TextRange whole = TextRange.of(rule.start(), rule.end());
            // From the first selector, not the rule: declarations in a nested at-rule use its parent's, written earlier
            TextRange selectorList = selectors.isEmpty() ? whole
                    : TextRange.of(selectors.get(0).range().start(), selectors.get(selectors.size() - 1).range().end());
            TextRange body = range(rule.bodyStart(), rule.bodyEnd());
            rules.add(new Rule(rule.order(), whole, selectorList, body == null ? whole : body, selectors, declarations,
                    rule.scope() != null));
        }
        return new CssSourceModel(source, rules, comments);
    }

    /**
     * The value widened over a comment touching either end on the same line — {@code a, b /* , c *}{@code /}, a
     * switched-off layer, which a write-back has to replace with the value. A comment on a line of its own is a
     * switched-off declaration, not part of this one, and stays out.
     */
    @Nullable
    private static TextRange withTouchingComments(String source, List<Comment> comments, @Nullable TextRange value,
                                                  int groupStart, int groupEnd) {
        if (value == null) return null;
        int start = value.start();
        int end = value.end();
        boolean grew = true;
        while (grew) {
            grew = false;
            for (Comment comment : comments) {
                TextRange at = comment.range();
                if (at.start() < groupStart || at.end() > groupEnd) continue;
                if (at.start() >= end && sameLineGap(source, end, at.start())) {
                    end = at.end();
                    grew = true;
                } else if (at.end() <= start && sameLineGap(source, at.end(), start)) {
                    start = at.start();
                    grew = true;
                }
            }
        }
        return TextRange.of(start, end);
    }

    private static boolean sameLineGap(String source, int from, int to) {
        for (int i = from; i < to; i++) {
            char c = source.charAt(i);
            if (c != ' ' && c != '\t') return false;
        }
        return true;
    }

    @Nullable
    private static TextRange range(int start, int end) {
        return end > start ? TextRange.of(start, end) : null;
    }

    private static String slice(String source, TextRange range) {
        return source.substring(range.start(), range.end());
    }

    /** The text a range covers, out of the source this was parsed from. */
    public String textOf(TextRange range) {
        return source.substring(range.start(), range.end());
    }

    /** The rule the cascade numbered {@code sourceOrder}, or null — how a matched {@code StyleRule} is
     * traced back to its text. */
    @Nullable
    public Rule ruleAt(int sourceOrder) {
        for (Rule rule : rules) {
            if (rule.sourceOrder() == sourceOrder) return rule;
        }
        return null;
    }

    public String source() {
        return source;
    }

    /** Every rule as written, in source order — including the ones the cascade skipped. */
    public List<Rule> rules() {
        return rules;
    }

    /** Every comment, in source order. */
    public List<Comment> comments() {
        return comments;
    }
}
