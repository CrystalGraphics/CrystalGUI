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
 * above it: positions, {@code :empty}, {@code :lang()}, {@code :has()} and the siblings before it, and those of what its slots and hosts are asked. A
 * test with {@code :scope} in it has an answer for each scope the element can be in. Two elements that agree on all of those and on
 * {@link #answers} match the same selectors, so they can share one match.
 *
 * <pre>{@code
 * SharingTests tests = new SharingTests();
 * tests.add(Selector.parse(".row:nth-child(odd)"), null);
 * tests.answers(matcher, firstRow).equals(tests.answers(matcher, thirdRow));   // true
 * tests.answers(matcher, panel);                                               // null: it is no .row, so none is asked
 * }</pre>
 *
 * <p><b>A new kind of test that reads anything else has to be added here</b>, or elements take each other's styles.</p>
 */
public final class SharingTests {

    /**
     * {@code simple} on the element, or whether a sibling before it matches {@code before}.
     *
     * @param inShadow for a {@code :has()} that can be about a host: whether it finds something in the host's own tree
     */
    private record Test(@Nullable SimpleSelector simple, @Nullable Selector before, boolean next, boolean inShadow) {

        boolean passes(SelectorMatcher matcher, Styleable element) {
            if (inShadow) return matcher.hasInShadow(simple, element);
            return simple != null ? matcher.passes(simple, element) : matcher.follows(before, next, element);
        }
    }

    /** A test, and the keys an element needs one of to be asked; none for any element. */
    private record Asked(Test test, Set<String> keys) {
    }

    private record Numbered(int number, Test test, boolean scoped) {
    }

    private final Set<Asked> all = new LinkedHashSet<>();
    private int states;
    private final Map<Test, Numbered> numbered = new HashMap<>();
    private final Map<String, List<Numbered>> byKey = new HashMap<>();
    private final List<Numbered> ofAny = new ArrayList<>();

    /** Adds what {@code selector} and the {@code @scope}s it is in ask. */
    public void add(Selector selector, @Nullable ScopeRule scope) {
        collect(selector, Collections.emptySet());
        if (selector.pseudoElement() != null) collect(selector.pseudoElement().list());
        // A state after ::part() is the part's own
        for (SimpleSelector after : selector.subject().after()) state(after);
        for (ScopeRule at = scope; at != null; at = at.outer()) {
            collect(at.start());
            collect(at.limits());
        }
    }

    /** Adds a list that is about another element than the one it is written for, whose keys say nothing of it. */
    private void collect(@Nullable SelectorList list) {
        if (list == null) return;
        for (Selector each : list.selectors()) collect(each, Collections.emptySet());
    }

    public void addAll(SharingTests other) {
        states |= other.states;
        for (Asked each : other.all) add(each.test(), each.keys());
    }

    /** A bit for each built-in state some selector names, by ordinal: no other state can part two elements. */
    public int states() {
        return states;
    }

    private void state(SimpleSelector test) {
        if (test.kind() == SimpleSelector.Kind.PSEUDO_CLASS) states |= 1 << test.pseudoClass().ordinal();
        else if (test.list() != null) collect(test.list());
    }

    public void clear() {
        states = 0;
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
    private BitSet ask(@Nullable List<Numbered> tests, SelectorMatcher matcher, Styleable element,
                       @Nullable BitSet passed) {
        if (tests == null) return passed;
        for (int i = 0; i < tests.size(); i++) {
            Numbered each = tests.get(i);
            if (each.scoped()) {
                passed = askInEveryScope(each, matcher, element, passed);
            } else if (each.test().passes(matcher, element)) {
                passed = set(passed, each.number());
            }
        }
        return passed;
    }

    /** One answer for no scope at all, then one for each element up from this one, numbered from the top. */
    @Nullable
    private BitSet askInEveryScope(Numbered each, SelectorMatcher matcher, Styleable element, @Nullable BitSet passed) {
        List<SelectorMatcher.Root> up = matcher.rootsFrom(element, false);
        for (int i = 0; i <= up.size(); i++) {
            SelectorMatcher.Root had = matcher.setScope(i == 0 ? SelectorMatcher.Root.NONE : up.get(up.size() - i));
            if (each.test().passes(matcher, element)) passed = set(passed, each.number() + i * numbered.size());
            matcher.setScope(had);
        }
        return passed;
    }

    private static BitSet set(@Nullable BitSet passed, int bit) {
        BitSet out = passed == null ? new BitSet() : passed;
        out.set(bit);
        return out;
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
                    case NTH, EMPTY, ATTRIBUTE, LANG -> add(new Test(test, null, false, false), keys);
                    // What is below the element, or after it
                    case HAS -> {
                        add(new Test(test, null, false, false), keys);
                        if (compounds.get(i).canBeHost()) add(new Test(test, null, false, true), keys);
                    }
                    case IS, WHERE, NOT -> {
                        for (Selector each : test.list().selectors()) collect(each, keys);
                    }
                    case HOST -> collect(test.list());
                    case PSEUDO_CLASS -> state(test);
                    default -> { }
                }
            }
            if (i > 0 && selector.combinators().get(i - 1).isSibling()) {
                // The rest is about the sibling, and what is above both of them: all in the answer too
                Selector before = new Selector(compounds.subList(0, i), selector.combinators().subList(0, i - 1));
                boolean next = selector.combinators().get(i - 1) == Selector.Combinator.NEXT_SIBLING;
                add(new Test(null, before, next, false), keys);
                return;
            }
        }
    }

    private void add(Test test, Set<String> keys) {
        if (!all.add(new Asked(test, keys))) return;
        Numbered each = numbered.computeIfAbsent(test, k -> new Numbered(numbered.size(), k,
                k.simple() != null ? k.simple().namesScope() : k.before().namesScope()));
        if (keys.isEmpty()) ofAny.add(each);
        for (String key : keys) byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(each);
    }
}
