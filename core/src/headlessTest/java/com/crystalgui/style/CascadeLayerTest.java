package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code @layer}: layer order beats specificity, unlayered beats every layer, and {@code !important} reverses both. */
public class CascadeLayerTest {

    private static float width(String... sheets) {
        UIDocument document = new UIDocument();
        for (String sheet : sheets) document.styles().addStylesheet(StyleSheet.parse(sheet));
        UIElement card = new UIElement().addClass("a").addClass("b");
        card.setId("c");
        document.append(card);
        document.update(400f, 400f);
        return card.box().width();
    }

    @Test
    public void aLaterLayerBeatsAMoreSpecificEarlierOne() {
        assertEquals(20f, width("@layer base, theme; @layer theme { .a { width: 20px; } } @layer base { #c { width: 10px; } }"),
                0.5f);
    }

    @Test
    public void revertLayerGoesBackOneLayer() {
        assertEquals(10f, width("@layer base { .a { width: 10px; } } @layer theme { .a { width: 20px; } #c { width: revert-layer; } }"),
                0.5f);
        assertEquals(20f, width("@layer theme { .a { width: 20px; } } #c { width: revert-layer; }"), 0.5f);
    }

    @Test
    public void unlayeredBeatsEveryLayer() {
        assertEquals(30f, width(".a { width: 30px; } @layer theme { #c { width: 20px; } }"), 0.5f);
    }

    @Test
    public void importantReversesTheOrder() {
        assertEquals(10f, width("@layer base { .a { width: 10px !important; } } @layer theme { .a { width: 20px !important; } }"
                + " .a { width: 30px !important; }"), 0.5f);
    }

    @Test
    public void aLayersOwnRulesBeatItsNestedLayersAndTheOrderSpansSheets() {
        assertEquals(20f, width("@layer a { @layer inner { #c { width: 10px; } } .a { width: 20px; } }"), 0.5f);
        assertEquals(10f, width("@layer theme, base;", "@layer base { .a { width: 10px; } } @layer theme { #c { width: 20px; } }"),
                0.5f);
    }
}
