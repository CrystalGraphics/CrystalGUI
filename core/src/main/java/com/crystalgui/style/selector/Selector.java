package com.crystalgui.style.selector;

import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * One selector: {@code .panel > .row button:not(.primary)}. It only holds what was read; {@link SelectorMatcher}
 * matches it.
 *
 * <pre>{@code
 * Selector open = Selector.parse(".quest:not(.done) > text");
 * if (open.matches(element)) count++;
 * open.specificity() == Specificity.of(0, 2, 1);      // true
 * }</pre>
 *
 * @param combinators what is between each two {@code compounds}, so one fewer than them
 * @param specificity as {@link Specificity} counts it
 * @param namesScope  whether {@code :scope} is anywhere in it, so that what it matches depends on the scope
 */
public record Selector(List<CompoundSelector> compounds, List<Combinator> combinators, int specificity,
                       boolean namesScope) {

    public enum Combinator {
        /** {@code >}. */
        CHILD,
        /** A space. */
        DESCENDANT,
        /** {@code +}: the sibling just before. */
        NEXT_SIBLING,
        /** {@code ~}: any sibling before. */
        SUBSEQUENT_SIBLING;

        /** Whether it is between two elements with the same parent. */
        public boolean isSibling() {
            return this == NEXT_SIBLING || this == SUBSEQUENT_SIBLING;
        }
    }

    public Selector(List<CompoundSelector> compounds, List<Combinator> combinators) {
        this(List.copyOf(compounds), List.copyOf(combinators), total(compounds), namesScope(compounds));
    }

    public Selector {
        if (compounds.isEmpty()) throw new IllegalArgumentException("Selector must have at least one compound selector");
        if (combinators.size() != compounds.size() - 1) {
            throw new IllegalArgumentException("Expected " + (compounds.size() - 1) + " combinators for "
                    + compounds.size() + " compound selectors, got " + combinators.size());
        }
    }

    private static boolean namesScope(List<CompoundSelector> compounds) {
        for (CompoundSelector each : compounds) {
            if (each.pseudoElement() != null && each.pseudoElement().namesScope()) return true;
            for (SimpleSelector test : each.simple()) {
                if (test.namesScope()) return true;
            }
        }
        return false;
    }

    private static int total(List<CompoundSelector> compounds) {
        int total = 0;
        for (CompoundSelector each : compounds) total = Specificity.add(total, each.specificity());
        return total;
    }

    /**
     * Reads one selector. Each selector in a comma-separated list is read on its own, by the caller.
     *
     * @throws IllegalArgumentException for one that is malformed or uses what is not supported, saying which
     */
    public static Selector parse(String text) {
        return parse(text, Map.of());
    }

    /**
     * As {@link #parse(String)}, where some types written with no namespace stand for one with it.
     *
     * <pre>{@code
     * Selector.parse("g > text", Map.of("text", "svg:text"));   // as "g > svg|text"
     * Selector.parse("crystalgui|text", Map.of("text", "svg:text"));   // a namespace written is kept
     * }</pre>
     *
     * @param typeNames each type as written, to its {@code namespace:name}
     */
    public static Selector parse(String text, Map<String, String> typeNames) {
        return SelectorParser.parse(text, typeNames);
    }

    /**
     * As {@link #parse}, for a selector in an {@code @scope}. It can start with a combinator, and one that does, or
     * that has no {@code :scope}, is read from the scope's root: {@code > img} is {@code :where(:scope) > img}, and
     * {@code img} is {@code :where(:scope) img}.
     */
    public static Selector parseScoped(String text) {
        return parseScoped(text, Map.of());
    }

    /** As {@link #parseScoped(String)}, with types renamed as {@link #parse(String, Map)} does. */
    public static Selector parseScoped(String text, Map<String, String> typeNames) {
        return SelectorParser.parseScoped(text, typeNames);
    }

    /** The last compound, which is for the element the selector chooses. */
    public CompoundSelector subject() {
        return compounds.get(compounds.size() - 1);
    }

    /** {@code ::part()} or {@code ::highlight()}, or null for a selector that chooses an ordinary element. */
    @Nullable
    public SimpleSelector pseudoElement() {
        return subject().pseudoElement();
    }

    /** Whether this has {@code ::part()}, which chooses a real element, and not {@code ::highlight()}. */
    public boolean selectsShadowPart() {
        SimpleSelector pseudo = pseudoElement();
        return pseudo != null && pseudo.kind() == SimpleSelector.Kind.PART;
    }

    /** Whether this chooses {@code element}; never, for one with a pseudo-element. */
    public boolean matches(Styleable element) {
        return new SelectorMatcher().matches(this, element);
    }
}
