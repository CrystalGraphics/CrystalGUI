package com.crystalgui.screen;

import java.util.function.Consumer;


import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgui.ui.dom.UIDocument;

/**
 * What {@link CgUiScreen} holds while a screen of ours is in front: an application shown as a screen, a layer of the
 * shell that draws and takes its input.
 */
interface ScreenUp {

    /** What the host's screen holds: pause, the HUD, Escape. */
    CgScreens.Owner owner();



    /** Whether {@code key} closes it while no text field has focus. */
    boolean closesOn(int key);

    /** Asks for the close the next tick carries out. Any thread. */
    void requestClose();

    /** Whether a close was asked for, once. Render thread. */
    boolean takeCloseRequest();


    /** Runs {@code work} on the document it shows and waits. */
    void run(Consumer<UIDocument> work);

    /** Gone for good: it cannot come back. Render thread. */
    void dispose();

    /** How many of its document's frames have been presented; -1 for one whose content is the shell's. */
    default long presentedFrames() {
        return -1L;
    }
}
