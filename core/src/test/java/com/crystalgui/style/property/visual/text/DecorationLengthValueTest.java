package com.crystalgui.style.property.visual.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

public class DecorationLengthValueTest {

    private static float offset(String declarations) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("#a { font-size: 20px; " + declarations + " }"));
        UIElement a = new UIElement();
        a.setId("a");
        document.append(a);
        document.update(100f, 100f);
        return a.computedStyle().get(StylePropertyRegistry.TEXT_UNDERLINE_OFFSET);
    }

    @Test
    public void aPercentageIsOfTheFontSize() {
        assertEquals(20f, offset("text-underline-offset: 100%;"), 0.001f);
        assertEquals(20f, offset("text-underline-offset: calc(100%);"), 0.001f);
        assertEquals(21f, offset("text-underline-offset: calc(50% + 11px);"), 0.001f);
        assertEquals(30f, offset("text-underline-offset: calc(1em + 50%);"), 0.001f);
        assertEquals(-4f, offset("text-underline-offset: -20%;"), 0.001f);
    }

    @Test
    public void fromFontIsNotAutoForTheThickness() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("#a { text-decoration-thickness: from-font; }"));
        UIElement a = new UIElement();
        a.setId("a");
        document.append(a);
        document.update(100f, 100f);
        assertEquals(-1f, a.computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_THICKNESS), 0f);
    }
}
