package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.joml.Vector2f;
import org.junit.Before;
import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.ColumnBoxes;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** CSS tables: one width for each column. Cells are sized by a child, so no font is needed. */
public class TableLayoutTest extends UiDocumentTestBase {

    private UIElement table;
    private UIElement[][] cells;
    private UIElement[][] content;

    @Before
    public void webBoxes() {
        ColumnBoxes.remove(document);
    }

    private void lay(String css, float[][] widths) {
        document.styles().addStylesheet(StyleSheet.parse(".scores { display: table; " + css + " }"
                + ".row { display: table-row; } .cell { display: table-cell; } .in { height: 20px; }"));
        table = new UIElement().addClass("scores");
        cells = new UIElement[widths.length][widths[0].length];
        content = new UIElement[widths.length][widths[0].length];
        for (int r = 0; r < widths.length; r++) {
            UIElement row = new UIElement().addClass("row");
            for (int c = 0; c < widths[r].length; c++) {
                cells[r][c] = new UIElement().addClass("cell");
                content[r][c] = new UIElement().addClass("in");
                content[r][c].getStyle().getLayoutGroup().width(widths[r][c]);
                cells[r][c].append(content[r][c]);
                row.append(cells[r][c]);
            }
            table.append(row);
        }
        document.append(table);
        document.update(400, 300);
    }

    private Vector2f inTable(UIElement cell) {
        return Box.originIn(cell.box(), table.box());
    }

    private void assertColumns(float... expected) {
        for (UIElement[] row : cells) {
            for (int c = 0; c < expected.length; c++) assertEquals("column " + c, expected[c], row[c].box().width(), 0.01f);
        }
    }

    @Test
    public void eachColumnIsAsWideAsItsWidestCell() {
        lay("width: auto;", new float[][] {{40f, 10f}, {20f, 90f}});
        assertColumns(40f, 90f);
        assertEquals(130f, table.box().width(), 0.01f);
        assertEquals(40f, table.box().height(), 0.01f);
        assertEquals(40f, inTable(cells[1][1]).x, 0.01f);
    }

    @Test
    public void aChangedCellResizesItsColumn() {
        lay("", new float[][] {{40f, 10f}, {20f, 90f}});
        content[1][1].getStyle().getLayoutGroup().width(30f);
        document.update(400, 300);
        assertColumns(40f, 30f);
        assertEquals(70f, table.box().width(), 0.01f);
    }

    @Test
    public void aTableWithAWidthSharesItByContent() {
        lay("width: 200px;", new float[][] {{10f, 30f}});
        assertColumns(50f, 150f);
    }

    @Test
    public void spacingSitsAroundEveryCell() {
        lay("border-spacing: 4px 6px;", new float[][] {{40f, 40f}, {40f, 40f}});
        assertEquals(4f, inTable(cells[0][0]).x, 0.01f);
        assertEquals(48f, inTable(cells[0][1]).x, 0.01f);
        assertEquals(92f, table.box().width(), 0.01f);
        assertEquals(58f, table.box().height(), 0.01f);
    }

    @Test
    public void captionsFootersAndCollapsedBordersTakeTheirPlaces() {
        lay("caption-side: bottom; border-collapse: collapse; border-spacing: 8px;",
                new float[][] {{40f, 40f}, {40f, 40f}});
        document.styles().addStylesheet(StyleSheet.parse(".cell { border: 2px solid red; }"
                + ".caption { display: table-caption; height: 10px; } .foot { display: table-footer-group; }"));
        UIElement caption = new UIElement().addClass("caption");
        UIElement foot = new UIElement().addClass("foot");
        UIElement footRow = new UIElement().addClass("row");
        UIElement footCell = new UIElement().addClass("cell");
        footCell.append(new UIElement().addClass("in"));
        footRow.append(footCell);
        foot.append(footRow);
        // Added first, shown last
        table.insertAt(0, foot);
        table.insertAt(0, caption);
        document.update(400, 300);
        assertEquals("each cell has half of the border between them", 42f, cells[0][0].box().width(), 0.01f);
        assertEquals(cells[0][0].box().width(), inTable(cells[0][1]).x - inTable(cells[0][0]).x, 0.01f);
        float bottom = table.children().get(3).box().y();
        assertEquals("the footer is below the last row", true, foot.box().y() > bottom);
        assertEquals("the caption is below the footer", true, caption.box().y() >= foot.box().y() + foot.box().height() - 0.01f);
    }

    @Test
    public void displayStillMeansWhatItDid() {
        lay("", new float[][] {{40f}});
        table.getStyle().getLayoutGroup().width(100f);
        document.styles().addStylesheet(StyleSheet.parse(".row { display: none; }"));
        document.update(400, 300);
        assertEquals(null, cells[0][0].box());
    }

    @Test
    public void anEmptyCellIsHiddenWhenAsked() {
        lay("empty-cells: hide;", new float[][] {{40f, 40f}});
        cells[0][1].remove(content[0][1]);
        document.update(400, 300);
        assertEquals(true, cells[0][1].box().layoutHidden);
        assertEquals(false, cells[0][0].box().layoutHidden);
    }
}
