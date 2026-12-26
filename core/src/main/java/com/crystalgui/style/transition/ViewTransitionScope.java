package com.crystalgui.style.transition;

/**
 * {@code view-transition-scope}: whether an element has view transitions of its own.
 *
 * <pre>{@code
 * .panel { view-transition-scope: all; }
 * panel.startViewTransition(() -> list.insertAt(0, row));    // only what is inside the panel animates
 * }</pre>
 */
public enum ViewTransitionScope {
    /** The element is part of its document's transition. */
    NONE,
    /** Its contents are a scope: an element transition on it animates them, and the document's does not. */
    ALL
}
