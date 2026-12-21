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

        assertTrue("it is maximised", frame.hasClass(WindowFrame.MAXIMIZED_CLASS));
        assertEquals("and named for no transition", "none",
                frame.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_NAME));
    }
}
