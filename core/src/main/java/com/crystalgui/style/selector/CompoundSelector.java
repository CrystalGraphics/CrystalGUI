package com.crystalgui.style.selector;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tests with no combinator between them: {@code button.primary:hover}. A {@link Selector} is one or more of these.
 *
 * <p>In {@code dropdown::part(menu):open}, {@code dropdown} is the element the part belongs to, its <b>originating
 * element</b>, and {@code :open} is tested on the menu. A dropdown is never open itself, so testing it there left the
 * menu at its closed opacity.</p>
 *
 * @param simple        the tests before any pseudo-element
 * @param pseudoElement {@code ::part()} or {@code ::highlight()}; only a selector's last compound can have one
 * @param after         the tests after {@code ::part()}, for the part itself
 */
public record CompoundSelector(List<SimpleSelector> simple, @Nullable SimpleSelector pseudoElement,
                               List<SimpleSelector> after) {

    public CompoundSelector {
        simple = List.copyOf(simple);
        after = List.copyOf(after);
        if (simple.isEmpty() && pseudoElement == null) throw new IllegalArgumentException("Empty compound selector");
    }

    /** As {@link Specificity} counts it. */
    public int specificity() {
        int total = pseudoElement == null ? 0 : pseudoElement.specificity();
        for (SimpleSelector each : simple) total = Specificity.add(total, each.specificity());
        for (SimpleSelector each : after) total = Specificity.add(total, each.specificity());
        return total;
    }
}
