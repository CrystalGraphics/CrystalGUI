package com.crystalgui.style.selector;

import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A full selector chain, e.g. {@code .panel > .row .button:hover}. {@link CompoundSelector}s are
 * matched right-to-left: the rightmost compound must match the target element, then ancestors are
 * walked to satisfy each remaining combinator in turn — the standard CSS selector-matching order. A
 * descendant combinator tries every ancestor that matches, not only the nearest.
 */
public record Selector(List<CompoundSelector> compounds, List<Combinator> combinators) {

    public enum Combinator { CHILD, DESCENDANT }

    public Selector {
        if (compounds.isEmpty()) {
            throw new IllegalArgumentException("Selector must have at least one compound selector");
        }
        if (combinators.size() != compounds.size() - 1) {
            throw new IllegalArgumentException("Expected " + (compounds.size() - 1) + " combinators for "
                    + compounds.size() + " compound selectors, got " + combinators.size());
        }
    }

    /**
     * The pseudo-element this selector targets, or null for an ordinary selector.
     *
     * <p>Read from the rightmost compound only, because that is the only place CSS allows one: a
     * pseudo-element is not a real element, so nothing may be selected relative to it.</p>
     */
    @Nullable
    public CompoundSelector.Part pseudoElement() {
        return compounds.get(compounds.size() - 1).pseudoElement();
    }

    /**
     * Whether this selector's pseudo-element selects a real element in a shadow tree
     * ({@code ::part}) rather than a paint-time overlay ({@code ::highlight}).
     *
     * @see CompoundSelector#selectsShadowPart()
     */
    public boolean selectsShadowPart() {
        return compounds.get(compounds.size() - 1).selectsShadowPart();
    }

    /**
     * Whether this selector applies to {@code element}'s own style.
     *
     * <p>Always false when a pseudo-element is present — those rules style an overlay, not the element,
     * and are routed separately by {@code StyleEngine}. See {@link #matchesOriginating}.</p>
     */
    public boolean matches(Styleable element) {
        if (pseudoElement() != null) return false;
        return matchesOriginating(element);
    }

    /**
     * Whether the parts after the pseudo-element describe {@code part} — @see
     * CompoundSelector#matchesAfterPseudoElement.
     */
    public boolean matchesAfterPseudoElement(Styleable part) {
        return compounds.get(compounds.size() - 1).matchesAfterPseudoElement(part);
    }

    /**
     * Whether {@code element} is the <b>originating element</b> — the one a pseudo-element hangs off.
     *
     * <p>Identical to {@link #matches} except that a trailing pseudo-element is ignored rather than
     * disqualifying. This is what {@code .code text::highlight(keyword)} is matched with.</p>
     */
    public boolean matchesOriginating(Styleable element) {
        int lastIndex = compounds.size() - 1;
        return compounds.get(lastIndex).matchesOriginating(element)
                && matchAbove(lastIndex, element) == Result.MATCHED;
    }

    private enum Result {
        MATCHED,
        /** Not from this element, but a descendant combinator may still match from one further out. */
        TRY_FURTHER_OUT,
        /** The ancestors ran out, and one further out has only fewer of them. Without it, retries multiply. */
        NEVER
    }

    /** Matches {@code compounds[0..index)} against the ancestors of {@code element}, which matched {@code compounds[index]}. */
    private Result matchAbove(int index, Styleable element) {
        if (index == 0) return Result.MATCHED;
        var compound = compounds.get(index - 1);
        Styleable ancestor = element.getParent();
        if (combinators.get(index - 1) == Combinator.CHILD) {
            if (ancestor == null) return Result.NEVER;
            return compound.matches(ancestor) ? matchAbove(index - 1, ancestor) : Result.TRY_FURTHER_OUT;
        }
        for (; ancestor != null; ancestor = ancestor.getParent()) {
            if (!compound.matches(ancestor)) continue;
            Result result = matchAbove(index - 1, ancestor);
            if (result != Result.TRY_FURTHER_OUT) return result;
        }
        return Result.NEVER;
    }

    public int specificity() {
        int total = 0;
        for (var c : compounds) total += c.specificity();
        return total;
    }

    /** Parses one combinator selector chain, e.g. {@code .panel > .row .button:hover}. No commas —
     * comma-separated selector lists are split into separate {@code Selector.parse} calls by the
     * caller (one rule block can share its declarations across several selectors). */
    public static Selector parse(String raw) {
        String spaced = raw.trim().replace(">", " > ");
        String[] tokens = spaced.trim().split("\\s+");

        List<CompoundSelector> compounds = new ArrayList<>();
        List<Combinator> combinators = new ArrayList<>();
        Combinator pending = null;

        for (String token : tokens) {
            if (token.isEmpty()) continue;
            if (token.equals(">")) {
                pending = Combinator.CHILD;
                continue;
            }
            if (!compounds.isEmpty()) {
                combinators.add(pending != null ? pending : Combinator.DESCENDANT);
            }
            pending = null;
            compounds.add(CompoundSelector.parse(token));
        }
        return new Selector(compounds, combinators);
    }
}
