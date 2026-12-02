package com.crystalgui.style;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.fail;

/** A mod's own element type in CSS ({@code mymod|gauge}), and a tree that can't hold itself through a shadow root. */
public class NamespacedTypeTest extends UiDocumentTestBase {

    private static final int GREEN = 0xFF008000;

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    @Test
    public void aModsTypeIsChosenWithItsNamespace() {
        document.styles().addStylesheet(StyleSheet.parse(
                "mymod|gauge { background-color: #008000; } crystalgui|button { background-color: #008000; }"));
        UIElement gauge = new UIElement(Name.of("mymod", "gauge"));
        UIElement other = new UIElement(Name.of("othermod", "gauge"));
        Button button = new Button("Accept");
        document.append(gauge, other, button);
        frame();
        assertEquals(GREEN, colour(gauge));
        assertNotEquals("another mod's gauge", GREEN, colour(other));
        assertEquals("CrystalGUI's own namespace works too", GREEN, colour(button));

        document.styles().addStylesheet(StyleSheet.parse("gauge { background-color: #ff0000; }"));
        frame();
        assertEquals("a bare name is only CrystalGUI's own type", GREEN, colour(gauge));
    }

    @Test
    public void aHostCantGoInsideItsOwnShadowTree() {
        UIElement host = new UIElement();
        ShadowRoot shadow = host.attachShadow();
        UIElement inner = new UIElement();
        shadow.append(inner);
        for (Runnable move : new Runnable[]{() -> shadow.append(host), () -> inner.append(host)}) {
            try {
                move.run();
                fail("a host went inside its own shadow tree");
            } catch (IllegalArgumentException expected) {
                assertEquals("A node cannot contain itself", expected.getMessage());
            }
        }
    }
}
