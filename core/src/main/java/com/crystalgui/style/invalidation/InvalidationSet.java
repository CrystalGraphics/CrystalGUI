package com.crystalgui.style.invalidation;

import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * What one change can reach below the element it is on: every element, or those with one of some types, classes and
 * ids. Immutable. Null means nothing.
 *
 * <p>The idea is Blink's descendant {@code InvalidationSet} ({@code css/invalidation/invalidation_set.h}).</p>
 */
public final class InvalidationSet {

    /** Every element. */
    public static final InvalidationSet EVERYTHING = new InvalidationSet(Collections.emptySet());

    private final Set<String> keys;

    private InvalidationSet(Set<String> keys) {
        this.keys = keys;
    }

    /** Elements with any of {@code keys}; every element, for none. */
    static InvalidationSet of(Set<String> keys) {
        return keys.isEmpty() ? EVERYTHING : new InvalidationSet(keys);
    }

    /** What either reaches. It makes a new set only when neither has all of the other. */
    @Nullable
    public static InvalidationSet join(@Nullable InvalidationSet a, @Nullable InvalidationSet b) {
        if (a == null || a == b) return b;
        if (b == null) return a;
        if (a == EVERYTHING || b == EVERYTHING) return EVERYTHING;
        if (a.keys.containsAll(b.keys)) return a;
        if (b.keys.containsAll(a.keys)) return b;
        Set<String> both = new HashSet<>(a.keys);
        both.addAll(b.keys);
        return new InvalidationSet(both);
    }

    /** Whether it reaches {@code element}, which is somewhere below what changed. */
    public boolean reaches(Styleable element) {
        if (this == EVERYTHING) return true;
        // typeKeys(), not tagName(): a sheet's `text` is written for `crystalgui:text`.
        for (String type : element.typeKeys()) {
            if (keys.contains(type)) return true;
        }
        for (String cls : element.getClasses()) {
            if (keys.contains(cls)) return true;
        }
        return !element.getId().isEmpty() && keys.contains(element.getId());
    }

    @Override
    public String toString() {
        return this == EVERYTHING ? "everything" : keys.toString();
    }
}
