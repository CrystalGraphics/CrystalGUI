package com.crystalgui.style.selector;

import com.crystalgui.style.Styleable;

import java.util.List;

/**
 * Matches {@link Selector}s against elements. Made for one pass on one thread, then dropped: it reads the tree and
 * writes nothing to it.
 *
 * <pre>{@code
 * SelectorMatcher matcher = new SelectorMatcher();
 * for (UIElement each : elements) {
 *     if (matcher.matches(selector, each)) found.add(each);
 * }
 * }</pre>
 */
public final class SelectorMatcher {

    /** Whether {@code selector} chooses {@code element}. One with a pseudo-element chooses no ordinary element. */
    public boolean matches(Selector selector, Styleable element) {
        return selector.pseudoElement() == null && matchesOriginating(selector, element);
    }

    /** Whether {@code element} is the one {@code selector}'s pseudo-element belongs to, or that it chooses if it has none. */
    public boolean matchesOriginating(Selector selector, Styleable element) {
        return all(selector.subject().simple(), element)
                && matchAbove(selector, selector.compounds().size() - 1, element) == Result.MATCHED;
    }

    /** Whether {@code part} passes the tests after {@code selector}'s {@code ::part()}. */
    public boolean matchesAfterPart(Selector selector, Styleable part) {
        return all(selector.subject().after(), part);
    }

    private enum Result {
        MATCHED,
        /** Not from this element, but a descendant combinator may still match from one further out. */
        TRY_FURTHER_OUT,
        /** The ancestors ran out, and one further out has only fewer of them. Without it, retries multiply. */
        NEVER
    }

    /** Matches the compounds before {@code index} against what is above {@code element}, which matched the one there. */
    private Result matchAbove(Selector selector, int index, Styleable element) {
        if (index == 0) return Result.MATCHED;
        List<SimpleSelector> compound = selector.compounds().get(index - 1).simple();
        Styleable ancestor = element.getParent();
        if (selector.combinators().get(index - 1) == Selector.Combinator.CHILD) {
            if (ancestor == null) return Result.NEVER;
            return all(compound, ancestor) ? matchAbove(selector, index - 1, ancestor) : Result.TRY_FURTHER_OUT;
        }
        for (; ancestor != null; ancestor = ancestor.getParent()) {
            if (!all(compound, ancestor)) continue;
            Result result = matchAbove(selector, index - 1, ancestor);
            if (result != Result.TRY_FURTHER_OUT) return result;
        }
        return Result.NEVER;
    }

    private boolean all(List<SimpleSelector> tests, Styleable element) {
        for (int i = 0; i < tests.size(); i++) {
            if (!passes(tests.get(i), element)) return false;
        }
        return true;
    }

    private boolean passes(SimpleSelector test, Styleable element) {
        return switch (test.kind()) {
            case UNIVERSAL -> true;
            case TYPE -> element.matchesType(test.name());
            case ID -> element.getId().equals(test.name());
            case CLASS -> element.hasClass(test.name());
            case PSEUDO_CLASS -> test.pseudoClass().applies(element);
            case STATE -> element.customStates().contains(test.name());
            case IS, WHERE -> any(test.list(), element);
            case NOT -> !any(test.list(), element);
            // Never among an element's tests: a compound keeps its pseudo-element apart.
            case PART, HIGHLIGHT -> false;
        };
    }

    private boolean any(SelectorList list, Styleable element) {
        List<Selector> selectors = list.selectors();
        for (int i = 0; i < selectors.size(); i++) {
            if (matches(selectors.get(i), element)) return true;
        }
        return false;
    }
}
