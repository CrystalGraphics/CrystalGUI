package com.crystalgui.desktop.window;

import java.util.IdentityHashMap;
import com.crystalgui.application.ApplicationKind;
import java.util.Map;
import java.util.LinkedHashMap;
import com.crystalgui.core.signal.Signal;

import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Every live window on a {@link Desktop}, visible or hidden — the model the taskbar and the switcher
 * both render ({@code plan/shell-windowing.md}).
 *
 * <p>A window <b>joins on open and leaves only on destroy</b>, which is Windows' rule and the reason
 * hiding is safe: the strip shows what exists rather than what is on screen, so a minimised window's
 * entry is how it comes back. No GL, no elements of its own — the taskbar (W4) is this list rendered,
 * never a second copy of it.</p>
 *
 * <h3>Two orders, and they are not interchangeable</h3>
 * <p><b>Open order</b> is what the taskbar shows: stable positions, because a bar whose entries jump on
 * every activation is the "never in the same place twice" menu bug wearing a strip. <b>MRU</b> is what
 * the switcher (W10) cycles, and it is not derivable from z — a hidden window has left the stacking
 * order entirely while keeping its place in the sequence, which is exactly the case Alt+Tab exists for.
 * Keeping both is why this is a class rather than a list.</p>
 *
 * <h3>Retention is bounded, and that is not optional</h3>
 * <p>A retained editor holds every open document's rope, undo stack, analysis and syntax tree. Eviction
 * is LRU over the hidden windows with a small cap — <b>with one exemption: a window whose content is
 * dirty is never evicted automatically</b>, because silently discarding unsaved work is the failure the
 * whole lifecycle exists to prevent. That question goes through the same discard guard a close asks
 * ({@link WindowFrame#setDiscardGuard}), so content answers it once and both paths agree.</p>
 *
 * <p>Eviction is real, which is why persistence stays a separate obligation: retention is best-effort,
 * and the web says the same thing with {@code wasDiscarded}.</p>
 */
public final class WindowRegistry {

    /**
     * How many hidden windows are kept before the least recently used one is discarded.
     *
     * <p>Generous rather than tuned — the point is that the number is finite from day one. An unbounded
     * retained set is a slow leak that only shows up in long sessions, which is the shape of bug that
     * gets found by a player and not by a test.</p>
     */
    public static final int DEFAULT_HIDDEN_CAP = 8;

    /**
     * The set changed: a window opened, was destroyed, was activated, or was hidden or shown.
     *
     * <p>What the taskbar refreshes on. Deliberately one signal rather than four — every consumer of
     * this model renders <em>all</em> of it, so a listener that had to reassemble which of four things
     * happened would be doing the reconciliation twice.</p>
     */
    public final Signal.Action onDidChange = new Signal.Action();

    /** Open order — the taskbar's. */
    private final List<WindowFrame> live = new ArrayList<>();
    /** Most recently activated first — the switcher's. */
    private final List<WindowFrame> mru = new ArrayList<>();

    private int hiddenCap = DEFAULT_HIDDEN_CAP;

    /**
     * Something hidden that is not a window and counts against the same cap: an application shown as a screen or on
     * the HUD, put away.
     */
    public interface Retained {
        /** Whether it may go now; one with unsaved work answers no, as a window's discard guard does. */
        boolean canDiscard();

        /** The cap ran out: free it, keeping what brings it back. */
        void evict();
    }

    private final List<Retained> retained = new ArrayList<>();
    /** When each window was last activated and each retained entry put away: the cap's order, least recent first. */
    private final Map<Object, Long> lastUsed = new IdentityHashMap<>();
    private long uses;

    /**
     * <b>Every</b> live window in open order, visible or hidden — tool windows included.
     *
     * <p>The complete list, which is what lifecycle questions want: whether the desktop has anything on
     * it at all, what to evict, what to look up. What the taskbar and the switcher <em>show</em> is
     * narrower — see {@link #taskbarOrder()} and {@link #switcherOrder()}.</p>
     */
    public List<WindowFrame> windows() {
        return Collections.unmodifiableList(live);
    }

    /** Most-recently-activated first, tool windows included. @see #switcherOrder() */
    public List<WindowFrame> mruOrder() {
        return Collections.unmodifiableList(mru);
    }

    /**
     * Open order, <b>without tool windows</b> — what the taskbar draws.
     *
     * <h3>Why this is not just {@link #windows()}</h3>
     *
     * <p>A tool window is part of the window it belongs to rather than a destination of its own, so it
     * has no business being an entry you can click to. That is Win32's {@code WS_EX_TOOLWINDOW} and
     * IntelliJ's floating tool windows, which appear in neither the taskbar nor Alt+Tab; a torn-out
     * editor window, which is a place work happens, appears in both. See
     * {@link WindowFrame#isToolWindow()}.</p>
     *
     * <p><b>Filtering here rather than in {@code windows()}</b> is load-bearing and was nearly got
     * wrong: {@code Desktop} sizes its whole surface from whether any window is open, so a filtered
     * {@code windows()} would collapse the desktop to nothing whenever a tool window was the only thing
     * on it — and take the tool window with it. The complete list and the shown list are different
     * questions, and each caller asks the one it means.</p>
     */
    public List<WindowFrame> taskbarOrder() {
        return groupedByApplication(withoutToolWindows(live));
    }

    /**
     * Open order, with every window of one application kept together.
     *
     * <p>What a taskbar does everywhere: Windows groups by {@code AppUserModelID}, GNOME and macOS by
     * application outright. Without it, opening a second window of one product drops its entry wherever
     * the clock happened to put it and the strip stops reading as a list of applications.</p>
     *
     * <p><b>Stable, and by FIRST appearance</b> — an application keeps the position its earliest window
     * gave it, and its windows keep their order within the group. A grouping that re-sorted by anything
     * else would move entries under the pointer whenever a window opened somewhere else in the strip,
     * which is the one thing a taskbar must never do. A window with no application declared is
     * a group of its own and stays where it was.</p>
     */
    private static List<WindowFrame> groupedByApplication(List<WindowFrame> from) {
        // Keyed by the application ID rather than the manifest, so two desktops that installed the same
        // kind object and one that did not still group identically -- an id is what the field MEANS.
        Map<Object, List<WindowFrame>> groups = new LinkedHashMap<>();
        for (WindowFrame frame : from) {
            ApplicationKind kind = frame.application();
            // A window with no application is its own group: one shared key gathered them all beside the first
            groups.computeIfAbsent(kind == null ? frame : kind.id(), key -> new ArrayList<>()).add(frame);
        }
        List<WindowFrame> out = new ArrayList<>(from.size());
        for (List<WindowFrame> group : groups.values()) out.addAll(group);
        return out;
    }

    /** Most-recently-activated first, without tool windows — what the switcher offers. @see #taskbarOrder() */
    public List<WindowFrame> switcherOrder() {
        return withoutToolWindows(mru);
    }

    private static List<WindowFrame> withoutToolWindows(List<WindowFrame> from) {
        List<WindowFrame> out = new ArrayList<>(from.size());
        for (WindowFrame frame : from) {
            if (!frame.isToolWindow()) out.add(frame);
        }
        return out;
    }

    /** Just the hidden ones, in open order — what a "restore" affordance offers. */
    public List<WindowFrame> hidden() {
        List<WindowFrame> out = new ArrayList<>();
        for (WindowFrame frame : live) {
            if (frame.state() == WindowState.HIDDEN) out.add(frame);
        }
        return out;
    }

    /**
     * The window registered under {@code key}, or null.
     *
     * <p>A key is how a window is recognised across a restart — what geometry is persisted against
     * (W12) and what a "reopen the thing I had open" command asks for. Windows without one are
     * anonymous and simply never match.</p>
     */
    @Nullable
    public WindowFrame byKey(@Nullable String key) {
        if (key == null) return null;
        for (WindowFrame frame : live) {
            if (key.equals(frame.key())) return frame;
        }
        return null;
    }

    public int size() {
        return live.size();
    }

    public void setHiddenCap(int cap) {
        this.hiddenCap = Math.max(0, cap);
    }

    public int hiddenCap() {
        return hiddenCap;
    }

    /** Counts {@code entry} as hidden, the most recent, and evicts past the cap. Once each; {@link #release} ends it. */
    public void retain(Retained entry) {
        if (retained.contains(entry)) return;
        retained.add(entry);
        lastUsed.put(entry, ++uses);
        evictIfNeeded();
    }

    /** {@code entry} is shown again, or gone: no longer counted. */
    public void release(Retained entry) {
        retained.remove(entry);
        lastUsed.remove(entry);
    }

    /** The retained entries, least recently put away first. */
    public List<Retained> retained() {
        return new ArrayList<>(retained);
    }

    // ── What the desktop tells it ───────────────────────────────────────────

    public void opened(WindowFrame frame) {
        if (live.contains(frame)) return;
        live.add(frame);
        // AT THE BACK of the MRU, not the front. A window that opens without being activated -- which is
        // every server-opened window under W12's no-steal rule -- must not become the switcher's first
        // offer, or the attention flash becomes a focus steal with one keystroke of delay. Activation is
        // what moves it, and opening a window by hand activates it a moment later anyway.
        if (!mru.contains(frame)) mru.add(frame);
        changed();
    }

    public void activated(WindowFrame frame) {
        if (!live.contains(frame)) return;
        lastUsed.put(frame, ++uses);
        mru.remove(frame);
        mru.add(0, frame);
        changed();
    }

    /**
     * Takes back an {@link #opened} whose window never made it onto the desktop, without going through a
     * teardown that would touch the tree the failure came from.
     *
     * <p>A listener that throws on the notice is ignored: it threw on the open for the same reason.</p>
     */
    public void withdrawn(WindowFrame frame) {
        live.remove(frame);
        mru.remove(frame);
        lastUsed.remove(frame);
        try {
            changed();
        } catch (RuntimeException ignored) {
            // The open's own notice failed the same way.
        }
    }

    void destroyed(WindowFrame frame) {
        live.remove(frame);
        mru.remove(frame);
        lastUsed.remove(frame);
        changed();
    }

    /**
     * Moves {@code frame} on the taskbar to just before {@code before}, or to the end when that is null — what
     * dragging its entry along the bar does.
     *
     * <pre>{@code
     * registry.moveInTaskbar(dragged, droppedBefore);   // droppedBefore null: the end of the bar
     * }</pre>
     *
     * <p>An application's windows move together, since the taskbar keeps them together; a window with no
     * application moves alone. Before a window of the same group, it stays where it is.</p>
     */
    public void moveInTaskbar(WindowFrame frame, @Nullable WindowFrame before) {
        if (!live.contains(frame) || frame == before) return;
        List<WindowFrame> moving = taskbarGroupOf(frame);
        if (before != null && moving.contains(before)) return;
        live.removeAll(moving);
        int at = live.size();
        if (before != null) {
            // Before the first window of its group, which is where its entry is drawn from
            at = live.indexOf(taskbarGroupOf(before).get(0));
            if (at < 0) at = live.size();
        }
        live.addAll(at, moving);
        changed();
    }

    /** {@code successor} where {@code was} is in open order, whatever their groups: one window standing in for another. */
    public void takePlace(WindowFrame successor, WindowFrame was) {
        int at = live.indexOf(was);
        if (at < 0 || !live.contains(successor) || successor == was) return;
        live.remove(successor);
        live.add(live.indexOf(was), successor);
        changed();
    }

    /** The windows the taskbar keeps together with {@code frame}, in open order. */
    private List<WindowFrame> taskbarGroupOf(WindowFrame frame) {
        ApplicationKind kind = frame.application();
        if (kind == null) return List.of(frame);
        List<WindowFrame> group = new ArrayList<>();
        for (WindowFrame each : live) {
            ApplicationKind other = each.application();
            if (other != null && other.id().equals(kind.id())) group.add(each);
        }
        return group;
    }

    /** Announces a change the registry did not make itself — a window hidden or shown. */
    public void changed() {
        onDidChange.emit();
    }

    /**
     * Discards the least recently used hidden windows until the cap is met.
     *
     * <p>Walks the MRU list from the back, which is the only order that means anything here: open order
     * would evict whatever happened to be created first, and z-order does not exist for a hidden
     * window at all.</p>
     */
    public void evictIfNeeded() {
        List<Object> candidates = new ArrayList<>(hidden());
        candidates.addAll(retained);
        if (candidates.size() <= hiddenCap) return;

        // LEAST RECENTLY USED FIRST, windows and retained entries on one clock: a window never activated is oldest,
        // then the MRU's own order (activation stamps it), with a retained entry stamped as it was put away.
        candidates.sort((a, b) -> {
            int byUse = Long.compare(lastUsed.getOrDefault(a, 0L), lastUsed.getOrDefault(b, 0L));
            if (byUse != 0 || !(a instanceof WindowFrame fa) || !(b instanceof WindowFrame fb)) return byUse;
            return Integer.compare(mru.indexOf(fb), mru.indexOf(fa));
        });

        int over = candidates.size() - hiddenCap;
        for (Object candidate : candidates) {
            if (over <= 0) break;
            if (candidate instanceof Retained entry) {
                if (!entry.canDiscard()) continue;
                release(entry);
                entry.evict();
                over--;
                continue;
            }
            WindowFrame frame = (WindowFrame) candidate;
            // DIRTY WORK IS NEVER DISCARDED SILENTLY. The guard is the content's answer, and it is the
            // same one a close asks -- so a window that would refuse to close also refuses to evaporate
            // while nobody is looking. It stays over the cap, which is the honest outcome: the cap is a
            // budget, not a promise.
            if (!frame.canDiscard()) continue;
            // AND AN APPLICATION'S MAIN WINDOW IS NOT A CACHE ENTRY (D17). A hidden one is the product
            // running in the background -- every document, the arrangement and the undo history intact,
            // with its taskbar entry the way back -- so evicting it would QUIT an application nobody
            // asked to quit, silently, because seven other windows happened to be hidden. Quitting is
            // `Application.dispose()`: recorded, never inferred from a cap.
            if (frame.isApplicationMain()) continue;
            // MARKED, so anything listening can tell this from a close somebody asked for. Both end in
            // destroy(); only the flag separates "the cap ran out" from "the user decided".
            frame.markEvicting();
            frame.destroy();
            over--;
        }
    }
}
