package com.crystalgui.desktop.taskbar;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * An entry joining or leaving the strip: it opens the row apart, or closes it up.
 *
 * <pre>{@code
 * TaskbarEntryMotion open = TaskbarEntryMotion.opening(entry, () -> entering.remove(key));
 * if (open.start()) entering.put(key, open);
 * // a window that closes while its entry still arrives:
 * open.cancel();      // the entry is handed back at its full width, and settled runs
 * }</pre>
 *
 * <p>The row is what moves, as every strip animates it (Chrome's and VS Code's tabs, the macOS Dock, Windows 11's
 * taskbar, whose re-centring this bar gets from {@code justify-content: center}): the entry's {@code width} animates
 * between nothing and {@code calc-size(auto, size)}, what its contents come to, with its horizontal padding, which a
 * border box will not compress, and its opacity. The width is never written to the entry's style, so an arrived entry
 * goes on sizing itself to its title and badge.</p>
 *
 * <ul>
 *   <li>Not a target while it moves: a sliver of a button is nothing to aim at.</li>
 *   <li>Clipped by the sheet's {@code :state(animating)} rule while it is narrower than its label.</li>
 *   <li>{@code start} returns false when the entry is in no document; the caller settles it then.</li>
 * </ul>
 */
final class TaskbarEntryMotion {

    private final UIElement entry;
    private final boolean opening;
    private final Runnable onDone;
    @Nullable
    private Animation playing;
    private boolean over;

    /** An entry arriving: the row opens for it, and {@code settled} runs once it has. */
    static TaskbarEntryMotion opening(UIElement entry, Runnable settled) {
        return new TaskbarEntryMotion(entry, true, settled);
    }

    /** An entry leaving: the row closes up, and {@code detach} drops it at the end. */
    static TaskbarEntryMotion closing(UIElement entry, Runnable detach) {
        return new TaskbarEntryMotion(entry, false, detach);
    }

    private TaskbarEntryMotion(UIElement entry, boolean opening, Runnable onDone) {
        this.entry = entry;
        this.opening = opening;
        this.onDone = onDone;
    }

    /** Plays it on the entry; false when the entry is in no document, and nothing was started. */
    boolean start() {
        if (entry.document() == null) return false;
        entry.setHitTest(false);
        entry.setState(Taskbar.ANIMATING_STATE, true);
        Keyframe shut = Keyframe.at(opening ? 0 : 1).set("width", "0px").set("padding-left", "0px")
                .set("padding-right", "0px").set("opacity", "0");
        Keyframe full = Keyframe.at(opening ? 1 : 0).set("width", "calc-size(auto, size)").set("opacity", "1");
        EffectTiming timing = opening
                ? EffectTiming.of(entry, "--taskbar-entry-open-motion", "400ms cubic-bezier(0.333333, 1, 0.666667, 1)")
                : EffectTiming.of(entry, "--taskbar-entry-close-motion", "280ms cubic-bezier(0.333333, 1, 0.666667, 1)");
        // A leaving entry holds shut until it is dropped, rather than showing whole for the frame between
        if (!opening) timing = timing.fill(EffectTiming.Fill.FORWARDS);
        Animation started = entry.animate(opening ? Arrays.asList(shut, full) : Arrays.asList(full, shut), timing);
        playing = started;
        started.finished().thenRun(() -> {
            if (playing == started) finish();
        });
        return true;
    }

    /**
     * Ends it now and settles: an opening entry jumps to full size, a closing one is dropped. For a window that closes
     * while its entry still arrives, or comes back before its entry has left.
     */
    void cancel() {
        if (over) return;
        Animation was = playing;
        playing = null;
        if (was != null) was.cancel();
        finish();
    }

    private void finish() {
        if (over) return;
        over = true;
        if (opening) {
            entry.setState(Taskbar.ANIMATING_STATE, false);
            entry.setHitTest(true);
        }
        onDone.run();
    }
}
