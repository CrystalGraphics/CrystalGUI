package com.crystalgui.desktop.motion;

import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.transition.ViewTransitionScope;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.ViewTransition;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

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
 * </ul>
 */
public final class WindowGeometryTransition {

    /** The {@code view-transition-class} a moving window carries. */
    public static final String CLASS = "window";

    private static final Map<UIElement, List<Handle>> WAITING = new WeakHashMap<>();
    private static int named;

    private WindowGeometryTransition() {
    }

    /** One window's move: cancel it before it lands. */
    public static final class Handle {
        private final UIElement window;
        private final Runnable settle;
        private final String name;
        @Nullable
        private ViewTransition transition;
        private boolean over;

        private Handle(UIElement window, Runnable settle, String name) {
            this.window = window;
            this.settle = settle;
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
            unname(window);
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
        UIElement layer = window.parent() instanceof UIElement parent ? parent : null;
        UIDocument document = window.document();
        if (layer == null || document == null
                || layer.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_SCOPE) != ViewTransitionScope.ALL) {
            return null;
        }
        Handle handle = new Handle(window, settle, "window-geometry-" + (++named));
        // Named now, so the frame that starts the transition has it in the window's style
        window.generalStyle(g -> {
            g.set(StylePropertyRegistry.VIEW_TRANSITION_NAME, handle.name);
            g.set(StylePropertyRegistry.VIEW_TRANSITION_CLASS, List.of(CLASS));
        });
        List<Handle> waiting = WAITING.computeIfAbsent(layer, key -> new ArrayList<>());
        waiting.add(handle);
        if (waiting.size() == 1) document.scheduler().nextFrame(layer, () -> start(layer));
        return handle;
    }

    private static void start(UIElement layer) {
        List<Handle> waiting = WAITING.remove(layer);
        if (waiting == null) return;
        List<Handle> moving = new ArrayList<>();
        for (Handle each : waiting) if (!each.over) moving.add(each);
        if (moving.isEmpty() || layer.document() == null) return;
        ViewTransition transition = layer.startViewTransition(() -> {
            for (Handle each : moving) if (!each.over) each.settle.run();
        });
        for (Handle each : moving) each.transition = transition;
        transition.onFinished.connect(done -> {
            for (Handle each : moving) {
                if (each.over) continue;
                each.over = true;
                unname(each.window);
            }
        });
    }

    private static void unname(UIElement window) {
        window.getStyle().removeCandidates(StylePropertyRegistry.VIEW_TRANSITION_NAME, slot -> slot.origin() == StyleOrigin.INLINE);
        window.getStyle().removeCandidates(StylePropertyRegistry.VIEW_TRANSITION_CLASS, slot -> slot.origin() == StyleOrigin.INLINE);
    }
}
