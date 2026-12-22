package com.crystalgui.desktop.motion;

import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A window's rect played as a view transition on its layer. */
public class WindowGeometryTransitionTest extends UiDocumentTestBase {

    @After
    public void restore() {
        Desktop.setAnimationsEnabled(false);
    }

    /** A desktop taken away before the transition's frame still leaves the window where it was asked to be. */
    @Test
    public void aLayerLeavingBeforeItsFrameLandsTheWindow() {
        Desktop.setAnimationsEnabled(false);
        withDefaultStyles();
        Desktop desktop = Desktop.of(document);
        WindowFrame frame = desktop.addWindow(new WindowFrame("Window"));
        frame.resizeTo(300f, 200f).moveTo(40f, 40f);
        for (int i = 0; i < 4; i++) frame();
        Desktop.setAnimationsEnabled(true);

        frame.maximize();
        UIElement top = desktop.windowLayer();
        while (top.parent() instanceof UIElement above && above.parent() != null) top = above;
        UINode holder = top.parent();
        ((UIElement) holder).remove(top);

        assertTrue("it is maximised", frame.hasState(WindowFrame.MAXIMIZED_STATE));
        assertEquals("and named for no transition", "none",
                frame.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_NAME));
    }

    /**
     * A move started while another plays keeps its name: the one it skips ends, and ending takes off only its own name,
     * so the new transition still finds the window to capture after its update.
     */
    @Test
    public void aMoveStartedWhileAnotherPlaysKeepsItsName() {
        Desktop.setAnimationsEnabled(false);
        withDefaultStyles();
        Desktop desktop = Desktop.of(document);
        WindowFrame frame = desktop.addWindow(new WindowFrame("Window"));
        frame.resizeTo(300f, 200f).moveTo(40f, 40f);
        for (int i = 0; i < 4; i++) frame();
        Desktop.setAnimationsEnabled(true);

        frame.maximize();
        for (int i = 0; i < 3; i++) frame();
        assertTrue("the maximise is playing", desktop.windowLayer().activeViewTransition() != null);
        frame.restore();
        String asked = frame.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_NAME);
        for (int i = 0; i < 3; i++) frame();
        assertEquals("the restore's name survived the maximise ending", asked,
                frame.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_NAME));
        for (int i = 0; i < 40; i++) frame();
        assertEquals("and it landed restored", 200f, frame.box().height(), 0.5f);
    }

    /**
     * A window maximised in the frame it is added (a remembered placement, its loading window's) opens maximised, playing
     * its open: there is no picture yet for a move to start from.
     */
    @Test
    public void aWindowMaximisedAsItOpensOpensMaximised() {
        withDefaultStyles();
        Desktop desktop = Desktop.of(document);
        for (int i = 0; i < 2; i++) frame();
        Desktop.setAnimationsEnabled(true);
        WindowFrame frame = desktop.addWindow(new WindowFrame("Window"));
        frame.maximize();
        assertTrue("maximised at once", frame.hasState(WindowFrame.MAXIMIZED_STATE));
        frame();
        frame();
        assertTrue("and opening", frame.hasState(WindowAnimator.OPENING));
        assertEquals("filling the work area", desktop.windowLayer().box().height(), frame.box().height(), 0.5f);
    }
}
