package com.crystalgui.desktop;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;

import org.junit.Test;

import static org.junit.Assert.assertNotEquals;

public class WindowShadowTest extends UiDocumentTestBase {

    /** Clicking the window behind eases the shadow: part way through it is neither of the two. */
    @Test
    public void theShadowFadesWhenFocusMoves() {
        Desktop.setAnimationsEnabled(true);
        viewport(1200f, 900f);
        UiThemeManager.getInstance().installInto(document.styles());
        WindowFrame first = Desktop.of(document).addWindow(new WindowFrame("One"));
        // As a ready editor window is, whose sheet has a transition of its own
        first.addClass("app-crystalgui-editor");
        first.setState("adopted", true);
        frame();
        WindowFrame second = Desktop.of(document).addWindow(new WindowFrame("Two"));
        for (int i = 0; i < 90; i++) frame();
        Object unfocused = shadow(first);

        int x = Math.round(first.box().worldX()) + 12, y = Math.round(first.box().worldY()) + 12;
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 1L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, 2L));
        Object between = null;
        for (int i = 0; i < 14; i++) {
            frame();
            if (i == 3) between = shadow(first);
        }
        Object focused = shadow(first);

        assertNotEquals("the click moved the focus", unfocused, focused);
        assertNotEquals("part way, not still the old one", unfocused, between);
        assertNotEquals("part way, not at once", focused, between);
    }

    private static Object shadow(WindowFrame window) {
        return window.getStyle().getComputed(StylePropertyRegistry.BOX_SHADOW);
    }
}
