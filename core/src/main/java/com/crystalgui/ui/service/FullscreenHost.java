package com.crystalgui.ui.service;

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
}
