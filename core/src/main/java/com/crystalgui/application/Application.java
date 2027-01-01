package com.crystalgui.application;

import javax.annotation.Nullable;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.dom.UIElement;

/**
 * One running application that owns more than its page: what a kind's {@code launch} factory answers. Optional; a kind
 * with one page says {@code content(app -> view)} and has none.
 *
 * <pre>{@code
 * final class Planner implements Application {
 *     private final PlannerView view = new PlannerView();
 *
 *     Planner(AppContext app) {
 *         view.load(app.storage());
 *     }
 *
 *     @Override public UIElement content() { return view; }             // the host puts it in its main window
 *     @Override public boolean open(Resource file) { return view.show(file); }
 *     @Override public void dispose() { view.save(); }
 * }
 * }</pre>
 *
 * <p>The host opens its main window from {@link #content()}, activates it, and quits the application when that window
 * goes: {@link #dispose()} runs and the registry takes it off the running list. An application never opens its own
 * main window; further windows are {@code AppWindows.of(app).open(...)}.</p>
 *
 * <ul>
 *   <li>{@link #dispose()} must be idempotent: a host shutting down reaches it again.</li>
 *   <li>It runs on the application's own thread; release GPU resources on {@code CgHostThread.RENDER}.</li>
 *   <li>With no {@link #content()} it has no main window, and runs until it disposes itself.</li>
 * </ul>
 */
public interface Application extends Disposable {

    /** What the host shows in its main window, built on the application's own thread; null for none. */
    @Nullable
    default UIElement content() {
        return null;
    }

    /**
     * Whether this instance is the one for {@code resource}: asked of a
     * {@link ApplicationKind#isWindowPerResource window-per-resource} kind before another is launched.
     */
    default boolean claims(Resource resource) {
        return false;
    }

    /**
     * Opens {@code resource} in this instance: what "open with" resolves to, and what a second open of a
     * single-instance kind does with its argument.
     *
     * @return whether this application took it; false means "not mine"
     */
    default boolean open(Resource resource) {
        return false;
    }

    /**
     * The user closed its window, and not along with others: told before {@link #dispose}, on the same thread. What it
     * would otherwise bring back next time, it should not. Quitting the program doesn't say it, and closing all
     * windows says {@link #dismissedWithOthers}.
     */
    default void dismissed() {
    }

    /**
     * The user closed its window along with its others, as <em>Close all windows</em> does: told before
     * {@link #dispose}, on the same thread. None of them should come back next time.
     */
    default void dismissedWithOthers() {
    }

    /** Its host showed it again after it was hidden. */
    default void shown() {
    }

    /** Its window came to the front: a press in it, the taskbar, the switcher. Not called for a screen or the HUD. */
    default void activated() {
    }

    /** Its host hid it: minimised, or its screen closed while it is kept. */
    default void hidden() {
    }

    /**
     * Its own state back to where a fresh instance starts: told after its navigator went back to its start, when a
     * screen was hidden past the idle time or {@code AppContext.reset()} was called. Its document's thread.
     */
    default void reset() {
    }

    /**
     * Writes what it needs back when it is built again, after an eviction or a restart; its navigator's pages are
     * written on their own. Its document's thread.
     *
     * <pre>{@code
     * @Override public void save(CgStateMap<?> out) { out.putString("filter", filter.getText()); }
     * @Override public void restore(CgStateMap<?> in) { filter.setText(in.getString("filter", "")); }
     * }</pre>
     */
    default void save(CgStateMap<?> out) {
    }

    /** Takes back what {@link #save} wrote, before its first frame. Its document's thread. */
    default void restore(CgStateMap<?> in) {
    }

    @Override
    default void dispose() {
    }
}
