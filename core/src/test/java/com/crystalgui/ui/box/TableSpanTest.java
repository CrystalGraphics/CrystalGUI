package com.crystalgui.ui.box;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Cells over several columns and rows of a web table. What each should measure is what Chrome measured. */
public class TableSpanTest extends UiDocumentTestBase {

    private static final class Cell extends UIElement {
        private final int columns, rows;

        Cell(int columns, int rows, float width, float height) {
            this.columns = columns;
            this.rows = rows;
            addClass("cell");
            UIElement in = new UIElement();
            in.getStyle().getLayoutGroup().width(width).height(height);
            append(in);
        }

        @Override
        public int columnSpan() {
            return columns;
        }

        @Override
        public int rowSpan() {
            return rows;
        }
    }

    private void lay(String css, Cell[]... rows) {
        document.styles().addStylesheet(StyleSheet.parse(".table { display: table; border-spacing: 2px; " + css + " }"
                + ".row { display: table-row; } .cell { display: table-cell; vertical-align: top; }"));
        UIElement page = new UIElement(), table = new UIElement().addClass("table");
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        for (Cell[] cells : rows) {
            UIElement row = new UIElement().addClass("row");
            for (Cell cell : cells) row.append(cell);
            table.append(row);
        }
        page.append(table);
        document.append(page);
        document.update(400, 300);
    }

    private static void sits(String what, UIElement cell, float x, float width, float height) {
        assertEquals(what + "'s left", x, cell.box().x(), 0.02f);
        assertEquals(what + "'s width", width, cell.box().width(), 0.02f);
        assertEquals(what + "'s height", height, cell.box().height(), 0.02f);
    }

    @Test
    public void aCellOverTwoColumnsIsAsWideAsBoth() {
        Cell wide = new Cell(2, 1, 20f, 10f), a = new Cell(1, 1, 40f, 10f), b = new Cell(1, 1, 60f, 10f);
        lay("", new Cell[] {wide}, new Cell[] {a, b});
        sits("the wide one", wide, 0f, 102f, 10f);
        sits("the second below", b, 42f, 60f, 10f);
    }

    @Test
    public void aWiderOneWidensItsColumnsByWhatTheyHold() {
        Cell wide = new Cell(2, 1, 202f, 10f), a = new Cell(1, 1, 40f, 10f), b = new Cell(1, 1, 60f, 10f);
        lay("", new Cell[] {wide}, new Cell[] {a, b});
        sits("the first", a, 0f, 80f, 10f);
        sits("the second", b, 82f, 120f, 10f);
    }

    @Test
    public void aCellOverTwoRowsPushesTheNextRowsCellsAlong() {
        Cell tall = new Cell(1, 2, 30f, 62f), a = new Cell(1, 1, 40f, 10f), b = new Cell(1, 1, 40f, 20f);
        lay("", new Cell[] {tall, a}, new Cell[] {b});
        sits("the tall one", tall, 0f, 30f, 62f);
        sits("beside it", a, 32f, 40f, 20f);
        sits("and below that", b, 32f, 40f, 40f);
    }

    @Test
    public void aColumnNoCellHasAloneTakesNoRoom() {
        Cell wide = new Cell(3, 1, 50f, 10f), a = new Cell(1, 1, 20f, 10f), after = new Cell(1, 1, 30f, 10f);
        lay("", new Cell[] {wide}, new Cell[] {a, after});
        sits("the one below", after, 22f, 30f, 10f);
        sits("the wide one", wide, 0f, 52f, 10f);
    }

    @Test
    public void aFixedTableSharesASpanEvenly() {
        Cell wide = new Cell(2, 1, 10f, 10f), last = new Cell(1, 1, 10f, 10f), a = new Cell(1, 1, 90f, 10f), b = new Cell(1, 1, 10f, 10f),
                c = new Cell(1, 1, 10f, 10f);
        lay("table-layout: fixed; width: 308px;", new Cell[] {wide, last}, new Cell[] {a, b, c});
        sits("the first", a, 0f, 100f, 10f);
        sits("the third", c, 204f, 100f, 10f);
    }
}
