package com.crystalgui.style.selector;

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
 * @param list        what is in the brackets, for {@link Kind#IS}, {@link Kind#WHERE} and {@link Kind#NOT} only
 * @param nth         the positions, for {@link Kind#NTH} only
 */
public record SimpleSelector(Kind kind, String name, @Nullable PseudoClasses pseudoClass, @Nullable SelectorList list,
                             @Nullable Nth nth) {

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
        /** {@code ::part()}, which is a real element in a shadow tree. */
        PART,
        /** {@code ::highlight()}, which is paint over the element's text. */
        HIGHLIGHT
    }

    static SimpleSelector named(Kind kind, String name) {
        return new SimpleSelector(kind, name, null, null, null);
    }

    /** What this adds to a selector's {@link Specificity}. */
    public int specificity() {
        return switch (kind) {
            case UNIVERSAL, WHERE -> 0;
            case TYPE, PART, HIGHLIGHT -> Specificity.of(0, 0, 1);
            case CLASS, PSEUDO_CLASS, STATE, EMPTY -> Specificity.of(0, 1, 0);
            case ID -> Specificity.of(1, 0, 0);
            case IS, NOT -> list.specificity();
            case NTH -> Specificity.add(Specificity.of(0, 1, 0), nth.of() == null ? 0 : nth.of().specificity());
        };
    }
}
