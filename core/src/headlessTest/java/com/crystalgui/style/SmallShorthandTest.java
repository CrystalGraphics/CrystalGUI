package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code inset}, the logical names, {@code place-*}, {@code flex-flow} and {@code grid-area}. */
public class SmallShorthandTest {

    private static Box child(String parent, String child) {
        UIDocument document = new UIDocument();
        ColumnBoxes.install(document);
        document.styles().addStylesheet(StyleSheet.parse(".p { width: 200px; height: 100px; " + parent + " } .c { " + child + " }"));
        UIElement box = new UIElement().addClass("p");
        UIElement inside = new UIElement().addClass("c");
        box.append(inside);
        document.append(box);
        document.update(400f, 400f);
        return inside.box();
    }

    @Test
    public void insetAndTheLogicalNames() {
        Box c = child("", "position: absolute; inset: 10px 20px;");
        assertEquals(20f, c.x(), 0.5f);
        assertEquals(10f, c.y(), 0.5f);
        assertEquals(160f, c.width(), 0.5f);
        assertEquals(80f, c.height(), 0.5f);
        c = child("", "inline-size: 40px; block-size: 20px; margin-inline-start: 5px; margin-block-start: 7px;");
        assertEquals(40f, c.width(), 0.5f);
        assertEquals(20f, c.height(), 0.5f);
        assertEquals(5f, c.x(), 0.5f);
        assertEquals(7f, c.y(), 0.5f);
    }

    @Test
    public void placeContentAndFlexFlow() {
        Box c = child("place-content: center; place-items: center;", "width: 20px; height: 10px;");
        assertEquals(90f, c.x(), 0.5f);
        assertEquals(45f, c.y(), 0.5f);
        c = child("flex-flow: row; justify-content: flex-end;", "width: 20px; height: 10px;");
        assertEquals(180f, c.x(), 0.5f);
    }

    @Test
    public void gridAreaByNameAndByLines() {
        String grid = "display: grid; grid-template-columns: 50px 150px; grid-template-rows: 30px 70px;"
                + " grid-template-areas: \"head head\" \"side main\";";
        Box c = child(grid, "grid-area: main;");
        assertEquals(50f, c.x(), 0.5f);
        assertEquals(30f, c.y(), 0.5f);
        assertEquals(150f, c.width(), 0.5f);
        c = child(grid, "grid-area: 1 / 1 / 2 / 3;");
        assertEquals(200f, c.width(), 0.5f);
        assertEquals(30f, c.height(), 0.5f);
    }

    @Test
    public void theLogicalBordersAreThePhysicalOnes() {
        Box c = child("", "width: 40px; height: 20px; border-inline-start: 3px solid red; border-block: 2px solid red;");
        assertEquals(3f, c.border().left, 0.5f);
        assertEquals(0f, c.border().right, 0.5f);
        assertEquals(2f, c.border().top, 0.5f);
        assertEquals(2f, c.border().bottom, 0.5f);
        c = child("", "width: 40px; height: 20px; border-style: solid; border-inline-width: 4px 6px;");
        assertEquals(4f, c.border().left, 0.5f);
        assertEquals(6f, c.border().right, 0.5f);
    }
}
