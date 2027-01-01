package com.crystalgui.ui.service;

import com.crystalgui.core.data.DataKey;

/**
 * What stands between an element and the whole screen, such as a window with a frame and a taskbar over it: it offers
 * itself as command data and gets them out of the way. {@link Fullscreen} asks it; a widget asks {@link Fullscreen}.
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
