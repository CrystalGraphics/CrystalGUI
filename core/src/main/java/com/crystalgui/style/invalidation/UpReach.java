package com.crystalgui.style.invalidation;

import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * What a change inside a {@code :has()} argument reaches from each container it goes up to: the container itself, when
 * the compound with the {@code :has()} is what the rule chooses, and what the rule reaches below and beside it. By a key
 * of that compound, as only a container with one can match it.
 *
 * <pre>{@code
 * // .board:has(.quest:checked) .title   -- a quest checked anywhere below
 * Target target = up.of(container);   // a .board: the titles below it; anything else: null
 * }</pre>
 */
public final class UpReach {

    /**
     * What is marked from one container.
     *
     * @param itself whether the container is
     * @param reach  what it reaches below and beside it, or null for nothing
     */
    public record Target(boolean itself, @Nullable InvalidationReach reach) {

        @Nullable
        static Target join(@Nullable Target a, @Nullable Target b) {
            if (a == null || a.equals(b)) return b;
            if (b == null) return a;
            InvalidationReach reach = InvalidationReach.join(a.reach, b.reach);
            boolean itself = a.itself || b.itself;
            if (itself == a.itself && reach == a.reach) return a;
            if (itself == b.itself && reach == b.reach) return b;
            return new Target(itself, reach);
        }
    }

    private final Map<String, Target> from = new HashMap<>();
    /** From any container, for a compound that has no key. */
    @Nullable
    private Target fromAny;

    void add(Set<String> keys, Target target) {
        if (keys.isEmpty()) fromAny = Target.join(fromAny, target);
        for (String key : keys) from.merge(key, target, Target::join);
    }

    void addAll(UpReach other) {
        if (other.fromAny != null) fromAny = Target.join(fromAny, other.fromAny);
        other.from.forEach((key, target) -> from.merge(key, target, Target::join));
    }

    /** What is marked from {@code container}, or null for nothing. */
    @Nullable
    public Target of(Styleable container) {
        Target out = fromAny;
        if (from.isEmpty()) return out;
        for (String type : container.typeKeys()) out = Target.join(out, from.get(type));
        for (String cls : container.getClasses()) out = Target.join(out, from.get(cls));
        return container.getId().isEmpty() ? out : Target.join(out, from.get(container.getId()));
    }
}
