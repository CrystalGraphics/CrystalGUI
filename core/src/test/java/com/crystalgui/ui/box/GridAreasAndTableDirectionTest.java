package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Two things web stylesheets write: grid areas in either quote, and tables under a row flex-direction. */
public class GridAreasAndTableDirectionTest {

    private static UIDocument styled(String css, UIElement root) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.append(root);
        document.update(400, 300);
        return document;
    }

    @Test
    public void gridAreasTakeSingleQuotes() {
        UIElement grid = new UIElement().addClass("g"), head = new UIElement().addClass("h");
        grid.append(head);
        styled(".g { display: grid; width: 200px; grid-template-columns: 50px 1fr; grid-template-areas: 'h h'; }"
                + " .h { grid-area: h; height: 10px; }", grid);
        assertEquals(200f, head.box().width(), 0.5f);
    }

    @Test
    public void tableRowsStackUnderARowDirection() {
        UIElement table = new UIElement().addClass("t"), first = new UIElement().addClass("r"),
                second = new UIElement().addClass("r");
        for (UIElement row : new UIElement[] { first, second }) {
            row.append(new UIElement().addClass("c"));
            table.append(row);
        }
        styled("* { flex-direction: row; } .t { display: table; } .r { display: table-row; }"
                + " .c { display: table-cell; width: 20px; height: 10px; }", table);
        assertTrue(second.box().y() > first.box().y());
    }
}
