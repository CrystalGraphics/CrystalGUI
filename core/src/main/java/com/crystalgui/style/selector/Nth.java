package com.crystalgui.style.selector;

import org.jetbrains.annotations.Nullable;

/**
 * Which positions among its siblings an element can have: every {@code step}th one, from {@code offset}. The first
 * sibling is 1.
 *
 * <pre>{@code
 * new Nth(2, 1, Nth.Side.START, false, null);     // :nth-child(odd)
 * new Nth(0, 1, Nth.Side.END, true, null);        // :last-of-type
 * new Nth(0, 1, Nth.Side.BOTH, false, null);      // :only-child
 * }</pre>
 *
 * @param ofType whether only siblings of the element's own type count
 * @param of     what else a sibling, and the element, has to match to count; null for nothing
 */
public record Nth(int step, int offset, Side side, boolean ofType, @Nullable SelectorList of) {

    /** Where positions are counted from. */
    public enum Side {
        START,
        END,
        /** Each in turn: the position has to be one of these from both. */
        BOTH
    }

    /** Whether {@code position} is one of them. */
    public boolean has(int position) {
        // In long, as either can be as large as an int gets
        long past = (long) position - offset;
        return step == 0 ? past == 0 : past % step == 0 && past / step >= 0;
    }
}
