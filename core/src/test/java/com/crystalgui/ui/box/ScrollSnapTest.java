package com.crystalgui.ui.box;

import com.crystalgui.testsupport.ColumnBoxes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.visual.scroll.ScrollSnapAlign;
import com.crystalgui.style.property.visual.scroll.ScrollSnapType;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;

/** {@code scroll-snap-type} and {@code scroll-snap-align}: where a scroll ends up. */
public class ScrollSnapTest extends UiDocumentTestBase {

    /** Five 100px cards across a 150px view, styled by {@code css}. */
    private <T extends UIElement> T strip(T view, String css) {
        document.styles().addStylesheet(StyleSheet.parse(".view { width: 150px; height: 40px; flex-direction: row;"
                + " overflow: hidden; scroll-behavior: auto; scroll-snap-type: x mandatory; }"
                + " .view::part(content) { display: flex; flex-direction: row; } .card { width: 100px; height: 40px; } " + css));
        view.addClass("view");
        for (int i = 0; i < 5; i++) view.append(new UIElement().addClass("card"));
        document.append(view);
        frame();
        return view;
    }

    /** A relative scroll to {@code left}, as a wheel makes. */
    private static float after(UIElement view, float left) {
        view.scrollBy(left - view.scrollLeft(), 0f);
        return view.scrollLeft();
    }

    @Test
    public void aShortScrollStillReachesTheNextPoint() {
        UIElement view = strip(new UIElement(), ".card { scroll-snap-align: start; }");
        assertEquals(100f, after(view, 20f), 0.5f);
        assertEquals(200f, after(view, 120f), 0.5f);
        assertEquals(100f, after(view, 180f), 0.5f);     // back: the point behind, not the nearer one ahead
        assertEquals(350f, after(view, 900f), 0.5f);     // the end is as far as it goes
    }

    @Test
    public void theEdgeSaysWhereThePointIs() {
        UIElement view = strip(new UIElement(), ".card { scroll-snap-align: center; }");
        assertEquals(75f, after(view, 10f), 0.5f);      // 100 + 50 - 75
    }

    @Test
    public void proximityOnlyCatchesWhatLandsNear() {
        UIElement view = strip(new UIElement(), ".view { scroll-snap-type: x proximity; width: 90px; }"
                + " .card { scroll-snap-align: start; }");
        assertEquals(50f, after(view, 50f), 0.5f);
        assertEquals(100f, after(view, 85f), 0.5f);
    }

    @Test
    public void noTypeNoSnapping() {
        UIElement view = strip(new UIElement(), ".view { scroll-snap-type: none; } .card { scroll-snap-align: start; }");
        assertEquals(20f, after(view, 20f), 0.5f);
    }

    @Test
    public void aScrollerViewsTargetSnapsToo() {
        ColumnBoxes.remove(document);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        ScrollerView view = strip(new ScrollerView(), ".card { scroll-snap-align: start; }");
        view.setScroll(70f, 0f);
        frame();
        assertEquals(100f, view.scrollLeft(), 0.5f);
    }

    @Test
    public void aScrollToGoesToTheNearestPoint() {
        UIElement view = strip(new UIElement(), ".card { scroll-snap-align: start; }");
        view.scrollTo(20f, 0f);
        assertEquals(0f, view.scrollLeft(), 0.5f);
        view.scrollTo(180f, 0f);
        assertEquals(200f, view.scrollLeft(), 0.5f);
    }

    @Test
    public void aStopCannotBePassed() {
        UIElement view = strip(new UIElement(), ".card { scroll-snap-align: start; scroll-snap-stop: always; }");
        assertEquals(100f, after(view, 340f), 0.5f);     // one card, however hard the flick
        view.scrollTo(340f, 0f);
        assertEquals(350f, view.scrollLeft(), 0.5f);     // a scrollTo is not a flick
    }

    @Test
    public void paddingAndMarginMoveThePoints() {
        UIElement view = strip(new UIElement(), ".view { scroll-padding-left: 10px; }"
                + " .card { scroll-snap-align: start; scroll-margin-left: 5px; }");
        assertEquals(85f, after(view, 20f), 0.5f);       // 100 - 10 - 5
    }

    @Test
    public void aSnappedViewFollowsItsCard() {
        UIElement view = strip(new UIElement(), ".card { scroll-snap-align: start; } .wide { width: 160px; }");
        view.scrollTo(200f, 0f);
        view.composedChildren().get(0).addClass("wide");
        frame();
        assertEquals(260f, view.scrollLeft(), 0.5f);     // the third card, 60px further on
    }

    @Test
    public void goingToAnotherElementAfterALayoutIsASmoothScroll() {
        UIElement view = strip(new UIElement(), ".view { scroll-behavior: smooth; scroll-duration: 1s; }"
                + " .card { scroll-snap-align: start; } .gone { display: none; } .wide { width: 160px; }");
        view.scrollTo(100f, 0f);
        for (int i = 0; i < 90; i++) frame();
        assertEquals(100f, view.scrollLeft(), 0.5f);
        view.composedChildren().get(1).addClass("gone");     // the element it rests on
        view.composedChildren().get(0).addClass("wide");
        frame();
        frame();
        assertTrue(view.scrollLeft() < 159f);               // on its way, not there
        for (int i = 0; i < 90; i++) frame();
        assertEquals(160f, view.scrollLeft(), 0.5f);
    }

    @Test
    public void aViewStartsAtItsTarget() {
        UIElement view = strip(new UIElement(), ".view { scroll-snap-type: none; }"
                + " .card:nth-child(3) { scroll-initial-target: nearest; }");
        assertEquals(200f, view.scrollLeft(), 0.5f);
    }

    @Test
    public void revealingKeepsTheMarginClear() {
        UIElement view = strip(new UIElement(), ".view { scroll-snap-type: none; scroll-padding-right: 8px; }"
                + " .card:nth-child(3) { scroll-margin-right: 4px; }");
        view.composedChildren().get(2).box().scrollIntoView();
        assertEquals(162f, view.scrollLeft(), 0.5f);     // 300 + 4 - (150 - 8)
    }

    @Test
    public void theValuesRead() {
        assertEquals("both proximity", ScrollSnapType.parse("both").toString());
        assertEquals("pair mandatory", ScrollSnapType.parse("pair mandatory").toString());
        assertEquals("y mandatory", ScrollSnapType.parse("block mandatory").toString());
        assertNull(ScrollSnapType.parse("mandatory"));
        assertEquals("none center", ScrollSnapAlign.parse("none center").toString());
        assertNull(ScrollSnapAlign.parse("middle"));
    }
}
