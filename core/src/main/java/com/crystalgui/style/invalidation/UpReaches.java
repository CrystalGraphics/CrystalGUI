package com.crystalgui.style.invalidation;

import com.crystalgui.style.PseudoClasses;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * What changes inside {@code :has()} arguments reach, by the feature that changed: a class, state, custom state, or
 * {@code :empty}. {@link #any} is for a change that doesn't say what it was, such as an id, and for children coming,
 * going or moving. A change goes up from the element it is on (see {@link UpReach}), and also back along siblings as far as
 * {@link #siblings}.
 *
 * <pre>{@code
 * UpReach up = reaches.ofClass("checked");   // null when no :has() reads it: nothing is walked
 * }</pre>
 */
public final class UpReaches {

    final Map<String, UpReach> classes = new HashMap<>();
    final Map<PseudoClasses, UpReach> states = new EnumMap<>(PseudoClasses.class);
    final Map<String, UpReach> customStates = new HashMap<>();
    @Nullable
    UpReach empty;
    @Nullable
    UpReach any;
    int siblings;

    /** Whether there is no {@code :has()} at all. */
    public boolean isEmpty() {
        return any == null;
    }

    /**
     * How many siblings before an element, or before one above it, can be a container: 0 when no entry starts with
     * {@code +} or {@code ~}, the most {@code +}s one starts with, or {@code Integer.MAX_VALUE} for {@code ~}.
     */
    public int siblings() {
        return siblings;
    }

    @Nullable
    public UpReach ofClass(String cls) {
        return classes.get(cls);
    }

    @Nullable
    public UpReach ofState(PseudoClasses state) {
        return states.get(state);
    }

    @Nullable
    public UpReach ofCustomState(String state) {
        return customStates.get(state);
    }

    @Nullable
    public UpReach ofEmpty() {
        return empty;
    }

    /** What any {@code :has()} reaches. */
    @Nullable
    public UpReach any() {
        return any;
    }

    /** Joins {@code other} into this. */
    public void addAll(UpReaches other) {
        join(classes, other.classes);
        join(states, other.states);
        join(customStates, other.customStates);
        empty = joined(empty, other.empty);
        any = joined(any, other.any);
        siblings = Math.max(siblings, other.siblings);
    }

    void clear() {
        classes.clear();
        states.clear();
        customStates.clear();
        empty = null;
        any = null;
        siblings = 0;
    }

    private static <K> void join(Map<K, UpReach> into, Map<K, UpReach> from) {
        from.forEach((key, reach) -> into.computeIfAbsent(key, k -> new UpReach()).addAll(reach));
    }

    @Nullable
    private static UpReach joined(@Nullable UpReach into, @Nullable UpReach from) {
        if (from == null) return into;
        UpReach out = into == null ? new UpReach() : into;
        out.addAll(from);
        return out;
    }

    static UpReach in(@Nullable UpReach reach) {
        return reach == null ? new UpReach() : reach;
    }
}
