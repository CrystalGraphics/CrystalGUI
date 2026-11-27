package com.crystalgui.screen;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.viewport.CgUiViewport;

/**
 * What {@link CgUiScreen} holds while a screen of ours is in front: an application shown as a screen, or, until
 * containers move onto applications, a container screen with a document of its own.
 */
interface ScreenUp {

    /** What the host's screen holds: pause, the HUD, Escape. */
    CgScreens.Owner owner();

    /** Its own viewport, framed before the shell's; null when the shell draws it. */
    @Nullable
    CgUiViewport viewport();

    /** What its own viewport frames; null with none. */
    @Nullable
    CgUiViewport.Content content();

    /** Whether {@code key} closes it while no text field has focus. */
    boolean closesOn(int key);

    /** Asks for the close the next tick carries out. Any thread. */
    void requestClose();

    /** Whether a close was asked for, once. Render thread. */
    boolean takeCloseRequest();

    /** Its once-a-host-frame work. Render thread. */
    void hostFrame();

    /** Runs {@code work} on the document it shows and waits. */
    void run(Consumer<UIDocument> work);

    /** Gone for good: it cannot come back. Render thread. */
    void dispose();
}
