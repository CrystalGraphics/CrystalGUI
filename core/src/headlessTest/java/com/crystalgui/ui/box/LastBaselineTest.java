package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code align-items: last baseline} in a flex row; the browser pages only cover it in grids. */
public class LastBaselineTest {

    @Test
    public void aRowLinesUpItsItemsLastBaselines() {
        UIDocument document = new UIDocument();
        ColumnBoxes.install(document);
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: last baseline;"
                + " align-self: flex-start; } .tall { width: 20px; height: 60px; } .line { height: 20px; }"
                + " .plain { width: 20px; height: 50px; }"));
        UIElement row = new UIElement().addClass("row");
        UIElement tall = new UIElement().addClass("tall");
        tall.append(new UIElement().addClass("line"));
        tall.append(new UIElement().addClass("line"));
        UIElement plain = new UIElement().addClass("plain");
        row.append(tall);
        row.append(plain);
        document.append(row);
        document.update(200f, 200f);

        // tall's last baseline is its second line's bottom, 40; plain has none, so its own bottom, 50
        assertEquals(10f, tall.box().y(), 0.5f);
        assertEquals(0f, plain.box().y(), 0.5f);
        assertEquals(70f, row.box().height(), 0.5f);
    }
}
