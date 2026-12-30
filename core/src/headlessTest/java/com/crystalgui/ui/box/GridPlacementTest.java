package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Where CSS grid puts items, and how wide the tracks it sizes itself are. */
public class GridPlacementTest {

    /** The box of a grid's first child, under {@code grid} and {@code item}; the child holds two 40px blocks that wrap. */
    private static Box item(String grid, String item) {
        UIDocument document = new UIDocument();
        ColumnBoxes.install(document);
        document.styles().addStylesheet(StyleSheet.parse("#g { display: grid; width: 400px; " + grid + " } #i { " + item
                + " } .words { flex-direction: row; flex-wrap: wrap; } .word { width: 40px; height: 10px; }"));
        UIElement container = named("g");
        UIElement child = named("i");
        UIElement words = new UIElement().addClass("words");
        words.append(new UIElement().addClass("word"));
        words.append(new UIElement().addClass("word"));
        child.append(words);
        container.append(child);
        document.append(container);
        document.update(800f, 600f);
        return child.box();
    }

    private static UIElement named(String id) {
        UIElement element = new UIElement();
        element.setId(id);
        return element;
    }

    private static void at(float x, float width, Box box) {
        assertEquals("x", x, box.x(), 0.5f);
        assertEquals("width", width, box.width(), 0.5f);
    }

    @Test
    public void negativeLinesCountFromTheEnd() {
        String three = "grid-template-columns: 100px 100px 100px;";
        at(0, 300, item(three, "grid-column: 1 / -1;"));
        at(200, 100, item(three, "grid-column: -2 / -1;"));
        at(0, 300, item("grid-template-columns: repeat(3, 100px);", "grid-column: 1 / -1;"));
    }

    @Test
    public void aLoneAreaNameFillsTheArea() {
        at(0, 300, item("grid-template-columns: 100px 100px 100px; grid-template-areas: \"top top top\" \"a b c\";",
                "grid-column: top;"));
    }

    @Test
    public void anFrColumnFitsItsContentUnlessTheItemSaysLess() {
        String narrow = "width: 60px; grid-template-columns: 1fr 1fr;";
        at(0, 40, item(narrow, "min-width: auto;"));
        at(0, 30, item(narrow, "min-width: 0;"));
    }

    @Test
    public void anAutoColumnIsAsWideAsItsContent() {
        String columns = "grid-template-columns: 100px auto 1fr;";
        at(100, 80, item(columns, "grid-column: 2;"));
    }

    @Test
    public void anAutoColumnTakesWhatIsLeft() {
        at(0, 400, item("", ""));
        at(0, 400, item("grid-template-rows: 40px;", ""));
        at(100, 300, item("grid-template-columns: 100px auto;", "grid-column: 2;"));
    }

    @Test
    public void anImplicitColumnOfASetSizeIsNotStretched() {
        at(0, 40, item("grid-auto-columns: 40px;", ""));
        at(100, 40, item("grid-template-columns: 100px; grid-auto-columns: 40px;", "grid-column: 2;"));
    }

    @Test
    public void onlyAutoRowsStretch() {
        Box box = item("height: 200px; grid-template-rows: min-content auto;", "grid-row: 1;");
        assertEquals("a min-content row keeps its content's height", 10f, box.height(), 0.5f);
        box = item("height: 200px; grid-template-rows: max-content auto;", "grid-row: 1;");
        assertEquals(10f, box.height(), 0.5f);
        box = item("height: 200px; grid-template-rows: 30px auto;", "grid-row: 2;");
        assertEquals(170f, box.height(), 0.5f);
    }
}
