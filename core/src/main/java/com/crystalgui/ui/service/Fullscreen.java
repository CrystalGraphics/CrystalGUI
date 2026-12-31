package com.crystalgui.ui.service;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.service.CgHostWindow;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.property.StylePropertyRegistry;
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
 *   <li>{@link #element} answers at once; the screen changes behind a fade through black
 *       ({@code widgets/fullscreen.css}), a few frames later.</li>
 * </ul>
 */
public final class Fullscreen {

    /** The element's state while it fills the screen. */
    public static final String STATE = "fullscreen";

    private static final int SETTLED_FRAMES = 3;
    private static final float SETTLE_SECONDS = 0.4f;

    // The host's window is one for every document. Client thread only.
    private static int holds;
    private static Runnable monitorBack;

    private final UIDocument document;
    /** What was asked for, and what is on the screen: the second follows once the veil is black. */
    private @Nullable UIElement element, shown;
    private @Nullable Runnable windowBack;

    private @Nullable UIElement veil;
    private Connection covering = Connection.DISCONNECTED, settling = Connection.DISCONNECTED,
            uncovering = Connection.DISCONNECTED;
    private boolean closing;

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
     * How black the screen is while it changes, 0 to 1. <b>The host paints it</b>, over all of its window: the window is
     * at its new size a few frames before the UI's picture is, and what sits over the whole UI must be covered too.
     */
    public float blackout() {
        return veil == null || veil.parent() == null ? 0f : veil.getStyle().getComputed(StylePropertyRegistry.OPACITY);
    }

    /** Gives {@code wanted}, an element of this document, the screen. */
    public void request(UIElement wanted) {
        if (wanted == element || wanted.document() != document) return;
        element = wanted;
        fade();
    }

    /** Puts back whatever fills the screen. */
    public void exit() {
        if (element == null) return;
        element = null;
        fade();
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

    // Black, switch, black until the new size has been drawn, then clear: as Firefox hides its window resizing
    private void fade() {
        if (closing) return;   // the switch reads what is wanted when it comes
        if (veil == null) {
            veil = new UIElement().addClass("fullscreen-veil").setHitTest(false);
        }
        settling.disconnect();
        uncovering.disconnect();
        covering.disconnect();
        if (veil.parent() == null) document.append(veil);
        document.promote(veil);
        closing = true;
        covering = veil.playState("closing", this::switchNow);
    }

    private void switchNow() {
        closing = false;
        float width = width(), height = height();
        show(element);
        document.promote(veil);   // over what it has just promoted
        float[] waited = new float[2];
        settling = document.scheduler().every(veil, (delta, self) -> {
            waited[0] += delta;
            // A few frames at the new size; a window that filled the monitor already never changes
            if (width() != width || height() != height) waited[1]++;
            if (waited[1] < SETTLED_FRAMES && waited[0] < SETTLE_SECONDS) return;
            self.disconnect();
            uncovering = veil.playState("opening", this::clear);
            covering.disconnect();
        });
    }

    private void clear() {
        uncovering.disconnect();
        document.demote(veil);
        document.remove(veil);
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
            CgHostThread.CLIENT.run(Fullscreen::releaseMonitor);
        }
        if (wanted == null) return;
        FullscreenHost host = CommandContext.of(wanted).data().get(FullscreenHost.KEY);
        CgHostThread.CLIENT.run(Fullscreen::holdMonitor);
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
