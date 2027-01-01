package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.widget.control.TextField;
import org.joml.Vector2f;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VerticalWritingLayoutTest extends UiDocumentTestBase {

    private UIElement element(UIElement parent, String cls) {
        UIElement element = new UIElement();
        element.addClass(cls);
        parent.append(element);
        return element;
    }

    private static String rect(UIElement e) {
        Box box = e.box();
        return (int) box.x() + "," + (int) box.y() + " " + (int) box.width() + "x" + (int) box.height();
    }

    private static final String SHEET = ".page { display: block; width: 300px; } "
            + ".v { display: block; writing-mode: vertical-rl; height: 100px; } "
            + ".lr { writing-mode: vertical-lr; } "
            + ".line { display: block; width: 20px; height: 40px; } "
            + ".after { display: block; height: 10px; }";

    @Test
    public void aVerticalFieldIsMeasuredAndClickedAlongItsLine() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".field { writing-mode: vertical-rl; width: 20px; height: 200px; position: absolute; }"));
        TextField field = new TextField().setText("abcdef");
        field.addClass("field");
        document.append(field);
        document.update(W, H);
        assertEquals("the line starts at the top", 0, field.indexAt(field.box().inLines(10f, 0f).x));
        assertEquals("and runs down", 6, field.indexAt(field.box().inLines(10f, 199f).x));
        Vector2f back = field.box().fromLines(field.box().inLines(3f, 40f).x, field.box().inLines(3f, 40f).y);
        assertEquals(3f, back.x, 0.01f);
        assertEquals(40f, back.y, 0.01f);
    }

    @Test
    public void blocksStackAcrossAndTheBoxIsAsWideAsTheyAre() {
        document.styles().addStylesheet(StyleSheet.parse(SHEET));
        UIElement page = element(document, "page");
        UIElement vertical = element(page, "v");
        UIElement first = element(vertical, "line");
        UIElement second = element(vertical, "line");
        UIElement after = element(page, "after");
        document.update(800f, 600f);
        assertEquals("0,0 300x100", rect(vertical));
        assertEquals("280,0 20x40", rect(first));
        assertEquals("260,0 20x40", rect(second));
        assertEquals("0,100 300x10", rect(after));
        vertical.addClass("lr");
        document.update(800f, 600f);
        assertEquals("0,0 20x40", rect(first));
        assertEquals("20,0 20x40", rect(second));
    }

    @Test
    public void aBoxSizedByItsContentAndBackToHorizontal() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".row { display: flex; flex-direction: row; align-items: flex-start; } "
                        + ".v { display: block; } .up { writing-mode: vertical-lr; } "
                        + ".line { display: block; width: 20px; height: 40px; }"));
        UIElement row = element(document, "row");
        UIElement box = element(row, "v");
        element(box, "line");
        UIElement second = element(box, "line");
        UIElement next = element(row, "line");
        box.addClass("up");
        document.update(800f, 600f);
        assertEquals("0,0 40x40", rect(box));
        assertEquals("20,0 20x40", rect(second));
        assertEquals("40,0 20x40", rect(next));
        box.removeClass("up");
        document.update(800f, 600f);
        assertEquals("0,0 20x80", rect(box));
        assertEquals("0,40 20x40", rect(second));
        assertEquals("20,0 20x40", rect(next));
    }

    @Test
    public void combinedTextTakesOneEmOfItsLine() {
        document.styles().addStylesheet(StyleSheet.parse(".v { display: block; writing-mode: vertical-rl; height: 100px; "
                + "font-size: 20px; } .v text { font-size: 20px; } .day { display: inline; text-combine-upright: all; }"));
        UIElement vertical = element(document, "v");
        UIText day = new UIText("1234");
        day.addClass("day");
        vertical.append(day);
        document.update(800f, 600f);
        Box box = day.box();
        assertEquals(20f, box.width(), 0.5f);
        assertTrue(box.height() >= 20f && box.height() < 40f);
    }

    @Test
    public void anItemOfAVerticalLineStandsWhereItIsSeen() {
        document.styles().addStylesheet(StyleSheet.parse(".v { display: block; writing-mode: vertical-rl; height: 200px; "
                + "width: 60px; padding: 0 8px; } .v text { display: inline; font-size: 20px; } "
                + ".v .day { text-combine-upright: all; }"));
        UIElement vertical = element(document, "v");
        UIText before = new UIText("ab"), day = new UIText("12");
        day.addClass("day");
        vertical.append(before);
        vertical.append(day);
        document.update(800f, 600f);
        Box box = day.box();
        assertEquals("against the right, where vertical-rl starts", 60f - 8f, box.x() + box.width(), 0.5f);
        assertTrue("below what is before it, at " + box.y(), box.y() >= 15f);
    }

    @Test
    public void theWholeDocumentCanBeVertical() {
        document.styles().addStylesheet(StyleSheet.parse(":root { writing-mode: vertical-rl; } "
                + ".page { display: block; width: 100px; } .line { display: block; block-size: 20px; }"));
        UIElement page = element(document, "page");
        UIElement line = element(page, "line");
        document.update(800f, 600f);
        assertEquals("700,0 100x600", rect(page));
        assertEquals("80,0 20x600", rect(line));
    }

    /** An auto height depends on the box inside it, so its last layout is no limit on a line. */
    @Test
    public void underAnAutoHeightALineIsAsLongAsTheScreen() {
        document.styles().addStylesheet(StyleSheet.parse(".page { display: block; width: 300px; } "
                + ".v { display: flex; flex-direction: row; flex-wrap: wrap; writing-mode: vertical-rl; } "
                + ".line { display: block; width: 20px; height: 40px; } .capped { max-height: 100px; }"));
        UIElement page = element(document, "page");
        UIElement vertical = element(page, "v");
        element(vertical, "line");
        document.update(800f, 600f);
        assertEquals("0,0 300x40", rect(vertical));
        element(vertical, "line");
        UIElement third = element(vertical, "line");
        document.update(800f, 600f);
        assertEquals("0,0 300x120", rect(vertical));
        page.addClass("capped");
        element(vertical, "line");
        document.update(800f, 600f);
        assertEquals("two to a column", 0f, third.box().y(), 0.5f);
    }

    /** A box its parent does not contain is laid out in the one that does, whichever way that one's lines run. */
    @Test
    public void anAbsoluteBoxLeavesAVerticalParent() {
        document.styles().addStylesheet(StyleSheet.parse(".page { display: block; width: 300px; height: 200px; } "
                + ".v { display: block; position: static; writing-mode: vertical-rl; height: 100px; } "
                + ".out { display: block; position: absolute; } .corner { right: 10px; bottom: 0; } "
                + ".line { display: block; width: 20px; height: 40px; }"));
        UIElement page = element(document, "page");
        UIElement vertical = element(page, "v");
        element(vertical, "line");
        UIElement corner = element(vertical, "out");
        corner.addClass("corner");
        element(corner, "line");
        element(corner, "line");
        UIElement stays = element(vertical, "out");
        element(stays, "line");
        document.update(800f, 600f);
        assertEquals("250,160 40x40", rect(corner));
        assertEquals("20,0 20x40", rect(corner.children().get(0)));
        assertEquals("where the flow would have put it", "260,0 20x40", rect(stays));
    }

    @Test
    public void linesThatStackLeftwardsScrollToNegativeOffsets() {
        document.styles().addStylesheet(StyleSheet.parse(".v { display: block; writing-mode: vertical-rl; "
                + "width: 100px; height: 50px; overflow: hidden; } .line { display: block; width: 40px; height: 40px; }"));
        UIElement scroller = element(document, "v");
        UIElement first = element(scroller, "line");
        for (int i = 1; i < 5; i++) element(scroller, "line");
        document.update(800f, 600f);
        assertEquals("starts at its right edge", "60,0 40x40", rect(first));
        assertEquals(-100f, scroller.box().minScrollLeft(), 0.5f);
        assertEquals(0f, scroller.box().maxScrollLeft(), 0f);
        scroller.box().setScroll(-60f, 0f);
        assertEquals(-60f, scroller.scrollLeft(), 0f);
        document.update(800f, 600f);
        assertEquals(-60f, scroller.scrollLeft(), 0f);
        scroller.box().setScroll(-500f, 0f);
        assertEquals(-100f, scroller.scrollLeft(), 0f);
    }

    /** The view's own bar covers the whole way, its thumb at the right to begin with. */
    @Test
    public void aScrollerViewsThumbStartsAtTheRight() {
        document.styles().addStylesheet(StyleSheet.parse(".v { writing-mode: vertical-rl; width: 100px; height: 80px; "
                + "overflow: scroll; } .line { display: block; width: 40px; height: 40px; flex-shrink: 0; }"));
        ScrollerView view = new ScrollerView();
        view.addClass("v");
        document.append(view);
        for (int i = 0; i < 5; i++) element(view, "line");
        document.frame(0f, 800f, 600f);
        document.frame(0f, 800f, 600f);
        assertEquals(1f, view.horizontalScroller().getValue(), 0.01f);
        view.setScroll(view.box().minScrollLeft(), 0f);
        document.frame(0f, 800f, 600f);
        document.frame(0f, 800f, 600f);
        assertEquals(0f, view.horizontalScroller().getValue(), 0.01f);
    }

    /** A pass that sizes a box says width and height as on the screen, whichever way the box is turned. */
    @Test
    public void aCalculatedHeightIsTheScreensHeight() {
        document.styles().addStylesheet(StyleSheet.parse(".page { display: block; width: 300px; } "
                + ".v { display: block; writing-mode: vertical-rl; height: calc-size(auto, size + 10px); } "
                + ".line { display: block; width: 20px; height: 40px; }"));
        UIElement vertical = element(element(document, "page"), "v");
        element(vertical, "line");
        document.update(800f, 600f);
        assertEquals("0,0 300x50", rect(vertical));
    }
}
