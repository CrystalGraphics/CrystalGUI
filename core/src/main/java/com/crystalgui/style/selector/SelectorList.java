package com.crystalgui.style.selector;

import java.util.List;
import java.util.Map;

/**
 * A list of selectors: what is in the brackets of {@code :is()}, {@code :not()} or {@code :nth-child(2 of ...)}, or of
 * an {@code @scope}. Empty when {@code :is()} or {@code :where()} held none that could be read: it then matches nothing.
 *
 * @param specificity the most specific one's, whichever of them matches
 * @param namesScope  whether {@code :scope} is anywhere in them
 */
public record SelectorList(List<Selector> selectors, int specificity, boolean namesScope) {

    public SelectorList(List<Selector> selectors) {
        this(List.copyOf(selectors), most(selectors), selectors.stream().anyMatch(Selector::namesScope));
    }

    /**
     * Reads a comma-separated list, without pseudo-elements, such as where an {@code @scope} starts or ends.
     *
     * @param scoped whether each is read from a scope's root, as {@link Selector#parseScoped} does
     * @throws IllegalArgumentException when any of them cannot be read
     */
    public static SelectorList parse(String text, boolean scoped) {
        return parse(text, scoped, Map.of());
    }

    /** As {@link #parse(String, boolean)}, with types renamed as {@link Selector#parse(String, Map)} does. */
    public static SelectorList parse(String text, boolean scoped, Map<String, String> typeNames) {
        return SelectorParser.parseList(text, scoped, typeNames);
    }

    private static int most(List<Selector> selectors) {
        int most = 0;
        for (Selector each : selectors) most = Math.max(most, each.specificity());
        return most;
    }
}
