package com.crystalgui.desktop;

import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;

import org.junit.Test;

import static org.junit.Assert.assertNotEquals;

public class WindowShadowTest extends UiDocumentTestBase {

    /** Losing focus eases the shadow down: part way through it is neither of the two. */
    @Test
    public void theShadowFadesWhenFocusMoves() {
        Desktop.setAnimationsEnabled(false);
        viewport(400f, 300f);
        UiThemeManager.getInstance().installInto(document.styles());
        WindowFrame first = Desktop.of(document).addWindow(new WindowFrame("One"));
        frame();
        passTime(1f);
        frame();
        Object focused = shadow(first);

        Desktop.of(document).addWindow(new WindowFrame("Two"));
        frame();
        frame(0.05f);
        Object between = shadow(first);
        passTime(1f);
        frame();
        Object unfocused = shadow(first);

        assertNotEquals("focus changed the shadow", focused, unfocused);
        assertNotEquals("and it left the old one by degrees", focused, between);
        assertNotEquals("not at once", unfocused, between);
    }

    private static Object shadow(WindowFrame window) {
        return window.getStyle().getComputed(StylePropertyRegistry.BOX_SHADOW);
    }
}
