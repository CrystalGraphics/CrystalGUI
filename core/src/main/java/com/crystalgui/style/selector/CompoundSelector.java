package com.crystalgui.style.selector;

import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tests with no combinator between them: {@code button.primary:hover}. A {@link Selector} is one or more of these.
 *
 * <p>In {@code dropdown::part(menu):open}, {@code dropdown} is the element the part belongs to, its <b>originating
 * element</b>, and {@code :open} is tested on the menu. A dropdown is never open itself, so testing it there left the
 * menu at its closed opacity.</p>
 *
 * @param simple        the tests before any pseudo-element
 * @param pseudoElement {@code ::part()}, {@code ::slotted()} or {@code ::highlight()}; only a selector's last compound
 *                      can have one
 * @param after         the tests after {@code ::part()}, for the part itself
 */
public record CompoundSelector(List<SimpleSelector> simple, @Nullable SimpleSelector pseudoElement,
                               List<SimpleSelector> after) {

    public CompoundSelector {
        simple = List.copyOf(simple);
        after = List.copyOf(after);
        if (simple.isEmpty() && pseudoElement == null) throw new IllegalArgumentException("Empty compound selector");
    }

    private static final List<SimpleSelector.Kind> KEYS =
            List.of(SimpleSelector.Kind.ID, SimpleSelector.Kind.CLASS, SimpleSelector.Kind.TYPE);

    /**
     * Keys (an id, a class or a type) that every element passing {@code tests} has at least one of; none when it could
     * be any element. One narrows as well as all of them, as an element has every one that is named.
     */
    public static Set<String> keysOf(List<SimpleSelector> tests) {
        for (SimpleSelector.Kind kind : KEYS) {
            for (SimpleSelector test : tests) {
                if (test.kind() == kind) return Collections.singleton(test.name());
            }
        }
        for (SimpleSelector test : tests) {
            if (test.kind() != SimpleSelector.Kind.IS && test.kind() != SimpleSelector.Kind.WHERE) continue;
            Set<String> any = new HashSet<>();
            for (Selector each : test.list().selectors()) {
                Set<String> keys = keysOf(each.subject().simple());
                if (keys.isEmpty()) {
                    any.clear();
                    break;
                }
                any.addAll(keys);
            }
            if (!any.isEmpty()) return any;
        }
        return Collections.emptySet();
    }

    /**
     * Whether it could choose a shadow host from inside that host's own tree, where nothing but {@code :host} does, and
     * {@code :scope} when the host is the scope's root. Neither can be beside anything else but {@code :is()} and
     * {@code :where()} of the same, {@code :not()} and {@code :has()}.
     */
    public boolean canBeHost() {
        boolean named = false;
        for (SimpleSelector test : simple) {
            switch (test.kind()) {
                case HOST, SCOPE, ANCHOR -> named = true;
                // :host:has() searches the host's own shadow tree
                case HAS -> { }
                case IS, WHERE -> {
                    boolean any = false;
                    for (Selector each : test.list().selectors()) {
                        any |= each.compounds().size() == 1 && each.subject().canBeHost();
                    }
                    if (!any) return false;
                    named = true;
                }
                case NOT -> { }
                default -> {
                    return false;
                }
            }
        }
        return named;
    }

    /** As {@link Specificity} counts it. */
    public int specificity() {
        int total = pseudoElement == null ? 0 : pseudoElement.specificity();
        for (SimpleSelector each : simple) total = Specificity.add(total, each.specificity());
        for (SimpleSelector each : after) total = Specificity.add(total, each.specificity());
        return total;
    }
}
