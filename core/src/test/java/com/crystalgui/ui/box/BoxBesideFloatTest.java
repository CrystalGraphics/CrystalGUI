package com.crystalgui.ui.box;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BoxBesideFloatTest extends UiDocumentTestBase {

    @Test
    public void aBoxInALineStartsBesideAFloatAtEitherSide() {
        document.styles().addStylesheet(StyleSheet.parse(".block { display: block; width: 300px; } "
                + ".float { float: left; width: 50px; height: 40px; } .right { float: right; } "
                + ".item { display: inline-block; width: 20px; height: 10px; }"));
        UIElement block = new UIElement();
        block.addClass("block");
        UIElement floated = new UIElement();
        floated.addClass("float");
        UIElement item = new UIElement();
        item.addClass("item");
        block.append(floated);
        block.append(item);
        document.append(block);
        document.update(W, H);
        assertEquals(50f, item.box().x(), 0.5f);
        UIText text = new UIText("word");
        block.append(text);
        document.update(W, H);
        assertEquals(70f, text.box().x(), 0.5f);
        block.remove(text);

        floated.addClass("right");
        document.update(W, H);
        assertEquals(0f, item.box().x(), 0.5f);
        assertEquals(250f, floated.box().x(), 0.5f);
    }

    @Test
    public void linesFollowAFloatsShape() {
        document.styles().addStylesheet(StyleSheet.parse(".block { display: block; width: 300px; line-height: 10px; } "
                + ".float { float: left; width: 100px; height: 40px; shape-outside: polygon(0 0, 100% 100%, 0 100%); } "
                + ".item { display: inline-block; width: 250px; height: 10px; vertical-align: top; }"));
        UIElement block = new UIElement();
        block.addClass("block");
        UIElement floated = new UIElement();
        floated.addClass("float");
        block.append(floated);
        UIElement[] items = new UIElement[3];
        for (int i = 0; i < items.length; i++) {
            items[i] = new UIElement();
            items[i].addClass("item");
            block.append(items[i]);
        }
        document.append(block);
        document.update(W, H);
        // A line starts where the slope is at its bottom edge
        assertEquals(25f, items[0].box().x(), 1f);
        assertEquals(50f, items[1].box().x(), 1f);

        document.styles().addStylesheet(StyleSheet.parse(".float { shape-outside: circle(20px at 20px 20px); "
                + "shape-margin: 5px; }"));
        document.update(W, H);
        assertEquals("a circle grown by its margin", 44f, items[1].box().x(), 1f);

        document.styles().addStylesheet(StyleSheet.parse(".float { shape-margin: 0px; shape-image-threshold: 0.5; "
                + "shape-outside: linear-gradient(to right, black 60px, transparent 60px); }"));
        document.update(W, H);
        assertEquals("where a gradient is opaque", 60f, items[1].box().x(), 1f);
    }

    /** CSS paints a float over the backgrounds of the blocks after it, so the pointer finds it there. */
    @Test
    public void aFloatIsOverALaterBlocksBackground() {
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.styles().addStylesheet(StyleSheet.parse("body { margin: 0; } "
                + ".float { float: left; width: 50px; height: 40px; } .block { height: 40px; background: red; }"));
        UIElement floated = new UIElement();
        floated.addClass("float");
        UIElement block = new UIElement();
        block.addClass("block");
        document.append(floated);
        document.append(block);
        document.update(W, H);
        assertEquals(floated, document.boxes().hitTest(10f, 10f).node());
        assertEquals(block, document.boxes().hitTest(100f, 10f).node());
    }

    /** A float of an earlier block pushes later blocks' lines aside, until they are past it. */
    @Test
    public void linesFlowRoundAnEarlierBlocksFloat() {
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.styles().addStylesheet(StyleSheet.parse("body, .page { margin: 0; } .page { width: 300px; } "
                + ".float { float: left; width: 50px; height: 15px; } "
                + ".item { display: inline-block; width: 100px; height: 10px; vertical-align: top; } "
                + ".block { line-height: 10px; font-size: 10px; }"));
        UIElement page = new UIElement();
        page.addClass("page");
        UIElement first = new UIElement();
        UIElement floated = new UIElement();
        floated.addClass("float");
        first.append(floated);
        UIElement block = new UIElement();
        block.addClass("block");
        UIElement[] items = new UIElement[6];
        for (int i = 0; i < items.length; i++) {
            items[i] = new UIElement();
            items[i].addClass("item");
            block.append(items[i]);
        }
        page.append(first);
        page.append(block);
        document.append(page);
        document.update(W, H);
        assertEquals("beside the float", 50f, items[0].box().x(), 0.5f);
        assertEquals("two to a line there", 50f, items[2].box().x(), 0.5f);
        assertEquals("past it", 0f, items[4].box().x(), 0.5f);
    }

    /** A web table's cell forms lines, so an auto table takes the room beside a float. */
    @Test
    public void aTableBesideAFloatFillsWhatIsLeft() {
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.styles().addStylesheet(StyleSheet.parse("body, .page { margin: 0; } .page { width: 300px; } "
                + ".table { display: table; border-spacing: 0; } .row { display: table-row; } "
                + ".cell { display: table-cell; } .float { float: left; width: 100px; height: 100px; } "
                + ".item { display: inline-block; width: 150px; height: 50px; vertical-align: bottom; }"));
        UIElement page = new UIElement(), floated = new UIElement(), table = new UIElement();
        UIElement row = new UIElement(), cell = new UIElement();
        page.addClass("page");
        floated.addClass("float");
        table.addClass("table");
        row.addClass("row");
        cell.addClass("cell");
        for (int i = 0; i < 2; i++) {
            UIElement item = new UIElement();
            item.addClass("item");
            cell.append(item);
        }
        row.append(cell);
        table.append(row);
        page.append(floated);
        page.append(table);
        document.append(page);
        document.update(W, H);
        assertEquals("beside the float", 100f, table.box().x(), 0.5f);
        assertEquals("all that is left", 200f, table.box().width(), 0.5f);
    }

    /** A shrink-to-fit box is as wide as its right float and the line beside it together. */
    @Test
    public void aShrunkBoxHasRoomForARightFloatAndItsLine() {
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.styles().addStylesheet(StyleSheet.parse("body { margin: 0; } .shrunk { float: left; } "
                + ".float { float: right; width: 100px; height: 40px; } "
                + ".item { display: inline-block; width: 100px; height: 40px; vertical-align: top; }"));
        UIElement shrunk = new UIElement(), floated = new UIElement(), item = new UIElement();
        shrunk.addClass("shrunk");
        floated.addClass("float");
        item.addClass("item");
        shrunk.append(floated);
        shrunk.append(item);
        document.append(shrunk);
        document.update(W, H);
        assertEquals(200f, shrunk.box().width(), 0.5f);
        assertEquals(0f, item.box().y(), 0.5f);
    }

    /** A float in a paragraph's own line hangs out of it: what follows the paragraph starts beside it. */
    @Test
    public void aFloatInALineBelongsToTheFormattingContext() {
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.styles().addStylesheet(StyleSheet.parse(".page { display: flow-root; width: 300px; line-height: 20px; font-size: 10px; } "
                + ".float { float: left; width: 50px; height: 70px; } .block { display: block; } .item { display: inline-block; width: 20px; height: 10px; }"));
        UIElement page = new UIElement(), first = new UIElement(), second = new UIElement(), after = new UIElement(), floated = new UIElement();
        page.addClass("page");
        first.addClass("block");
        second.addClass("block");
        floated.addClass("float");
        first.append(floated);
        first.append(new UIText("one"));
        after.addClass("item");
        second.append(after);
        page.append(first);
        page.append(second);
        document.append(page);
        document.update(W, H);
        assertEquals("as tall as its line", 20f, first.box().height(), 0.5f);
        assertEquals(20f, second.box().y(), 0.5f);
        assertEquals("beside the float", 50f, after.box().x(), 0.5f);
        assertEquals("which the page holds", 70f, page.box().height(), 0.5f);
    }
}
