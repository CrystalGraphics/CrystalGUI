package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** Grid lanes: which lane an item lands in, and how wide it is there. */
public class LanesLayoutTest extends UiDocumentTestBase {

    private UIElement[] lay(String lanes, int... heights) {
        StringBuilder css = new StringBuilder(".wall { display: grid-lanes; width: 300px; " + lanes + " }");
        UIElement wall = new UIElement().addClass("wall");
        UIElement[] items = new UIElement[heights.length];
        for (int i = 0; i < heights.length; i++) {
            css.append(".i").append(i).append(" { height: ").append(heights[i]).append("px; }");
            items[i] = new UIElement().addClass("i" + i);
            wall.append(items[i]);
        }
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        document.append(wall);
        for (int frame = 0; frame < 4; frame++) document.update(400, 300);
        return items;
    }

    private static void assertLane(UIElement item, float x, float width) {
        assertEquals("x", x, item.box().x(), 0.5f);
        assertEquals("width", width, item.box().width(), 0.5f);
    }

    @Test
    public void lanesOfDifferentWidthsKeepTheirOrder() {
        UIElement[] items = lay("grid-template-columns: 1fr 2fr;", 100, 20, 20, 20, 20);
        assertLane(items[0], 0f, 100f);
        for (int i = 1; i < 5; i++) assertLane(items[i], 100f, 200f);
    }

    @Test
    public void theShorthandsLanesKeepTheirOrder() {
        UIElement[] items = lay("grid-lanes: 1fr 2fr;", 20, 100, 20, 20, 20);
        assertLane(items[0], 0f, 100f);
        assertLane(items[1], 100f, 200f);
        for (int i = 2; i < 5; i++) assertLane(items[i], 0f, 100f);
    }
}
