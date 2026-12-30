package com.crystalgui.ui.service;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.service.CgHostWindow;
import com.crystalgui.core.data.DataKey;

/**
 * What can give one of its elements the whole screen, as a browser's window does for {@code requestFullscreen}: a
 * window offers itself as command data, and hides its frame and the taskbar.
 *
 * <pre>{@code
 * FullscreenHost host = CommandContext.of(element).data().get(FullscreenHost.KEY);
 * Runnable restore = host == null ? null : host.fillScreen();   // and run it when leaving
 * }</pre>
 */
public interface FullscreenHost {

    DataKey<FullscreenHost> KEY = DataKey.create("fullscreenHost", FullscreenHost.class);

    /** Fills the screen. Returns what puts it back, which does nothing where it already filled the screen. */
    Runnable fillScreen();

    /**
     * Makes the host's own window fill its monitor, from the UI's thread: what a film's full screen does besides filling
     * the UI. Returns what puts it back, which does nothing where the window filled the monitor already.
     */
    static Runnable fillMonitor() {
        Runnable[] back = new Runnable[1];
        CgHostThread.CLIENT.run(() -> back[0] = CgHostWindow.fillMonitor());
        return () -> CgHostThread.CLIENT.run(() -> {
            if (back[0] != null) back[0].run();
        });
    }
}
