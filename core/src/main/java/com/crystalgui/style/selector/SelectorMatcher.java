package com.crystalgui.style.selector;

import com.crystalgui.style.Styleable;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Matches {@link Selector}s against elements. It reads the tree and writes nothing to it, so each thread can have one
 * of its own.
 *
 * <pre>{@code
 * SelectorMatcher matcher = new SelectorMatcher();
 * for (UIElement each : elements) {
 *     if (matcher.matches(selector, each)) found.add(each);
 * }
 * }</pre>
 *
 * <p><b>It keeps the positions it counts, so it is for a tree that is not changing</b>: after a change, make another.
 * Counting them once for all of a parent's children follows Blink's {@code NthIndexCache}
 * ({@code nth_index_cache.cc}, BSD-3-Clause).</p>
 */
public final class SelectorMatcher {

    /** With fewer siblings than this, looking through them costs less than keeping what was found. */
    private static final int KEPT_FROM = 32;

    /** And so it does the first few times anything is asked of them, such as for one element that changed. */
    private static final int LOOKED_THROUGH = 4;

    /** What counts towards a position: siblings of one type, or that match a list. */
    private record Counted(boolean fromEnd, String type, SelectorList of) {
    }

    /** What was found by looking through one parent's children. */
    private static final class Kept {
        private int asked;
        /** Where each of them is. */
        private Map<Styleable, Integer> indexes;
        /** By what counts, the position of each of them that does. */
        private final Map<Counted, Map<Styleable, Integer>> positions = new HashMap<>();
        /** By a selector, the first of them it matches; their number when it is none. */
        private final Map<Selector, Integer> firsts = new IdentityHashMap<>();
    }

    private final Map<List<?>, Kept> kept = new IdentityHashMap<>();

    /** Where to keep what is found by looking through {@code siblings}; null when it is not worth it. */
    private Kept keeping(List<?> siblings) {
        if (siblings.size() < KEPT_FROM) return null;
        Kept known = kept.computeIfAbsent(siblings, k -> new Kept());
        return known.asked++ < LOOKED_THROUGH ? null : known;
    }

    /** Whether {@code selector} chooses {@code element}. One with a pseudo-element chooses no ordinary element. */
    public boolean matches(Selector selector, Styleable element) {
        return selector.pseudoElement() == null && matchesOriginating(selector, element);
    }

    /** Whether {@code element} is the one {@code selector}'s pseudo-element belongs to, or that it chooses if it has none. */
    public boolean matchesOriginating(Selector selector, Styleable element) {
        return all(selector.subject().simple(), element)
                && matchRest(selector, selector.compounds().size() - 1, element) == Result.MATCHED;
    }

    /** Whether {@code part} passes the tests after {@code selector}'s {@code ::part()}. */
    public boolean matchesAfterPart(Selector selector, Styleable part) {
        return all(selector.subject().after(), part);
    }

    /** Whether {@code test}, on its own, is true of {@code element}. */
    public boolean passes(SimpleSelector test, Styleable element) {
        return switch (test.kind()) {
            case UNIVERSAL -> true;
            case TYPE -> element.matchesType(test.name());
            case ID -> element.getId().equals(test.name());
            case CLASS -> element.hasClass(test.name());
            case PSEUDO_CLASS -> test.pseudoClass().applies(element);
            case STATE -> element.customStates().contains(test.name());
            case IS, WHERE -> any(test.list(), element);
            case NOT -> !any(test.list(), element);
            case NTH -> isNth(test.nth(), element);
            case EMPTY -> !element.hasContents();
            // Never among an element's tests: a compound keeps its pseudo-element apart.
            case PART, HIGHLIGHT -> false;
        };
    }

    /** Whether a sibling before {@code element} matches {@code selector}: the one just before it, for {@code next}. */
    public boolean follows(Selector selector, boolean next, Styleable element) {
        List<? extends Styleable> siblings = element.siblings();
        int at = indexIn(siblings, element);
        if (next) return at > 0 && matches(selector, siblings.get(at - 1));
        Kept keep = keeping(siblings);
        if (keep == null) {
            for (int i = 0; i < at; i++) {
                if (matches(selector, siblings.get(i))) return true;
            }
            return false;
        }
        // Every sibling after the first match follows it, so each list is looked through once
        Integer first = keep.firsts.get(selector);
        if (first == null) {
            first = 0;
            while (first < siblings.size() && !matches(selector, siblings.get(first))) first++;
            keep.firsts.put(selector, first);
        }
        return first < at;
    }

    // ── Combinators ─────────────────────────────────────────────────────────────────────────────

    /** Why what is left of an element did not match. Each saves its caller tries that cannot: retries multiply. */
    private enum Result {
        MATCHED,
        /** Not from this element, but it may from a sibling before it. */
        TRY_BEFORE,
        /** Not from any of these siblings, but it may from an element further out. */
        TRY_FURTHER_OUT,
        /** The ancestors ran out, and one further out has only fewer of them. */
        NEVER
    }

