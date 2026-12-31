package com.crystalgui.ui.service;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.service.CgHostWindow;
import com.crystalgui.core.command.CommandContext;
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
 * </ul>
 */
public final class Fullscreen {

    /** The element's state while it fills the screen. */
    public static final String STATE = "fullscreen";

    // The host's window is one for every document. Client thread only.
    private static int holds;
    private static Runnable monitorBack;

    private final UIDocument document;
    private @Nullable UIElement element;
    private @Nullable Runnable windowBack;

    public Fullscreen(UIDocument document) {
        this.document = document;
    }

    /** What fills the screen, or null. */
    public @Nullable UIElement element() {
        return element;
    }

    public boolean is(UIElement candidate) {
        return element == candidate;
    }

    /** Gives {@code wanted}, an element of this document, the screen. */
    public void request(UIElement wanted) {
        if (wanted == element || wanted.document() != document) return;
        exit();
        FullscreenHost host = CommandContext.of(wanted).data().get(FullscreenHost.KEY);
        CgHostThread.CLIENT.run(Fullscreen::holdMonitor);
        windowBack = host == null ? null : host.fillScreen();
        element = wanted;
        wanted.setState(STATE, true);
        document.promote(wanted);
        document.focus().requestPointerFocus(wanted);
    }

    /** Puts back whatever fills the screen. */
    public void exit() {
        UIElement left = element;
        if (left == null) return;
        element = null;
        document.demote(left);
        left.setState(STATE, false);
        Runnable window = windowBack;
        windowBack = null;
        if (window != null) window.run();
        CgHostThread.CLIENT.run(Fullscreen::releaseMonitor);
    }

    /** {@link #exit()}, only if {@code candidate} is what fills the screen. */
    public void exit(UIElement candidate) {
        if (element == candidate) exit();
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
