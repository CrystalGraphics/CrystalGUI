package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code vw}, {@code vh}, {@code vmin} and {@code vmax} against the document's size, following it. */
public class ViewportUnitTest {

    @Test
    public void theyFollowTheDocumentsSize() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { align-self: flex-start; width: 50vw; height: calc(10vh + 5px);"
                + " margin: 1vmin 0 0 1vmax; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(600f, 400f);
        assertEquals(300f, card.box().width(), 0.5f);
        assertEquals(45f, card.box().height(), 0.5f);
        assertEquals(4f, card.box().y(), 0.5f);
        assertEquals(6f, card.box().x(), 0.5f);
        document.styles().resetRematchCountForTesting();
        document.update(1000f, 500f);
        assertEquals("only what asked is resolved again, and nothing matched", 0, document.styles().rematchCountForTesting());
        assertEquals(500f, card.box().width(), 0.5f);
        assertEquals(55f, card.box().height(), 0.5f);
    }

    /** CSS pixels: at a UI scale of 2, a 600-pixel window is 300 wide to the sheet, so half of it is 300 on screen. */
    @Test
    public void theyAreInCssPixels() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { align-self: flex-start; width: 50vw; height: 4px; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.styles().setZoom(2f, 1f);
        document.update(600f, 400f);
        assertEquals(150f, card.box().width(), 0.5f);
    }

    /** {@code rem} is the root's font size, not the element's, and follows it. */
    @Test
    public void remFollowsTheRootsFontSize() {
        UIDocument document = new UIDocument();
        StyleSheet sheet = StyleSheet.parse("* { font-size: 20px; } .c { align-self: flex-start; font-size: 40px; width: 2rem; height: 1rem; }");
        document.styles().addStylesheet(sheet);
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(600f, 400f);
        assertEquals(40f, card.box().width(), 0.5f);
        document.styles().addStylesheet(StyleSheet.parse(":root { font-size: 30px; }"));
        document.update(600f, 400f);
        document.update(600f, 400f);
        assertEquals(60f, card.box().width(), 0.5f);
        assertEquals(30f, card.box().height(), 0.5f);
    }

    @Test
    public void mathBelowTheRangeIsHeldAtItsEdge() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { align-self: flex-start; width: 40px; width: calc(1vw - 500px); height: 4px; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(600f, 400f);
        assertEquals(0f, card.box().width(), 0.5f);
    }
}
