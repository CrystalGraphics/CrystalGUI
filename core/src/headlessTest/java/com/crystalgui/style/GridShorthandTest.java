package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code grid-template} and {@code grid} lay out as their longhands would. */
public class GridShorthandTest {

    private final UIElement[] cells = new UIElement[3];

    /** A 300 by 100 grid with three cells, styled by {@code css}. */
    private void lay(String css) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".g { display: grid; width: 300px; height: 100px; } " + css));
        UIElement grid = new UIElement().addClass("g");
        for (int i = 0; i < cells.length; i++) {
            cells[i] = new UIElement().addClass("c" + i);
            grid.append(cells[i]);
        }
        document.append(grid);
        document.update(400f, 200f);
    }

    private void assertBox(int cell, float x, float y, float width, float height) {
        assertEquals(x, cells[cell].box().x(), 0.5f);
        assertEquals(y, cells[cell].box().y(), 0.5f);
        assertEquals(width, cells[cell].box().width(), 0.5f);
        assertEquals(height, cells[cell].box().height(), 0.5f);
    }

    @Test
    public void rowsThenColumns() {
        lay(".g { grid-template: 40px 1fr / 100px 1fr; }");
        assertBox(0, 0, 0, 100, 40);
        assertBox(1, 100, 0, 200, 40);
        assertBox(2, 0, 40, 100, 60);
    }

    @Test
    public void areasCarryTheirRowsHeights() {
        lay(".g { grid-template: \"head head\" 30px \"side main\" 1fr / 100px 1fr; }"
                + " .c0 { grid-area: head; } .c1 { grid-area: side; } .c2 { grid-area: main; }");
        assertBox(0, 0, 0, 300, 30);
        assertBox(1, 0, 30, 100, 70);
        assertBox(2, 100, 30, 200, 70);
    }

    @Test
    public void autoFlowMakesTheTracksItNeeds() {
        lay(".g { grid: auto-flow 25px / 1fr 1fr; }");
        assertBox(1, 150, 0, 150, 25);
        assertBox(2, 0, 25, 150, 25);
        lay(".g { grid: 1fr / auto-flow 50px; }");
        assertBox(2, 100, 0, 50, 100);
    }

    /** One part that can't be read drops the whole declaration, and what was there stays. */
    @Test
    public void aBadPartDropsAllOfIt() {
        lay(".g { grid-template: 40px / 100px 1fr; grid-template: wide / 1fr; }");
        assertBox(1, 100, 0, 200, 40);
    }
}
