package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Grid lanes: each item goes in the shortest lane, the container is as long as the fullest. */
public class LanesLayoutTest {

    private static UIElement element(String id) {
        UIElement e = new UIElement();
        e.setId(id);
        return e;
    }

    /** A lanes container {@code #c} of items {@code #i0...} sized by {@code sizes}, along-lane lengths. */
    private static UIElement lanes(String container, String sizeProperty, int... sizes) {
        StringBuilder css = new StringBuilder("#c { display: grid-lanes; gap: 10px; fit-tolerance: 0; " + container + " }");
        UIDocument document = new UIDocument();
        UIElement c = element("c");
        for (int i = 0; i < sizes.length; i++) {
            css.append(" #i").append(i).append(" { ").append(sizeProperty).append(": ").append(sizes[i]).append("px; }");
            c.append(element("i" + i));
        }
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        document.append(c);
        document.update(800f, 600f);
        return c;
    }

    private static void at(UIElement c, int item, float x, float y) {
        Box b = c.children().get(item).box();
        assertEquals("x of " + item, x, b.x(), 0.5f);
        assertEquals("y of " + item, y, b.y(), 0.5f);
    }

    @Test
    public void eachItemGoesInTheShortestLane() {
        UIElement c = lanes("grid-template-columns: repeat(3, 100px);", "height", 50, 30, 40, 20, 60, 10);
        at(c, 0, 0, 0);
        at(c, 1, 110, 0);
        at(c, 2, 220, 0);
        at(c, 3, 110, 40);
        at(c, 4, 220, 50);
        at(c, 5, 0, 60);
        assertEquals(100f, c.children().get(0).box().width(), 0.5f);
        assertEquals(110f, c.box().height(), 0.5f);
    }

    @Test
    public void aToleranceLetsALaterLaneTie() {
        // 50, 30, 40 fill the lanes to 60, 40, 50: all three are within 25 of the shortest, and the tie goes to the
        // first lane after the one the last item took, which wraps to the first
        UIElement c = lanes("grid-template-columns: repeat(3, 100px); fit-tolerance: 25px;", "height", 50, 30, 40, 20);
        at(c, 3, 0, 60);
    }

    @Test
    public void trackReverseStartsAtTheLastLane() {
        UIElement c = lanes("grid-template-columns: repeat(3, 100px); grid-lanes-direction: column track-reverse;", "height", 50, 30);
        at(c, 0, 220, 0);
        at(c, 1, 110, 0);
    }

    @Test
    public void fillReverseStacksFromTheEnd() {
        UIElement c = lanes("grid-template-columns: repeat(2, 100px); grid-lanes-direction: column fill-reverse;", "height", 50, 30, 20);
        // lanes fill to 60 and 40; the third goes in lane 1, below the second in fill order, which is above it when reversed
        float total = c.box().height();
        at(c, 0, 0, total - 50);
        at(c, 1, 110, total - 30);
        at(c, 2, 110, total - 30 - 10 - 20);
    }

    @Test
    public void anItemSpanningLanesGoesWhereTheRunIsShortestAndIsAsThickAsIt() {
        // lanes fill to 60, 40 and 0: the run of lanes 1 and 2 is the shortest, 40
        UIElement c = lanes("grid-template-columns: repeat(3, 100px); } #i2 { grid-column: span 2; ", "height", 50, 30, 20);
        at(c, 2, 110, 40);
        assertEquals("two lanes and the gap", 210f, c.children().get(2).box().width(), 0.5f);
    }

    @Test
    public void anItemWithALineGoesToThatLane() {
        UIElement c = lanes("grid-template-columns: repeat(3, 100px); } #i0 { grid-column: 3; ", "height", 10, 10);
        at(c, 0, 220, 0);
        at(c, 1, 0, 0);
    }

    @Test
    public void denseKeepsTheFirstOfTheTiesWhereNormalMovesForward() {
        UIElement normal = lanes("grid-template-columns: repeat(3, 100px); fit-tolerance: 1000px;", "height", 10, 10);
        at(normal, 1, 110, 0);
        UIElement dense = lanes("grid-template-columns: repeat(3, 100px); fit-tolerance: 1000px; grid-lanes-pack: dense;", "height", 10, 10);
        at(dense, 1, 0, 20);
    }

    @Test
    public void aTemplateSetToNoneLeavesTheOtherAxisTheLanes() {
        UIElement c = lanes("grid-template-columns: none; grid-template-rows: 40px 60px;", "width", 50, 30, 40);
        at(c, 1, 0, 50);
        at(c, 2, 40, 50);
    }

    @Test
    public void rowLanesFlowAcross() {
        UIElement c = lanes("grid-template-rows: 40px 60px;", "width", 50, 30, 40);
        at(c, 0, 0, 0);
        at(c, 1, 0, 50);
        at(c, 2, 40, 50);
        assertEquals(40f, c.children().get(0).box().height(), 0.5f);
    }
}
