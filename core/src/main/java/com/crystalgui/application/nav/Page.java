package com.crystalgui.application.nav;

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
 * </ul>
 */
public interface Page {

    /** It is the page on top. */
    default void shown() {
    }

    /** Another page covers it; it is kept, out of the tree. */
    default void hidden() {
    }
}
