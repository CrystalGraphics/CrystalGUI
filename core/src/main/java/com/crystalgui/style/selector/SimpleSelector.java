package com.crystalgui.style.selector;

import java.util.Locale;

import com.crystalgui.style.PseudoClasses;
import org.jetbrains.annotations.Nullable;

/**
 * One test in a {@link CompoundSelector}: {@code .price}, {@code :hover}, {@code :not(.done)}.
 *
 * <pre>{@code
 * for (SimpleSelector each : compound.simple()) {
 *     if (each.kind() == SimpleSelector.Kind.CLASS) classes.add(each.name());
 * }
 * }</pre>
 *
 * @param name        what it names, without its punctuation: the class, the part, the state in {@code :state()}
 * @param pseudoClass the built-in state, for {@link Kind#PSEUDO_CLASS} only
 * @param list        what is in the brackets, for {@link Kind#IS}, {@link Kind#WHERE}, {@link Kind#NOT},
 *                    {@link Kind#HAS} and {@link Kind#SLOTTED}, and for a {@link Kind#HOST} that has them
 * @param nth         the positions, for {@link Kind#NTH} only
 */
public record SimpleSelector(Kind kind, String name, @Nullable PseudoClasses pseudoClass, @Nullable SelectorList list,
                             @Nullable Nth nth, @Nullable Value value) {

    /** What it tests. */
    public enum Kind {
        /** {@code *}. */
        UNIVERSAL,
        TYPE,
        ID,
        CLASS,
        /** A built-in state: {@code :hover}. */
        PSEUDO_CLASS,
        /** One an element's own class sets: {@code :state(locked)}. */
        STATE,
        IS,
        /** As {@link #IS}, and adds nothing to specificity. */
        WHERE,
        NOT,
        /** A position among its siblings: {@code :first-child}, {@code :nth-child()}, {@code :only-of-type}. */
        NTH,
        /** {@code :empty}. */
        EMPTY,
        /** {@code :scope}. */
        SCOPE,
        /** {@code :host} or {@code :host()}: the host of the shadow tree its sheet is on. */
        HOST,
        /** {@code :has()}: something below it, or after it, matches. Each entry starts with an {@link #ANCHOR}. */
        HAS,
        /** The element a {@code :has()} entry is read from. Never written: {@code :has(> .a)} is it, then {@code > .a}. */
        ANCHOR,
        /** {@code ::part()}, which is a real element in a shadow tree. */
        PART,
        /** {@code ::slotted()}, which is a real element in a slot. */
        SLOTTED,
        /** {@code ::highlight()}, which is paint over the element's text. */
        HIGHLIGHT,
        ATTRIBUTE,
        /** {@code :lang()}: the language here, the name a comma-separated list of tags. */
        LANG
    }

    /**
     * What an {@code [name op value]} asks of the value: {@code operator} is one of {@code =}, {@code ~=}, {@code |=},
     * {@code ^=}, {@code $=} or {@code *=}.
     */
    public record Value(String operator, String text, boolean ignoreCase) {

        public boolean matches(String actual) {
            String have = ignoreCase ? actual.toLowerCase(Locale.ROOT) : actual;
            String want = ignoreCase ? text.toLowerCase(Locale.ROOT) : text;
            return switch (operator) {
                case "~=" -> !want.isEmpty() && (" " + have + " ").contains(" " + want + " ");
                case "|=" -> have.equals(want) || have.startsWith(want + "-");
                case "^=" -> !want.isEmpty() && have.startsWith(want);
                case "$=" -> !want.isEmpty() && have.endsWith(want);
                case "*=" -> !want.isEmpty() && have.contains(want);
                default -> have.equals(want);
            };
        }
    }

    static SimpleSelector attribute(String name, @Nullable Value value) {
        return new SimpleSelector(Kind.ATTRIBUTE, name, null, null, null, value);
    }

    static SimpleSelector named(Kind kind, String name) {
        return new SimpleSelector(kind, name, null, null, null, null);
    }

    /** Whether it is after {@code ::}. */
    public boolean isPseudoElement() {
        return kind == Kind.PART || kind == Kind.SLOTTED || kind == Kind.HIGHLIGHT;
    }

    /** Whether it is {@code :scope}, or has one in its brackets. */
    public boolean namesScope() {
        return kind == Kind.SCOPE || list != null && list.namesScope()
                || nth != null && nth.of() != null && nth.of().namesScope();
    }

    /** What this adds to a selector's {@link Specificity}. */
    public int specificity() {
        return switch (kind) {
            case UNIVERSAL, WHERE, ANCHOR -> 0;
            case TYPE, PART, HIGHLIGHT -> Specificity.of(0, 0, 1);
            case CLASS, PSEUDO_CLASS, STATE, EMPTY, SCOPE, ATTRIBUTE, LANG -> Specificity.of(0, 1, 0);
            case HOST -> Specificity.add(Specificity.of(0, 1, 0), list == null ? 0 : list.specificity());
            case SLOTTED -> Specificity.add(Specificity.of(0, 0, 1), list.specificity());
            case ID -> Specificity.of(1, 0, 0);
            case IS, NOT, HAS -> list.specificity();
            case NTH -> Specificity.add(Specificity.of(0, 1, 0), nth.of() == null ? 0 : nth.of().specificity());
        };
    }
}
