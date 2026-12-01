package com.crystalgui.style.selector;

import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The tests in some selectors that an element's own type, id, classes and states cannot decide, nor those of what is
 * above it: positions, {@code :empty} and the siblings before it. Two elements that agree on all of those and on
 * {@link #answers} match the same selectors, so they can share one match.
 *
 * <pre>{@code
 * SharingTests tests = new SharingTests();
 * tests.add(Selector.parse(".row:nth-child(odd)"));
 * tests.answers(matcher, firstRow).equals(tests.answers(matcher, thirdRow));   // true
 * tests.answers(matcher, panel);                                               // null: it is no .row, so none is asked
 * }</pre>
 *
 * <p><b>A new kind of test that reads anything else has to be added here</b>, or elements take each other's styles.</p>
 */
public final class SharingTests {

    /** {@code simple} on the element, or whether a sibling before it matches {@code before}. */
    private record Test(@Nullable SimpleSelector simple, @Nullable Selector before, boolean next) {

        boolean passes(SelectorMatcher matcher, Styleable element) {
            return simple != null ? matcher.passes(simple, element) : matcher.follows(before, next, element);
        }
    }

    /** A test, and the keys an element needs one of to be asked; none for any element. */
    private record Asked(Test test, Set<String> keys) {
    }

    private record Numbered(int number, Test test) {
    }

    private final Set<Asked> all = new LinkedHashSet<>();
    private final Map<Test, Numbered> numbered = new HashMap<>();
    private final Map<String, List<Numbered>> byKey = new HashMap<>();
    private final List<Numbered> ofAny = new ArrayList<>();

    public void add(Selector selector) {
        collect(selector, Collections.emptySet());
    }

    public void addAll(SharingTests other) {
        for (Asked each : other.all) add(each.test(), each.keys());
    }

    public void clear() {
        all.clear();
        numbered.clear();
        byKey.clear();
        ofAny.clear();
    }

    /** Which of the tests {@code element} passes, of those that can be about it; null for none. */
    @Nullable
    public BitSet answers(SelectorMatcher matcher, Styleable element) {
        if (all.isEmpty()) return null;
        BitSet out = ask(ofAny, matcher, element, null);
        for (String type : element.typeKeys()) out = ask(byKey.get(type), matcher, element, out);
        for (String cls : element.getClasses()) out = ask(byKey.get(cls), matcher, element, out);
        return element.getId().isEmpty() ? out : ask(byKey.get(element.getId()), matcher, element, out);
    }

    @Nullable
    private static BitSet ask(@Nullable List<Numbered> tests, SelectorMatcher matcher, Styleable element,
                              @Nullable BitSet passed) {
        if (tests == null) return passed;
        for (int i = 0; i < tests.size(); i++) {
            Numbered each = tests.get(i);
            if (!each.test().passes(matcher, element)) continue;
            if (passed == null) passed = new BitSet();
            passed.set(each.number());
        }
        return passed;
    }

    private void collect(Selector selector, Set<String> outer) {
        List<CompoundSelector> compounds = selector.compounds();
        for (int i = compounds.size() - 1; i >= 0; i--) {
            List<SimpleSelector> tests = compounds.get(i).simple();
            Set<String> keys = CompoundSelector.keysOf(tests);
            if (keys.isEmpty() && i == compounds.size() - 1) keys = outer;
            for (SimpleSelector test : tests) {
                switch (test.kind()) {
                    // With everything in its brackets: what those read of the siblings is in the answer
                    case NTH, EMPTY -> add(new Test(test, null, false), keys);
                    case IS, WHERE, NOT -> {
                        for (Selector each : test.list().selectors()) collect(each, keys);
                    }
                    default -> { }
                }
            }
            if (i > 0 && selector.combinators().get(i - 1).isSibling()) {
                // The rest is about the sibling, and what is above both of them: all in the answer too
                Selector before = new Selector(compounds.subList(0, i), selector.combinators().subList(0, i - 1));
                boolean next = selector.combinators().get(i - 1) == Selector.Combinator.NEXT_SIBLING;
                add(new Test(null, before, next), keys);
                return;
            }
        }
    }

    private void add(Test test, Set<String> keys) {
        if (!all.add(new Asked(test, keys))) return;
        Numbered each = numbered.computeIfAbsent(test, k -> new Numbered(numbered.size(), k));
        if (keys.isEmpty()) ofAny.add(each);
        for (String key : keys) byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(each);
    }
}
