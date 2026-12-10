package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code grid-column-start} and its siblings replace one end, and {@code grid-column} resets both. */
public class GridLineLonghandTest extends UiDocumentTestBase {

    /** An item in a grid of four 50px columns and two 40px rows, styled by {@code rules}. */
    private UIElement item(String rules) {
        document.styles().addStylesheet(StyleSheet.parse(".grid { display: grid; width: 200px;"
                + " grid-template-columns: 50px 50px 50px 50px; grid-template-rows: 40px 40px; } " + rules));
        UIElement grid = new UIElement().addClass("grid");
        UIElement item = new UIElement().addClass("item");
        grid.append(item);
        document.append(grid);
        document.update(400, 300);
        return item;
    }

    private static void placed(UIElement item, float x, float y, float width) {
        assertEquals(x, item.box().x(), 0.01f);
        assertEquals(y, item.box().y(), 0.01f);
        assertEquals(width, item.box().width(), 0.01f);
    }

    @Test
    public void theLonghandsPlaceAnItem() {
        placed(item(".item { grid-column-start: 2; grid-column-end: 4; grid-row-start: 2; }"), 50f, 40f, 100f);
    }

    @Test
    public void oneEndReplacesTheShorthands() {
        placed(item(".item { grid-column: 2 / 3; grid-column-end: span 3; }"), 50f, 0f, 150f);
    }

    @Test
    public void aLaterShorthandResetsThem() {
        placed(item(".item { grid-column-start: 3; grid-row-start: 2; grid-column: 1 / 2; grid-area: 1 / 4; }"), 150f, 0f, 50f);
    }

    /** The cascade decides each end apart: the more specific longhand keeps its end under a weaker shorthand. */
    @Test
    public void aStrongerLonghandKeepsItsEnd() {
        UIElement item = item(".grid .item { grid-column-start: 3; } .item { grid-column: 1 / 5; }");
        placed(item, 100f, 0f, 100f);
        item.addClass("wide");
        document.styles().addStylesheet(StyleSheet.parse(".grid .item.wide { grid-column: 2 / 3; }"));
        document.update(400, 300);
        placed(item, 50f, 0f, 50f);
    }
}
