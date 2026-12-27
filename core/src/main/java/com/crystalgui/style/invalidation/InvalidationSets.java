package com.crystalgui.style.invalidation;

import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.selector.HasReach;
import com.crystalgui.style.selector.Nth;
import com.crystalgui.style.selector.ScopeRule;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.Selector.Combinator;
import com.crystalgui.style.selector.SelectorList;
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
 * What each class, id, attribute, state and position in a sheet's selectors can reach from the element it changes on. <b>Anything
 * it misses keeps an old style.</b> The element itself and its exposed parts are always matched again, so they are not
 * in here.
 *
 * <pre>{@code
 * InvalidationSets sets = new InvalidationSets();
 * sets.add(Selector.parse(".quick-pick:hover .key"), null);
 * sets.ofState(PseudoClasses.HOVER, quickPick);   // below it, what has the class key
 * sets.ofState(PseudoClasses.HOVER, panel);       // null: it is no quick-pick, so nothing below it is even walked
 * }</pre>
 *
 * <ul>
 *   <li><b>A test in a {@code :has()}</b> goes up instead: see {@link UpReaches}.</li>
 *   <li><b>A state is kept with a key of the compound it is in.</b> With one set for the whole sheet, a hover anywhere
 *       matched every label in the window again, up to 13.5 ms in a frame.</li>
 *   <li><b>What is in brackets counts too.</b> In {@code .a:is(.b .c)}, {@code .b} is above what is chosen, and
 *       {@code .c} is on it. {@code :not()} is the same: its answer changes when what is in it does.</li>
 *   <li><b>Below and beside are told apart</b>, and combine: {@code .a + .b .c} reaches below the next sibling, and
 *       {@code .a .b + .c} only below, as the sibling is below too. In {@code :nth-child(2 of .a)}, {@code .a} moves
 *       every sibling's position.</li>
 *   <li><b>Parts, what is slotted and what is in a host's own tree</b> are marked whenever the element a rule gets to
 *       them through is: the host, the slot, and, for a rule that names {@code :host(...)}, the host again
 *       ({@link #belowHosts}). So a rule's reach ends at that element.</li>
 *   <li><b>What an {@code @scope}'s brackets read</b> is about an element or one above it, so it reaches that element's
 *       place and everything below.</li>
 *   <li><b>A position, and a sibling combinator, also change when children come, go or move</b>:
 *       {@link #reachesMoved} and {@link #belowMoved}.</li>
 * </ul>
 *
 * <p>The design is Blink's {@code RuleInvalidationData}, and the visitor that fills it
 * ({@code css/invalidation/rule_invalidation_data_visitor.cc}).</p>
 */
public final class InvalidationSets {

    /** The way from an element whose answer changed to the one a selector chooses: along its siblings, then down. */
    private record Path(int span, boolean below) {

        private static final Path SAME = new Path(0, false);
        private static final Path BELOW = new Path(0, true);
        private static final Path ALL_SIBLINGS = new Path(InvalidationReach.ALL, false);

        static Path across(Combinator combinator) {
            return switch (combinator) {
                case CHILD, DESCENDANT -> BELOW;
                case NEXT_SIBLING -> new Path(1, false);
                case SUBSEQUENT_SIBLING -> new Path(InvalidationReach.ALL_AFTER, false);
            };
        }

        /** This way, and {@code next} from wherever it ends. Once below something, its siblings are below that too. */
        Path then(Path next) {
            if (below) return this;
            int most = Math.max(span, next.span);
            return new Path(most >= InvalidationReach.ALL_AFTER ? most : span + next.span, next.below);
        }

        /** What it reaches, if it ends at {@code chosen}; null when it goes nowhere. */
        @Nullable
        InvalidationReach to(InvalidationSet chosen) {
            if (span == 0) return below ? new InvalidationReach(chosen, null, null, 0) : null;
            return new InvalidationReach(null, below ? null : chosen, below ? chosen : null, span);
        }
    }

    /** What a change reaches, by a key of the element it is on. */
    private static final class ByKey {
        private final Map<String, InvalidationReach> from = new HashMap<>();
        /** From any element, for a compound that has no key. */
        @Nullable
        private InvalidationReach fromAny;

        void add(Set<String> keys, @Nullable InvalidationReach reach) {
            if (reach == null) return;
            if (keys.isEmpty()) fromAny = InvalidationReach.join(fromAny, reach);
            for (String key : keys) from.merge(key, reach, InvalidationReach::join);
        }

        @Nullable
        InvalidationReach of(Styleable changed) {
            InvalidationReach out = fromAny;
            for (String type : changed.typeKeys()) out = InvalidationReach.join(out, from.get(type));
            for (String cls : changed.getClasses()) out = InvalidationReach.join(out, from.get(cls));
            return changed.getId().isEmpty() ? out : InvalidationReach.join(out, from.get(changed.getId()));
        }

        void clear() {
            from.clear();
            fromAny = null;
        }
    }

    /** What children coming, going or moving can reach, for the children it gives new positions. */
    private static final class Moved {
        /** Which of those children. */
        @Nullable
        private InvalidationSet children;
        /** What is below each, by its own keys. */
        private final ByKey below = new ByKey();

        void add(Set<String> keys, Path path, InvalidationSet chosen) {
            if (!path.below()) {
                children = InvalidationSet.join(children, chosen);
            } else {
                // After a sibling, it is below a child that need not have this compound's keys
                below.add(path.span() == 0 ? keys : Collections.emptySet(),
                        new InvalidationReach(chosen, null, null, 0));
            }
        }

        void clear() {
            children = null;
            below.clear();
        }
    }

    private final Map<String, InvalidationReach> classes = new HashMap<>();
    private final Map<String, InvalidationReach> ids = new HashMap<>();
    private final Map<PseudoClasses, ByKey> states = new EnumMap<>(PseudoClasses.class);
    /** Only what any built-in state reaches among siblings, for a change that does not say which state it is. */
    private final ByKey besideStates = new ByKey();
    private final Map<String, ByKey> customStates = new HashMap<>();
    private final ByKey empty = new ByKey();
    private boolean readsEmpty;
    private final Map<String, ByKey> attributes = new HashMap<>();
    /** For the children whose position from the start, or siblings before them, may be new; and from the end. */
    private final Moved fromStart = new Moved();
    private final Moved fromEnd = new Moved();
    /** For those where children moved, and {@link #nextSpan} of those after them: {@code +} reads no further. */
    private final Moved next = new Moved();
    private int nextSpan;
    private boolean readsSiblings;
    private boolean readsHost;
    private boolean readsSlotted;
    /** What a rule with {@code :host(...)} above it chooses. */
    @Nullable
    private InvalidationSet belowHosts;
    /** What a change inside a {@code :has()} reaches, from the containers it goes up to. */
    private final UpReaches up = new UpReaches();

    /** Adds what the tests in {@code selector}, and in the {@code @scope}s it is in, can reach. */
    public void add(Selector selector, @Nullable ScopeRule scope) {
        // What follows ::part() is about the part alone, which is matched again whenever it changes.
        InvalidationSet chosen = InvalidationSet.of(keysOf(selector, scope));
        collect(selector, Collections.emptySet(), Path.SAME, chosen);
        if (selector.pseudoElement() != null && selector.pseudoElement().kind() == SimpleSelector.Kind.SLOTTED) {
            readsSlotted = true;
            collectOwn(selector.pseudoElement().list());
        }
        for (ScopeRule at = scope; at != null; at = at.outer()) {
            collectBoundary(at.start(), chosen);
            collectBoundary(at.limits(), chosen);
        }
    }

    /** Keys of the element {@code selector} ends at: the one it chooses, or a part's host, or a slot. */
    private static Set<String> keysOf(Selector selector, @Nullable ScopeRule scope) {
        List<SimpleSelector> tests = selector.subject().simple();
        Set<String> keys = CompoundSelector.keysOf(tests);
        if (!keys.isEmpty()) return keys;
        SimpleSelector pseudo = selector.pseudoElement();
        if (pseudo != null && pseudo.kind() == SimpleSelector.Kind.SLOTTED) return Collections.singleton("slot");
        // A rule for :scope itself is for whatever can start the scope
        if (scope == null || scope.start() == null) return keys;
        for (SimpleSelector test : tests) {
            if (test.kind() != SimpleSelector.Kind.SCOPE) continue;
            Set<String> starts = new HashSet<>();
            for (Selector each : scope.start().selectors()) {
                Set<String> any = CompoundSelector.keysOf(each.subject().simple());
                if (any.isEmpty()) return keys;
                starts.addAll(any);
            }
            return starts;
        }
        return keys;
    }

    /** Records lists that are about an element the rule gets to its own through: each one's reach ends there. */
    private void collectOwn(SelectorList list) {
        for (Selector each : list.selectors()) {
            collect(each, Collections.emptySet(), Path.SAME,
                    InvalidationSet.of(CompoundSelector.keysOf(each.subject().simple())));
        }
    }

    /** Records where a scope starts or ends: at the chosen element, or anywhere above it. */
    private void collectBoundary(@Nullable SelectorList list, InvalidationSet chosen) {
        if (list == null) return;
        for (Selector each : list.selectors()) {
            collect(each, Collections.emptySet(), Path.SAME, chosen);
            collect(each, Collections.emptySet(), Path.BELOW, chosen);
        }
    }

    public void clear() {
        classes.clear();
        ids.clear();
        states.clear();
        besideStates.clear();
        customStates.clear();
        attributes.clear();
        empty.clear();
        readsEmpty = false;
        fromStart.clear();
        fromEnd.clear();
        next.clear();
        nextSpan = 0;
        readsSiblings = false;
        readsHost = false;
        readsSlotted = false;
        belowHosts = null;
        up.clear();
    }

    /** What changes inside {@code :has()} arguments reach; {@link UpReaches#isEmpty} when there are none. */
    public UpReaches up() {
        return up;
    }

    /** What an element gaining or losing {@code cls} reaches, or null for nothing. */
    @Nullable
    public InvalidationReach ofClass(String cls) {
        return classes.get(cls);
    }

    /** As {@link #ofClass}, for an id. */
    @Nullable
    public InvalidationReach ofId(String id) {
        return ids.get(id);
    }

    /** What {@code state} changing on {@code changed} reaches, or null for nothing. */
    @Nullable
    public InvalidationReach ofState(PseudoClasses state, Styleable changed) {
        ByKey reach = states.get(state);
        return reach == null ? null : reach.of(changed);
    }

    /** What any built-in state changing on {@code changed} reaches among its siblings, and not below it. */
    @Nullable
    public InvalidationReach besideState(Styleable changed) {
        return besideStates.of(changed);
    }

    /** As {@link #ofState}, for a state of the element's own. */
    @Nullable
    public InvalidationReach ofCustomState(String state, Styleable changed) {
        ByKey reach = customStates.get(state);
        return reach == null ? null : reach.of(changed);
    }

    /** As {@link #ofState}, for {@code :empty}. Only a sheet that {@link #readsEmpty} has any. */
    @Nullable
    public InvalidationReach ofEmpty(Styleable changed) {
        return empty.of(changed);
    }

    /** Whether a rule asks for attribute {@code name}. */
    public boolean readsAttribute(String name) {
        return attributes.containsKey(name);
    }

    /**
     * What attribute {@code name} changing on {@code changed} reaches, or null for nothing. One inside a {@code :has()} is
     * in {@link UpReaches#any()} alone.
     */
    @Nullable
    public InvalidationReach ofAttribute(String name, Styleable changed) {
        ByKey reach = attributes.get(name);
        return reach == null ? null : reach.of(changed);
    }

    /** Whether any selector has {@code :empty}. */
    public boolean readsEmpty() {
        return readsEmpty;
    }

    /** Whether any selector has {@code :host}. */
    public boolean readsHost() {
        return readsHost;
    }

    /** Whether any selector has {@code ::slotted()}. */
    public boolean readsSlotted() {
        return readsSlotted;
    }

    /** What a change to a host can reach in its own shadow tree, through {@code :host(...)}; null for nothing. */
    @Nullable
    public InvalidationSet belowHosts() {
        return belowHosts;
    }

    /** Whether any selector has a position or a sibling combinator, so that children's order matters. */
    public boolean readsSiblings() {
        return readsSiblings;
    }

    /**
     * Whether children having moved can change what {@code child} matches.
     *
     * @param start whether it is not one of those before all that moved
     * @param past  how far it is past all that moved, from 0; negative when it is not
     */
    public boolean reachesMoved(Styleable child, boolean start, long past) {
        return start && reaches(fromStart, child) || past < 0 && reaches(fromEnd, child)
                || start && past < nextSpan && reaches(next, child);
    }

    private static boolean reaches(Moved moved, Styleable child) {
        return moved.children != null && moved.children.reaches(child);
    }

    /** As {@link #reachesMoved}, for what is below {@code child}; null for nothing. */
    @Nullable
    public InvalidationSet belowMoved(Styleable child, boolean start, long past) {
        InvalidationReach out = start ? fromStart.below.of(child) : null;
        if (past < 0) out = InvalidationReach.join(out, fromEnd.below.of(child));
        if (start && past < nextSpan) out = InvalidationReach.join(out, next.below.of(child));
        return out == null ? null : out.below();
    }

    /**
     * Records each test in {@code selector}, and in its brackets.
     *
     * @param outer keys the element it is about has anyway: those of the compound whose brackets it is in
     * @param path  the way from that element to the chosen one
     */
    private void collect(Selector selector, Set<String> outer, Path path, InvalidationSet chosen) {
        List<CompoundSelector> compounds = selector.compounds();
        Path here = path;
        for (int i = compounds.size() - 1; i >= 0; i--) {
            List<SimpleSelector> tests = compounds.get(i).simple();
            Set<String> keys = CompoundSelector.keysOf(tests);
            if (keys.isEmpty() && i == compounds.size() - 1) keys = outer;
            for (SimpleSelector test : tests) collect(test, keys, here, chosen);
            if (i == 0) break;
            Combinator combinator = selector.combinators().get(i - 1);
            if (combinator == Combinator.NEXT_SIBLING && here.span() < InvalidationReach.ALL_AFTER) {
                readsSiblings = true;
                next.add(keys, here, chosen);
                nextSpan = Math.max(nextSpan, 1 + here.span());
            } else if (combinator.isSibling()) {
                // Whether there is such a sibling depends only on what is before
                moved(Nth.Side.START, keys, here, chosen);
            }
            here = Path.across(combinator).then(here);
        }
    }

    private void collect(SimpleSelector test, Set<String> keys, Path path, InvalidationSet chosen) {
        InvalidationReach reach = path.to(chosen);
        switch (test.kind()) {
            case CLASS -> {
                if (reach != null) classes.merge(test.name(), reach, InvalidationReach::join);
            }
            case ID -> {
                if (reach != null) ids.merge(test.name(), reach, InvalidationReach::join);
            }
            case PSEUDO_CLASS -> {
                if (reach != null) {
                    states.computeIfAbsent(test.pseudoClass(), k -> new ByKey()).add(keys, reach);
                    if (reach.span() > 0) besideStates.add(keys, reach);
                }
            }
            case STATE -> {
                if (reach != null) customStates.computeIfAbsent(test.name(), k -> new ByKey()).add(keys, reach);
            }
            case ATTRIBUTE -> attributes.computeIfAbsent(test.name(), k -> new ByKey()).add(keys, reach);
            case LANG -> attributes.computeIfAbsent("lang", k -> new ByKey()).add(keys, reach);
            case EMPTY -> {
                readsEmpty = true;
                empty.add(keys, reach);
            }
            case IS, WHERE, NOT -> {
                for (Selector each : test.list().selectors()) collect(each, keys, path, chosen);
            }
            case HOST -> {
                readsHost = true;
                if (test.list() != null) {
                    if (path.below()) belowHosts = InvalidationSet.join(belowHosts, chosen);
                    collectOwn(test.list());
                }
            }
            case HAS -> {
                UpReach.Target target = new UpReach.Target(path.span() == 0 && !path.below(), reach);
                up.any = UpReaches.in(up.any);
                up.any.add(keys, target);
                for (Selector each : test.list().selectors()) collectUp(each, keys, target, false);
            }
            case NTH -> {
                moved(test.nth().side(), keys, path, chosen);
                if (test.nth().of() != null) {
                    // A sibling that counts has none of this compound's keys, and any of them can move all the others
                    for (Selector each : test.nth().of().selectors()) {
                        collect(each, Collections.emptySet(), Path.ALL_SIBLINGS.then(path), chosen);
                    }
                }
            }
            default -> { }
        }
    }

    /**
     * Records each test in a {@code :has()} entry under its feature: a change to it goes up to the containers.
     *
     * @param keys   those of the compound with the {@code :has()}, which a container has one of
     * @param nested whether it is in another's brackets, where a compound before the last can be above the container
     */
    private void collectUp(Selector entry, Set<String> keys, UpReach.Target target, boolean nested) {
        List<CompoundSelector> compounds = entry.compounds();
        // The container is a sibling before only when the entry starts with + or ~ (or its distance is 0), and no
        // further back than that. In brackets, a selector has no anchor to start from.
        if (!nested) up.siblings = Math.max(up.siblings, HasReach.of(entry).distance());
        for (int i = 0; i < compounds.size(); i++) {
            boolean mayBeAbove = nested && i < compounds.size() - 1;
            for (SimpleSelector test : compounds.get(i).simple()) {
                // From above, a change can reach any container below it
                if (mayBeAbove) collect(test, Collections.emptySet(), Path.BELOW, InvalidationSet.EVERYTHING);
                switch (test.kind()) {
                    case CLASS -> into(up.classes, test.name(), keys, target);
                    case ATTRIBUTE -> attributes.computeIfAbsent(test.name(), k -> new ByKey());
                    case LANG -> attributes.computeIfAbsent("lang", k -> new ByKey());
                    case PSEUDO_CLASS -> into(up.states, test.pseudoClass(), keys, target);
                    case STATE -> into(up.customStates, test.name(), keys, target);
                    case EMPTY -> {
                        readsEmpty = true;
                        up.empty = UpReaches.in(up.empty);
                        up.empty.add(keys, target);
                    }
                    case IS, WHERE, NOT -> {
                        for (Selector each : test.list().selectors()) collectUp(each, keys, target, true);
                    }
                    // A position is moved by children coming and going, which go up anyway
                    case NTH -> {
                        if (test.nth().of() != null) {
                            for (Selector each : test.nth().of().selectors()) collectUp(each, keys, target, true);
                        }
                    }
                    default -> { }
                }
            }
        }
    }

    private static <K> void into(Map<K, UpReach> by, K feature, Set<String> keys, UpReach.Target target) {
        by.computeIfAbsent(feature, k -> new UpReach()).add(keys, target);
    }

    private void moved(Nth.Side side, Set<String> keys, Path path, InvalidationSet chosen) {
        readsSiblings = true;
        // A path along siblings can end at a child that did not move. Whatever it crosses, a combinator or an 'of', is
        // recorded too, with the rest of the path, for the side that child is on.
        if (side != Nth.Side.END) fromStart.add(keys, path, chosen);
        if (side != Nth.Side.START) fromEnd.add(keys, path, chosen);
    }
}
