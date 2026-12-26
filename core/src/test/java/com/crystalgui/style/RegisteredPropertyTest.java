package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** CSS {@code @property}: a custom property's initial value, and whether it is inherited. */
public class RegisteredPropertyTest extends UiDocumentTestBase {

    private int background(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    @Test
    public void itStartsAtItsInitialValueAndStopsAtTheElementThatSetsIt() {
        document.styles().addStylesheet(StyleSheet.parse(
                "@property --accent { syntax: \"<color>\"; inherits: false; initial-value: #0000ff; }"
                        + " @property --shared { syntax: \"<color>\"; inherits: true; initial-value: #00ff00; }"
                        + " .card { --accent: #ff0000; --shared: #ff00ff; }"
                        + " .card, .inner { background-color: var(--accent); }"
                        + " .probe { background-color: var(--shared); }"));
        UIElement lone = new UIElement().addClass("inner");
        UIElement card = new UIElement().addClass("card"), inner = new UIElement().addClass("inner");
        UIElement probe = new UIElement().addClass("probe");
        card.append(inner);
        card.append(probe);
        document.append(lone);
        document.append(card);
        frame();
        assertEquals(0xFF0000FF, background(lone));
        assertEquals(0xFFFF0000, background(card));
        assertEquals(0xFF0000FF, background(inner));
        assertEquals(0xFFFF00FF, background(probe));
    }

    @Test
    public void aSheetAddedLaterRegistersToo() {
        UIElement card = new UIElement().addClass("card"), inner = new UIElement().addClass("inner");
        card.append(inner);
        document.append(card);
        frame();
        document.styles().addStylesheet(StyleSheet.parse(
                "@property --frame { syntax: \"<color>\"; inherits: false; initial-value: white; }\n"
                        + ".card { --frame: #d9a93f; background-color: var(--frame); }\n"
                        + ".inner { background-color: var(--frame); }"));
        frame();
        assertEquals(0xFFD9A93F, background(card));
        assertEquals(0xFFFFFFFF, background(inner));
    }

    @Test
    public void aRuleCssWouldIgnoreRegistersNothing() {
        assertEquals(0, StyleSheet.parse("@property --a { syntax: \"<length>\"; inherits: false; }").properties().size());
        assertEquals(0, StyleSheet.parse("@property --a { inherits: false; initial-value: 0px; }").properties().size());
        assertEquals(1, StyleSheet.parse("@property --a { syntax: \"*\"; inherits: true; }").properties().size());
    }
}