    /** Matches the compounds before {@code index}, from {@code element}, which matched the one there. */
    private Result matchRest(Selector selector, int index, Styleable element) {
        if (index == 0) return Result.MATCHED;
        List<SimpleSelector> compound = selector.compounds().get(index - 1).simple();
        switch (selector.combinators().get(index - 1)) {
            case CHILD: {
                Styleable parent = element.getParent();
                if (parent == null) return Result.NEVER;
                if (!all(compound, parent)) return Result.TRY_FURTHER_OUT;
                // The siblings before this element have the same parent
                Result result = matchRest(selector, index - 1, parent);
                return result == Result.TRY_BEFORE ? Result.TRY_FURTHER_OUT : result;
            }
            case DESCENDANT: {
                for (Styleable above = element.getParent(); above != null; above = above.getParent()) {
                    if (!all(compound, above)) continue;
                    Result result = matchRest(selector, index - 1, above);
                    if (result == Result.MATCHED || result == Result.NEVER) return result;
                }
                return Result.NEVER;
            }
            case NEXT_SIBLING: {
                List<? extends Styleable> siblings = element.siblings();
                int at = indexIn(siblings, element);
                if (at == 0) return Result.TRY_FURTHER_OUT;
                Styleable before = siblings.get(at - 1);
                return all(compound, before) ? matchRest(selector, index - 1, before) : Result.TRY_BEFORE;
            }
            case SUBSEQUENT_SIBLING: {
                List<? extends Styleable> siblings = element.siblings();
                for (int i = indexIn(siblings, element) - 1; i >= 0; i--) {
                    Styleable before = siblings.get(i);
                    if (!all(compound, before)) continue;
                    Result result = matchRest(selector, index - 1, before);
                    if (result != Result.TRY_BEFORE) return result;
                }
                return Result.TRY_FURTHER_OUT;
            }
            default:
                throw new IllegalStateException("no such combinator");
        }
    }

    private boolean all(List<SimpleSelector> tests, Styleable element) {
        for (int i = 0; i < tests.size(); i++) {
            if (!passes(tests.get(i), element)) return false;
        }
        return true;
    }

    private boolean any(SelectorList list, Styleable element) {
        List<Selector> selectors = list.selectors();
        for (int i = 0; i < selectors.size(); i++) {
            if (matches(selectors.get(i), element)) return true;
        }
        return false;
    }

    // ── Positions ───────────────────────────────────────────────────────────────────────────────

    private boolean isNth(Nth nth, Styleable element) {
        if (nth.of() != null && !any(nth.of(), element)) return false;
        if (nth.side() != Nth.Side.END && !nth.has(position(nth, false, element))) return false;
        return nth.side() == Nth.Side.START || nth.has(position(nth, true, element));
    }

    /** Where {@code element}, which counts itself, is among the siblings that do. */
    private int position(Nth nth, boolean fromEnd, Styleable element) {
        List<? extends Styleable> siblings = element.siblings();
        int size = siblings.size();
        if (!nth.ofType() && nth.of() == null) {
            int index = indexIn(siblings, element);
            return fromEnd ? size - index : index + 1;
        }
        Counted counted = new Counted(fromEnd, nth.ofType() ? element.tagName() : null, nth.of());
        Kept keep = keeping(siblings);
        if (keep == null) {
            int position = 1;
            int step = fromEnd ? -1 : 1;
            for (int i = fromEnd ? size - 1 : 0; siblings.get(i) != element; i += step) {
                if (counts(counted, siblings.get(i))) position++;
            }
            return position;
        }
        Map<Styleable, Integer> known = keep.positions.get(counted);
        if (known == null) {
            // Not computeIfAbsent: what a list tests can count positions of its own
            known = new IdentityHashMap<>();
            for (int i = 0; i < size; i++) {
                Styleable sibling = siblings.get(fromEnd ? size - 1 - i : i);
                if (counts(counted, sibling)) known.put(sibling, known.size() + 1);
            }
            keep.positions.put(counted, known);
        }
        return known.get(element);
    }

    private boolean counts(Counted counted, Styleable sibling) {
        if (counted.type() != null && !counted.type().equals(sibling.tagName())) return false;
        return counted.of() == null || any(counted.of(), sibling);
    }

    private int indexIn(List<? extends Styleable> siblings, Styleable element) {
        int size = siblings.size();
        Kept keep = keeping(siblings);
        if (keep == null) {
            for (int i = 0; i < size; i++) {
                if (siblings.get(i) == element) return i;
            }
            throw new IllegalStateException(element + " is not among its siblings");
        }
        if (keep.indexes == null) {
            keep.indexes = new IdentityHashMap<>(size);
            for (int i = 0; i < size; i++) keep.indexes.put(siblings.get(i), i);
        }
        return keep.indexes.get(element);
    }
}
