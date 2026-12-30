package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code order} moves a flex item without moving its element, and follows a change. */
public class FlexOrderTest {

    @Test
    public void itemsAreLaidAndHitInOrder() {
        UIDocument document = new UIDocument();
        ColumnBoxes.install(document);
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; } .i { width: 20px; height: 10px; }"
                + " .last { order: 2; } .first { order: -1; }"));
        UIElement row = new UIElement().addClass("row");
        UIElement a = new UIElement().addClass("i");
        UIElement b = new UIElement().addClass("i");
        UIElement c = new UIElement().addClass("i");
        row.append(a);
        row.append(b);
        row.append(c);
        document.append(row);
        document.update(200f, 100f);
        assertEquals(0f, a.box().x(), 0.5f);

        a.addClass("last");
        c.addClass("first");
        document.update(200f, 100f);
        assertEquals(0f, c.box().x(), 0.5f);
        assertEquals(20f, b.box().x(), 0.5f);
        assertEquals(40f, a.box().x(), 0.5f);
        assertSame(a.box(), document.boxes().hitTest(45f, 5f));
        assertEquals("the elements stay where they were", 0, row.children().indexOf(a));

        a.removeClass("last");
        c.removeClass("first");
        document.update(200f, 100f);
        assertEquals(0f, a.box().x(), 0.5f);
        assertEquals(40f, c.box().x(), 0.5f);
    }
}
