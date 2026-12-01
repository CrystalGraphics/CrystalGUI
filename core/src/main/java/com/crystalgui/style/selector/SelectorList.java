package com.crystalgui.style.selector;

import java.util.List;

/**
 * The selectors in {@code :is()}, {@code :where()}, {@code :not()} or {@code :nth-child(2 of ...)}. Empty when
 * {@code :is()} or {@code :where()} held none that could be read: it then matches nothing.
 *
 * @param specificity the most specific one's, whichever of them matches
 */
public record SelectorList(List<Selector> selectors, int specificity) {

    public SelectorList(List<Selector> selectors) {
        this(List.copyOf(selectors), most(selectors));
    }

    private static int most(List<Selector> selectors) {
        int most = 0;
        for (Selector each : selectors) most = Math.max(most, each.specificity());
        return most;
    }
}
