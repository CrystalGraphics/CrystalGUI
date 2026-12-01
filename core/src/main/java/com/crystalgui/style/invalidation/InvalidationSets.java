package com.crystalgui.style.invalidation;

import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SimpleSelector;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What each class and state in a sheet's selectors can reach below the element it changes on. <b>Anything it misses
 * keeps an old style.</b> The element itself and its exposed parts are always matched again, so they are not in here.
 *
 * <pre>{@code
 * InvalidationSets sets = new InvalidationSets();
 * sets.add(Selector.parse(".quick-pick:hover .key"));
 * sets.below(PseudoClasses.HOVER, quickPick);     // what has the class key
 * sets.below(PseudoClasses.HOVER, panel);         // null: it is no quick-pick, so nothing below it is even walked
 * }</pre>
 *
 * <ul>
 *   <li><b>A state is kept with a key of the compound it is in.</b> With one set for the whole sheet, a hover anywhere
 *       matched every label in the window again, up to 13.5 ms in a frame.</li>
 *   <li><b>What is in brackets counts too.</b> In {@code .a:is(.b .c)}, {@code .b} is above what is chosen, and
 *       {@code .c} is on it. {@code :not()} is the same: its answer changes when what is in it does.</li>
 *   <li><b>One key narrows as well as all of them</b>, as an element has every one its compound names. An id is chosen
 *       over a class, and a class over a type.</li>
 * </ul>
 *
 * <p>The design is Blink's {@code RuleInvalidationData}, and the visitor that fills it
 * ({@code css/invalidation/rule_invalidation_data_visitor.cc}).</p>
 */
public final class InvalidationSets {

    private static final List<SimpleSelector.Kind> KEYS =
            List.of(SimpleSelector.Kind.ID, SimpleSelector.Kind.CLASS, SimpleSelector.Kind.TYPE);

    /** What a state reaches, by a key of the element it is on. */
    private static final class Reach {
        private final Map<String, InvalidationSet> from = new HashMap<>();
        /** From any element, for a compound that has no key. */
        @Nullable
        private InvalidationSet fromAny;

        void add(Set<String> keys, InvalidationSet below) {
            if (keys.isEmpty()) fromAny = InvalidationSet.join(fromAny, below);
            for (String key : keys) from.merge(key, below, InvalidationSet::join);
        }

        @Nullable
        InvalidationSet below(Styleable changed) {
            InvalidationSet out = fromAny;
            for (String type : changed.typeKeys()) out = InvalidationSet.join(out, from.get(type));
            for (String cls : changed.getClasses()) out = InvalidationSet.join(out, from.get(cls));
            return changed.getId().isEmpty() ? out : InvalidationSet.join(out, from.get(changed.getId()));
        }
    }

    private final Map<String, InvalidationSet> classes = new HashMap<>();
    private final Map<PseudoClasses, Reach> states = new EnumMap<>(PseudoClasses.class);
    private final Map<String, Reach> customStates = new HashMap<>();

    /** Adds what {@code selector}'s classes and states can reach. */
    public void add(Selector selector) {
        List<CompoundSelector> compounds = selector.compounds();
        InvalidationSet chosen = InvalidationSet.of(keysOf(selector.subject().simple()));
        for (int i = 0; i < compounds.size(); i++) {
            // What follows ::part() is about the part alone, which is matched again whenever it changes.
            collect(compounds.get(i).simple(), Collections.emptySet(), i < compounds.size() - 1, chosen);
        }
    }

    public void clear() {
        classes.clear();
        states.clear();
        customStates.clear();
    }

    /** What an element gaining or losing {@code cls} reaches below it, or null for nothing. */
    @Nullable
    public InvalidationSet belowClass(String cls) {
        return classes.get(cls);
    }

    /** What {@code state} changing on {@code changed} reaches below it, or null for nothing. */
    @Nullable
    public InvalidationSet belowState(PseudoClasses state, Styleable changed) {
        Reach reach = states.get(state);
        return reach == null ? null : reach.below(changed);
    }

    /** As {@link #belowState}, for a state of the element's own. */
    @Nullable
    public InvalidationSet belowCustomState(String state, Styleable changed) {
        Reach reach = customStates.get(state);
        return reach == null ? null : reach.below(changed);
    }

    /**
     * Records each class and state in {@code tests}, which are all for one element.
     *
     * @param outer keys that element has anyway: those of the compound whose brackets these tests are in
     * @param above whether that element is above the one the selector chooses, not that one itself
     */
    private void collect(List<SimpleSelector> tests, Set<String> outer, boolean above, InvalidationSet chosen) {
        Set<String> own = keysOf(tests);
        Set<String> keys = own.isEmpty() ? outer : own;
        for (SimpleSelector test : tests) {
            switch (test.kind()) {
                case CLASS -> {
                    if (above) classes.merge(test.name(), chosen, InvalidationSet::join);
                }
                case PSEUDO_CLASS -> {
                    if (above) states.computeIfAbsent(test.pseudoClass(), k -> new Reach()).add(keys, chosen);
                }
                case STATE -> {
                    if (above) customStates.computeIfAbsent(test.name(), k -> new Reach()).add(keys, chosen);
                }
                case IS, WHERE, NOT -> {
                    for (Selector each : test.list().selectors()) {
                        List<CompoundSelector> inside = each.compounds();
                        for (int i = 0; i < inside.size() - 1; i++) {
                            collect(inside.get(i).simple(), Collections.emptySet(), true, chosen);
                        }
                        collect(each.subject().simple(), keys, above, chosen);
                    }
                }
                default -> { }
            }
        }
    }

    /** Keys that every element passing {@code tests} has at least one of; none when it could be any element. */
    private static Set<String> keysOf(List<SimpleSelector> tests) {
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
}
