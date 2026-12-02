package com.crystalgui.style.invalidation;

import com.crystalgui.style.StyleEngine;

import java.util.Set;

/** The children of one element or shadow root: siblings, whose positions a selector can ask for. */
public interface SiblingGroup {

    /** Marks each of them, and whatever is below, that {@code changes} reaches. The engine calls it as a pass starts. */
    void invalidateSiblings(StyleEngine engine, SiblingChanges changes);

    /**
     * Their parent, its own place, each container above, and those before them that a {@code :has()} starting with
     * {@code +} or {@code ~} can be on: what children coming, going or moving can change reaches from each. The engine
     * calls it as a pass starts, and stops at one in {@code walked}.
     *
     * @param first the first position a child came to or left this round, among the children; {@code last} the last
     */
    void childrenChangedUp(StyleEngine engine, Set<Object> walked, int first, int last);
}
