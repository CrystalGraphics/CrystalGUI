package com.crystalgui.style.invalidation;

import org.jetbrains.annotations.Nullable;

/**
 * What one change can reach, from the element it is on: below it, among its siblings, and below those. Immutable. Null
 * means nothing.
 *
 * @param below         what it reaches below the element
 * @param siblings      which of its siblings it reaches
 * @param belowSiblings what it reaches below its siblings
 * @param span          which siblings those two are about: the next so many, {@link #ALL_AFTER}, {@link #ALL}, or 0
 *                      for none
 */
public record InvalidationReach(@Nullable InvalidationSet below, @Nullable InvalidationSet siblings,
                                @Nullable InvalidationSet belowSiblings, int span) {

    /** Every sibling after it. */
    public static final int ALL_AFTER = Integer.MAX_VALUE - 1;
    /** Every sibling, and the element itself: one that counts towards a position moves the others'. */
    public static final int ALL = Integer.MAX_VALUE;

    /** What either reaches. It makes a new one only when neither has all of the other. */
    @Nullable
    public static InvalidationReach join(@Nullable InvalidationReach a, @Nullable InvalidationReach b) {
        if (a == null || a == b) return b;
        if (b == null) return a;
        InvalidationSet below = InvalidationSet.join(a.below, b.below);
        InvalidationSet siblings = InvalidationSet.join(a.siblings, b.siblings);
        InvalidationSet belowSiblings = InvalidationSet.join(a.belowSiblings, b.belowSiblings);
        int span = Math.max(a.span, b.span);
        if (a.is(below, siblings, belowSiblings, span)) return a;
        if (b.is(below, siblings, belowSiblings, span)) return b;
        return new InvalidationReach(below, siblings, belowSiblings, span);
    }

    private boolean is(@Nullable InvalidationSet below, @Nullable InvalidationSet siblings,
                       @Nullable InvalidationSet belowSiblings, int span) {
        return this.below == below && this.siblings == siblings && this.belowSiblings == belowSiblings
                && this.span == span;
    }
}
