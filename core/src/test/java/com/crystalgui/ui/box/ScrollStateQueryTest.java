package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @container scroll-state()}: rules that follow how far a container can scroll and which way it went. */
public class ScrollStateQueryTest extends UiDocumentTestBase {

    private UIElement scroller;
    private UIElement hint;

    private void arrange(String css) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".s { width: 100px; height: 100px; overflow: auto; container-type: scroll-state; }"
                + ".tall { height: 300px; width: 50px; } .hint { width: 10px; height: 5px; }" + css));
        scroller = new UIElement().addClass("s");
        hint = new UIElement().addClass("hint");
        scroller.append(hint);
        scroller.append(new UIElement().addClass("tall"));
        document.append(scroller);
        document.update(400, 300);
    }

    @Test
    public void scrollableFollowsHowFarTheContainerCanStillScroll() {
        arrange("@container scroll-state(scrollable: bottom) { .hint { width: 20px; } }"
                + "@container scroll-state(scrollable: top) { .hint { height: 9px; } }");
        assertEquals("content below: scrollable bottom", 20f, hint.box().width(), 0.01f);
        assertEquals("at the top: not scrollable top", 5f, hint.box().height(), 0.01f);
        scroller.scrollTo(0f, 100000f);
        document.update(400, 300);
        assertEquals("at the bottom", 10f, hint.box().width(), 0.01f);
        assertEquals("and can go back up", 9f, hint.box().height(), 0.01f);
    }

    @Test
    public void scrolledNamesTheWayItLastWent() {
        arrange("@container scroll-state(scrolled: bottom) { .hint { width: 30px; } }"
                + "@container scroll-state(scrolled: top) { .hint { width: 40px; } }");
        assertEquals("not scrolled yet", 10f, hint.box().width(), 0.01f);
        scroller.scrollTo(0f, 50f);
        document.update(400, 300);
        assertEquals("down", 30f, hint.box().width(), 0.01f);
        scroller.scrollTo(0f, 10f);
        document.update(400, 300);
        assertEquals("then up", 40f, hint.box().width(), 0.01f);
    }

    @Test
    public void notAndAndCombineScrollStateQueries() {
        arrange("@container scroll-state(scrollable: bottom) and scroll-state(scrollable: x) { .hint { width: 55px; } }"
                + "@container scroll-state(scrollable: bottom) or scroll-state(scrollable: x) { .hint { height: 8px; } }"
                + "@container not scroll-state(scrollable: top) { .hint { opacity: 0.5; } }");
        assertEquals("and: it cannot scroll across", 10f, hint.box().width(), 0.01f);
        assertEquals("or: it can scroll down", 8f, hint.box().height(), 0.01f);
        assertEquals("not: it cannot scroll up", 0.5f, hint.computedStyle().get(
                com.crystalgui.style.property.StylePropertyRegistry.OPACITY), 0.01f);
    }

    @Test
    public void stuckAndSnappedAskTheStickyAndSnapState() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".s { width: 100px; height: 100px; overflow: auto; scroll-snap-type: y mandatory; }"
                + ".bar { position: sticky; top: 0; height: 20px; container-type: scroll-state; }"
                + ".page { height: 100px; scroll-snap-align: start; container-type: scroll-state; }"
                + ".in { width: 10px; height: 5px; }"
                + "@container scroll-state(stuck: top) { .bar .in { width: 31px; } }"
                + "@container scroll-state(snapped: y) { .page .in { width: 32px; } }"));
        UIElement s = new UIElement().addClass("s");
        UIElement bar = new UIElement().addClass("bar");
        UIElement barIn = new UIElement().addClass("in");
        bar.append(barIn);
        UIElement p1 = new UIElement().addClass("page"), p2 = new UIElement().addClass("page");
        UIElement in1 = new UIElement().addClass("in"), in2 = new UIElement().addClass("in");
        p1.append(in1);
        p2.append(in2);
        s.append(bar);
        s.append(p1);
        s.append(p2);
        document.append(s);
        document.update(400, 300);
        // The mandatory snap rests on the first page, below the bar: the bar is held at the top, the page is snapped
        document.update(400, 300);
        assertEquals("held off its place by the top edge", 31f, barIn.box().width(), 0.01f);
        assertEquals("the page it rests on is snapped", 32f, in1.box().width(), 0.01f);
        assertEquals("the other is not", 10f, in2.box().width(), 0.01f);
        s.scrollTo(0f, 100000f);
        document.update(400, 300);
        document.update(400, 300);
        assertEquals("it rests on the last page now", 32f, in2.box().width(), 0.01f);
        assertEquals("and no longer on the first", 10f, in1.box().width(), 0.01f);
    }
}
