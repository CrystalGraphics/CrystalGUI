package com.crystalgui.ui.service;

import java.util.function.Predicate;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.service.CgHostWindow;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/**
 * The element filling the screen, as the web's Fullscreen API has it: over the whole UI, with its window's frame and
 * the taskbar gone, and the host's own window over its monitor. <b>Every full screen goes through this</b>, so that it
 * is one borderless window on every host.
 *
 * <pre>{@code
 * document.fullscreen().request(chart);          // chart:state(fullscreen) styles it
 * boolean filling = document.fullscreen().is(chart);
 * document.fullscreen().exit(chart);             // Escape, and removing the chart, do this too
 * }</pre>
 *
 * <ul>
 *   <li>One element per document: a request takes the screen from the one that had it.</li>
 *   <li>The element is stretched by its own rules, under {@code :state(fullscreen)}.</li>
 *   <li>{@link #element} answers at once; the screen changes a moment later, under the host's cover.</li>
 * </ul>
 */
public final class Fullscreen {

    /** The element's state while it fills the screen. */
    public static final String STATE = "fullscreen";

    private static final int SETTLED_FRAMES = 2;
    // The screen shows a resize a frame or more after the UI has its new size
    private static final float SETTLE_SECONDS = 0.4f;

    // The host's window is one for every document. Client thread only.
    private static int holds;
    private static Runnable monitorBack;

    private final UIDocument document;
    /** What was asked for, and what is on the screen: the second follows once the screen is covered. */
    private @Nullable UIElement element, shown;
    private @Nullable Runnable windowBack;
    private @Nullable Predicate<UIElement> elsewhere;
    private boolean monitorHeld;

    private Connection settling = Connection.DISCONNECTED;
    private boolean switching;
    /** Lifts the host's black cover, while one is up. Client thread only. */
    private @Nullable Runnable lift;

    public Fullscreen(UIDocument document) {
        this.document = document;
    }

    /** What fills the screen, or is about to; else null. */
    public @Nullable UIElement element() {
        return element;
    }

    public boolean is(UIElement candidate) {
        return element == candidate;
    }

    /**
     * For a document shown where filling itself fills nothing the player sees, as one on a panel in the world: what is
     * offered each request first. One it answers false to fills the document, and the host's window is left alone.
     *
     * <pre>{@code
     * document.fullscreen().elsewhere(wanted -> showOnThePlayersScreen(wanted));
     * document.fullscreen().elsewhere(null);     // shown on screen again
     * }</pre>
     */
    public void elsewhere(@Nullable Predicate<UIElement> takes) {
        elsewhere = takes;
    }

    /** Gives {@code wanted}, an element of this document, the screen. */
    public void request(UIElement wanted) {
        if (wanted == element || wanted.document() != document) return;
        if (elsewhere != null && elsewhere.test(wanted)) return;
        element = wanted;
        change();
    }

    /** Puts back whatever fills the screen. */
    public void exit() {
        if (element == null) return;
        element = null;
        change();
    }

    /** {@link #exit()}, only if {@code candidate} is what fills the screen. */
    public void exit(UIElement candidate) {
        if (element == candidate) exit();
    }

    /** {@code node} is leaving the tree: off the screen at once. */
    public void forget(UIElement node) {
        if (element == node) element = null;
        if (shown == node) show(null);
    }

    // Cover at once, switch, and lift as soon as the picture at the new size is up
    private void change() {
        if (switching) return;   // the switch reads what is wanted when it comes
        settling.disconnect();
        switching = true;
        CgHostThread.CLIENT.run(() -> {
            if (lift == null) lift = CgHostWindow.cover();
        });
        settling = document.scheduler().every(document, (delta, self) -> {
            self.disconnect();
            switchNow();
        });
    }

    private void switchNow() {
        switching = false;
        float[] size = {width(), height()};
        show(element);
        float[] seconds = new float[1];
        int[] held = {-1};   // frames since the size last changed, once it has
        settling = document.scheduler().every(document, (delta, self) -> {
            seconds[0] += delta;
            // It can change twice: the app's window filling the old host window, then the host window filling the screen
            if (width() != size[0] || height() != size[1]) {
                size[0] = width();
                size[1] = height();
                held[0] = 0;
            } else if (held[0] >= 0) {
                held[0]++;
            }
            // A window that filled the monitor already never changes
            boolean settled = held[0] >= SETTLED_FRAMES;
            if (!settled && seconds[0] < SETTLE_SECONDS) return;
            self.disconnect();
            CgHostThread.CLIENT.run(() -> {
                if (lift != null) lift.run();
                lift = null;
            });
        });
    }

    private float width() {
        return document.box() == null ? 0 : document.box().width();
    }

    private float height() {
        return document.box() == null ? 0 : document.box().height();
    }

    private void show(@Nullable UIElement wanted) {
        if (shown == wanted) return;
        UIElement left = shown;
        shown = null;
        if (left != null) {
            document.demote(left);
            left.setState(STATE, false);
            Runnable window = windowBack;
            windowBack = null;
            if (window != null) window.run();
            if (monitorHeld) CgHostThread.CLIENT.run(Fullscreen::releaseMonitor);
            monitorHeld = false;
        }
        if (wanted == null) return;
        FullscreenHost host = CommandContext.of(wanted).data().get(FullscreenHost.KEY);
        monitorHeld = elsewhere == null;
        if (monitorHeld) CgHostThread.CLIENT.run(Fullscreen::holdMonitor);
        windowBack = host == null ? null : host.fillScreen();
        shown = wanted;
        wanted.setState(STATE, true);
        document.promote(wanted);
        document.focus().requestPointerFocus(wanted);
    }

    /** Held once for each element filling a screen, as a video inside a full screen frame holds it twice. */
    private static void holdMonitor() {
        if (holds++ == 0) monitorBack = CgHostWindow.fillMonitor();
    }

    private static void releaseMonitor() {
        if (--holds > 0) return;
        Runnable back = monitorBack;
        monitorBack = null;
        if (back != null) back.run();
    }
}
