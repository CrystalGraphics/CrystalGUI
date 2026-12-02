package com.crystalgui.style.selector;

import java.util.List;

/**
 * Where a {@code :has()} argument can find what it is after, from the element asked about: below it, or among the
 * siblings after it, and how far. Read from the argument's combinators.
 *
 * <pre>{@code
 * HasReach.of(argument);    // :has(> .a)       below, depth 1
 *                           // :has(.a .b)      below, any depth, and one search answers every element in it
 *                           // :has(+ .a > .b)  the next sibling, and its children
 *                           // :has(~ .a)       every later sibling, and nothing below them
 * }</pre>
 *
 * <p>Ported from Blink's {@code CheckPseudoHasArgumentContext} ({@code css/check_pseudo_has_argument_context.cc},
 * BSD-3-Clause), whose eleven traversal scopes are these fields.</p>
 *
 * @param siblings     whether it starts with {@code +} or {@code ~}, so it looks after the element, not below it
 * @param distance     how many siblings after it, or {@link #UNLIMITED}
 * @param depth        how far below each, or {@link #UNLIMITED}; 0 for none
 * @param wholeSubtree whether it starts with a space and has no limit, so that a match from an element is a match from
 *                     everything above it, and none is none from anything below it
 */
public record HasReach(boolean siblings, int distance, int depth, boolean wholeSubtree) {

    /** No limit. */
    public static final int UNLIMITED = Integer.MAX_VALUE;

    /** Where {@code argument}, which starts with its anchor, searches. */
    public static HasReach of(Selector argument) {
        List<Selector.Combinator> combinators = argument.combinators();
        boolean siblings = combinators.get(0).isSibling();
        int at = 0;
        int distance = 0;
        for (; at < combinators.size() && combinators.get(at).isSibling(); at++) {
            if (combinators.get(at) == Selector.Combinator.SUBSEQUENT_SIBLING) distance = UNLIMITED;
            else if (distance != UNLIMITED) distance++;
        }
        int depth = 0;
        for (; at < combinators.size(); at++) {
            Selector.Combinator each = combinators.get(at);
            if (each == Selector.Combinator.DESCENDANT) depth = UNLIMITED;
            else if (each == Selector.Combinator.CHILD && depth != UNLIMITED) depth++;
        }
        return new HasReach(siblings, distance, depth, combinators.get(0) == Selector.Combinator.DESCENDANT);
    }
}
