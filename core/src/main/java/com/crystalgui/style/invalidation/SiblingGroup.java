package com.crystalgui.style.invalidation;

import com.crystalgui.style.StyleEngine;

/** The children of one element or shadow root: siblings, whose positions a selector can ask for. */
public interface SiblingGroup {

    /** Marks each of them, and whatever is below, that {@code changes} reaches. The engine calls it as a pass starts. */
    void invalidateSiblings(StyleEngine engine, SiblingChanges changes);
}
