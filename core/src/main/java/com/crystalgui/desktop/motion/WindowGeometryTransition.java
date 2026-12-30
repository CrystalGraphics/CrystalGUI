package com.crystalgui.desktop.motion;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.transition.ViewTransitionScope;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.ViewTransition;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * A window changing its rect (maximise, restore, a snap, leaving fullscreen) played as a view transition on its layer:
 * the rect is written at once, and the window's picture moves and grows from where it was to where it lands, as GNOME
 * and macOS move a window's snapshot.
 *
 * <pre>{@code
 * WindowGeometryTransition.Handle moving = WindowGeometryTransition.play(frame, this::applyMaximizedRect);
 * if (moving == null) applyMaximizedRect();      // no layer that is a scope: the rect, at once
 * // something else takes the window over before it lands:
 * moving.cancel();
 * }</pre>
 *
 * <p>Every window asking in one frame moves in one transition, since starting another on the layer skips the one
 * running: both halves of a snap group move together. The window carries a {@code view-transition-name} of its own
 * for the transition's length and the class {@value #CLASS}, which {@code ::view-transition-group(*.window)} times.
 * The group's box is laid out each frame; the window's contents are not, which is what this saves over animating its
 * size.</p>
 *
 * <ul>
 *   <li>The layer needs {@code view-transition-scope: all}; {@link #play} answers null without it.</li>
 *   <li>The rect is written a frame or two after {@code play}, when the old picture has been taken.</li>
 *   <li>A cancelled one whose transition already started ends that whole transition, its other windows landing at
 *       once.</li>
 *   <li>A layer leaving its document before the transition starts lands every waiting window at once.</li>
 * </ul>
 */
public final class WindowGeometryTransition {

    /** The {@code view-transition-class} a moving window carries. */
    public static final String CLASS = "window";

    // Threads: synchronized, since documents can run on different ones. An element's own entry is its document's.
    private static final Map<UIElement, Batch> WAITING = Collections.synchronizedMap(new WeakHashMap<>());
    /** The handle whose name each window carries now: an older transition ending must not take a newer one's. */
    // Threads: as WAITING.
    private static final Map<UIElement, Handle> NAMED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicInteger MADE = new AtomicInteger();

    private WindowGeometryTransition() {
    }

    /** The windows waiting on a layer for the next frame's transition, and what lands them if the layer leaves first. */
    private static final class Batch {
        final List<Handle> handles = new ArrayList<>();
        Connection teardown = Connection.DISCONNECTED;
    }

    /** One window's move: cancel it before it lands. */
    public static final class Handle {
        private final UIElement window;
        private final Runnable settle;
        private final BooleanSupplier drawn;
        private final String name;
        @Nullable
        private ViewTransition transition;
        private boolean over;

        private Handle(UIElement window, Runnable settle, BooleanSupplier drawn, String name) {
            this.window = window;
            this.settle = settle;
            this.drawn = drawn;
            this.name = name;
        }

        /** Whether it has landed or been cancelled. */
        public boolean isOver() {
            return over;
        }

        /** Stops it: its rect is not written. Whatever else moved in the same transition lands at once. */
        public void cancel() {
            if (over) return;
            over = true;
            unname(this);
            ViewTransition running = transition;
            if (running != null && !running.isFinished()) running.skipTransition();
        }
    }

    /**
     * Writes {@code window}'s rect with {@code settle} and plays the move to it, or answers null and does nothing when
     * the window's layer has no transitions of its own or is in no document.
     */
    @Nullable
    public static Handle play(UIElement window, Runnable settle) {
        return play(window, settle, () -> true);
    }

    /**
     * As {@link #play(UIElement, Runnable)}, the window's old picture moving until {@code drawn} says its contents are
     * drawn at the new size: an application in a document of its own draws them some frames later.
     */
    @Nullable
    public static Handle play(UIElement window, Runnable settle, BooleanSupplier drawn) {
        UIElement layer = window.parent() instanceof UIElement parent ? parent : null;
        return play(window, layer, settle, drawn);
    }

    /** The same move played over the whole document: for a window going above the taskbar or coming back under it. */
    @Nullable
    public static Handle playOverDocument(UIElement window, Runnable settle, BooleanSupplier drawn) {
        return play(window, window.document(), settle, drawn);
    }

    @Nullable
    private static Handle play(UIElement window, @Nullable UIElement layer, Runnable settle, BooleanSupplier drawn) {
        UIDocument document = window.document();
        if (layer == null || document == null || layer != document
                && layer.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_SCOPE) != ViewTransitionScope.ALL) {
            return null;
        }
        Handle handle = new Handle(window, settle, drawn, "window-geometry-" + MADE.incrementAndGet());
        // Named now, so the frame that starts the transition has it in the window's style
        NAMED.put(window, handle);
        window.generalStyle(g -> {
            g.set(StylePropertyRegistry.VIEW_TRANSITION_NAME, handle.name);
            g.set(StylePropertyRegistry.VIEW_TRANSITION_CLASS, List.of(CLASS));
        });
        Batch batch = WAITING.get(layer);
        if (batch == null) {
            Batch fresh = new Batch();
            WAITING.put(layer, fresh);
            document.scheduler().nextFrame(layer, () -> start(layer));
            // A layer leaving before that frame drops the start with it: the windows land where they were asked to
            fresh.teardown = layer.whileConnected(() -> () -> land(layer, fresh));
            batch = fresh;
        }
        batch.handles.add(handle);
        return handle;
    }

    /** Writes the rects of {@code batch}'s windows at once, with no transition, if it is still waiting. */
    private static void land(UIElement layer, Batch batch) {
        if (WAITING.get(layer) != batch) return;
        WAITING.remove(layer);
        for (Handle each : batch.handles) {
            if (each.over) continue;
            each.over = true;
            unname(each);
            each.settle.run();
        }
    }

    private static void start(UIElement layer) {
        Batch batch = WAITING.remove(layer);
        if (batch == null) return;
        batch.teardown.disconnect();
        List<Handle> moving = new ArrayList<>();
        for (Handle each : batch.handles) if (!each.over) moving.add(each);
        if (moving.isEmpty() || layer.document() == null) return;
        ViewTransition transition = layer.startViewTransition(() -> {
            for (Handle each : moving) if (!each.over) each.settle.run();
        });
        transition.showNewOnce(() -> {
            for (Handle each : moving) if (!each.over && !each.drawn.getAsBoolean()) return false;
            return true;
        });
        for (Handle each : moving) each.transition = transition;
        transition.onFinished.connect(done -> {
            for (Handle each : moving) {
                if (each.over) continue;
                each.over = true;
                unname(each);
            }
        });
    }

    /** Takes {@code handle}'s name off its window, unless a later move has named it since. */
    private static void unname(Handle handle) {
        UIElement window = handle.window;
        if (NAMED.get(window) != handle) return;
        NAMED.remove(window);
        window.getStyle().removeCandidates(StylePropertyRegistry.VIEW_TRANSITION_NAME, slot -> slot.origin() == StyleOrigin.INLINE);
        window.getStyle().removeCandidates(StylePropertyRegistry.VIEW_TRANSITION_CLASS, slot -> slot.origin() == StyleOrigin.INLINE);
    }
}
