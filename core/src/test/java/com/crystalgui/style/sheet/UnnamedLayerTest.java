package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** A {@code @layer} with no name is a layer of its own, in whichever sheet it is written. */
public class UnnamedLayerTest extends UiDocumentTestBase {

    @Test
    public void twoSheetsUnnamedLayersStayApart() {
        document.styles().addStylesheet(StyleSheet.parse(
                "@layer { .x { color: #ff0000; } } @layer named { .x { color: #0000ff; } }"));
        document.styles().addStylesheet(StyleSheet.parse("@layer { .x { color: #00ff00; } }"));
        UIElement x = new UIElement().addClass("x");
        document.append(x);
        document.update(400, 300);
        // Merged, the second sheet's layer would be the first's, which `named` beats
        int color = x.computedStyle().get(StylePropertyRegistry.COLOR);
        assertEquals(0xff00ff00, color);
    }
}
