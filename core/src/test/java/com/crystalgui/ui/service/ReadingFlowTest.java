package com.crystalgui.ui.service;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** CSS {@code reading-flow} and {@code reading-order}: the Tab order of a flex or grid container. */
public class ReadingFlowTest extends UiDocumentTestBase {

    @Test
    public void aReversedRowReadsAsItIsDrawn() {
        assertEquals("abc", tabbed("flex-direction: row-reverse;", ""));
        assertEquals("cba", tabbed("flex-direction: row-reverse; reading-flow: flex-visual;", ""));
        assertEquals("abc", tabbed("flex-direction: row-reverse; reading-flow: flex-flow;", ""));
    }

    @Test
    public void readingOrderComesFirstAndOrderCountsForGrid() {
        assertEquals("cab", tabbed("reading-flow: source-order;", "#c { reading-order: -1; }"));
        assertEquals("abc", tabbed("", "#c { reading-order: -1; }"));
        assertEquals("bca", tabbed("display: grid; reading-flow: grid-order;", "#a { order: 2; }"));
    }

    @Test
    public void gridRowsAndColumnsReadByPlace() {
        String grid = "display: grid; grid-template-columns: 50px 50px; grid-template-rows: 20px 20px; ";
        String places = "#a { grid-row: 2; grid-column: 1; } #b { grid-row: 1; grid-column: 2; }"
                + " #c { grid-row: 1; grid-column: 1; }";
        assertEquals("cba", tabbed(grid + "reading-flow: grid-rows;", places));
        assertEquals("cab", tabbed(grid + "reading-flow: grid-columns;", places));
    }

    /** The ids of three buttons in the order Tab reaches them. */
    private String tabbed(String container, String items) {
        StyleSheet sheet = StyleSheet.parse("#row { width: 200px; " + container + " } button { width: 40px; "
                + "height: 20px; } " + items);
        document.styles().addStylesheet(sheet);
        UIElement row = new UIElement();
        row.setId("row");
        for (String id : new String[]{"a", "b", "c"}) {
            Button button = new Button();
            button.setId(id);
            row.append(button);
        }
        document.append(row);
        frame();
        StringBuilder ids = new StringBuilder();
        for (UIElement stop : document.focus().traversalOrder(row)) ids.append(stop.getId());
        document.remove(row);
        document.styles().removeStylesheet(sheet);
        return ids.toString();
    }
}
