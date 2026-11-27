package com.crystalgui.application.nav;

import com.crystalgraphics.serialization.CgStateMap;

/**
 * Optional hooks for a page: implemented by the element a route builds, to hear when it is the one shown.
 *
 * <pre>{@code
 * final class OffersView extends UIElement implements Page {
 *     @Override public void shown() { refresh(); }      // on top again, by Back or Forward or a push
 *     @Override public void hidden() { stopPolling(); } // another page covers it; it is kept
 * }
 * }</pre>
 *
 * <ul>
 *   <li>A hidden page is out of the tree: it neither lays out nor runs its frame hooks, and keeps its state (scroll,
 *       typed text) for when it is shown again.</li>
 *   <li>A page discarded by a push past it, or by the history's bound, is dropped and never told again.</li>
 *   <li>Its widgets with an id are kept in the instance's snapshot by themselves; {@code save} is for the rest.</li>
 * </ul>
 */
public interface Page {

    /** It is the page on top. */
    default void shown() {
    }

    /** Another page covers it; it is kept, out of the tree. */
    default void hidden() {
    }

    /**
     * Writes its own state for the instance's snapshot; its widgets with an id are kept without this. Its document's
     * thread.
     */
    default void save(CgStateMap<?> out) {
    }

    /** Takes back what {@link #save} wrote, as the page is built again. */
    default void restore(CgStateMap<?> in) {
    }
}
