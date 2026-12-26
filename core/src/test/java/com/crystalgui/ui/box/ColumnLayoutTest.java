package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** CSS multi-column over whole children. */
public class ColumnLayoutTest extends UiDocumentTestBase {

    private UIElement list;
    private UIElement[] items;

    private void lay(String css, int count) {
        lay("column-gap: 20px; ", css, count);
    }

    private void lay(String gap, String css, int count) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".list { width: 320px; " + gap + css + " } .item { height: 30px; }"));
        list = new UIElement().addClass("list");
        items = new UIElement[count];
        for (int i = 0; i < count; i++) list.append(items[i] = new UIElement().addClass("item"));
        document.append(list);
        document.update(400, 300);
    }

    private void assertAt(int item, float x, float y) {
        assertEquals("x of " + item, x, items[item].box().x(), 0.01f);
        assertEquals("y of " + item, y, items[item].box().y(), 0.01f);
    }

    @Test
    public void childrenBalanceAcrossTheColumns() {
        lay("column-count: 3;", 7);
        assertEquals(93.333f, items[0].box().width(), 0.01f);
        assertAt(0, 0f, 0f);
        assertAt(2, 0f, 60f);
        assertAt(3, 113.333f, 0f);
        assertAt(6, 226.666f, 0f);
        assertEquals(90f, list.box().height(), 0.01f);
    }

    @Test
    public void aWidthChoosesTheCount() {
        lay("columns: auto 100px;", 4);
        assertEquals(150f, items[0].box().width(), 0.01f);
        assertAt(2, 170f, 0f);
        assertEquals(60f, list.box().height(), 0.01f);
    }

    @Test
    public void aBreakStartsAColumnAndASpannerCrossesThemAll() {
        lay("column-count: 2;", 4);
        document.styles().addStylesheet(StyleSheet.parse(
                ".item.next { break-before: column; } .item.wide { column-span: all; height: 10px; }"));
        items[1].addClass("next");
        items[2].addClass("wide");
        document.update(400, 300);
        assertAt(1, 170f, 0f);
        assertAt(2, 0f, 30f);
        assertEquals(320f, items[2].box().width(), 0.01f);
        assertAt(3, 0f, 40f);
        assertEquals(70f, list.box().height(), 0.01f);
    }

    @Test
    public void aPlainGapSetsTheGapBetweenColumns() {
        lay("gap: 20px; ", "column-count: 2;", 2);
        // two columns of 150 and a 20px gap
        assertAt(1, 170, 0);
    }

    @Test
    public void aTrackMayBeACalcMixingAPercentageAndALength() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".g { display: grid; width: 400px; grid-template-columns: calc(30% + 10px) minmax(calc(10% + 5px), 1fr); }"
                + ".c { height: 10px; }"));
        UIElement g = new UIElement().addClass("g");
        UIElement a = new UIElement().addClass("c");
        UIElement b = new UIElement().addClass("c");
        g.append(a);
        g.append(b);
        document.append(g);
        document.update(800, 600);
        assertEquals("30% of 400 and 10px", 130f, a.box().width(), 0.5f);
        assertEquals("the rest", 270f, b.box().width(), 0.5f);
    }
}
