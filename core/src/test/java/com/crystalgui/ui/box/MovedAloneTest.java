package com.crystalgui.ui.box;

import com.crystalgui.testsupport.ColumnBoxes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyPosition;

/** An absolutely positioned box whose insets alone change is moved with no layout, to where a layout would put it. */
public class MovedAloneTest extends UiDocumentTestBase {

    private final UIElement host = new UIElement().layout(l -> l.width(100).height(200).paddingAll(7).marginTop(5));
    private final UIElement thumb = new UIElement().layout(l -> l.positionType(TaffyPosition.ABSOLUTE).widthPercent(50f).heightPercent(20f).topPercent(10f).left(3));

    private int layouts(Runnable change) {
        change.run();
        int before = document.boxes().layoutPasses();
        document.update(W, H);
        return document.boxes().layoutPasses() - before;
    }

    @Test
    public void itsPlaceIsALayoutsWithoutOne() {
        host.append(thumb);
        document.append(host);
        document.update(W, H);
        assertEquals(20f, thumb.box().y(), 0.001f);

        assertEquals(0, layouts(() -> thumb.layout(l -> l.topPercent(60f).left(11))));
        assertEquals(120f, thumb.box().y(), 0.001f);
        assertEquals(11f, thumb.box().x(), 0.001f);
        float world = thumb.box().localToWorld().m31();
        assertEquals("what draws it moved too", host.box().localToWorld().m31() + 120f, world, 0.001f);

        // The place stands when something else is laid out, and a layout agrees with it
        assertTrue(layouts(() -> host.layout(l -> l.marginTop(9))) > 0);
        assertEquals(120f, thumb.box().y(), 0.001f);
        assertTrue(layouts(() -> host.layout(l -> l.height(100))) > 0);
        assertEquals(60f, thumb.box().y(), 0.001f);
    }

    /** Each place reached with no layout is where a tree laid out from nothing has it. */
    @Test
    public void aRelativeBoxMovesTheSame() {
        for (FlexDirection direction : new FlexDirection[] {FlexDirection.ROW, FlexDirection.COLUMN}) {
            for (float at : new float[] {0f, 25f, 40f}) {
                UIElement moved = relative(direction, 10f), fresh = relative(direction, at);
                assertEquals(0, layouts(() -> moved.layout(l -> l.topPercent(at).left(at / 5f))));
                assertEquals(direction + " " + at, fresh.box().y(), moved.box().y(), 0.001f);
                assertEquals(direction + " " + at, fresh.box().x(), moved.box().x(), 0.001f);
            }
        }
    }

    /** A percentage of a height that comes from the content is nothing, and is left to a layout to say. */
    @Test
    public void aPercentageOfNothingIsLaidOut() {
        ColumnBoxes.remove(document);
        UIElement around = new UIElement().layout(l -> l.width(100));
        UIElement box = new UIElement().layout(l -> l.positionType(TaffyPosition.RELATIVE).width(20).height(20).topPercent(10f));
        around.append(box);
        document.append(around);
        document.update(W, H);
        assertTrue(layouts(() -> box.layout(l -> l.topPercent(50f))) > 0);
        assertEquals(0f, box.box().y(), 0.001f);
    }

    private UIElement relative(FlexDirection direction, float at) {
        UIElement around = new UIElement().layout(l -> l.width(100).height(200).paddingAll(7).borderAll(2).flexDirection(direction));
        UIElement box = new UIElement().layout(l -> l.positionType(TaffyPosition.RELATIVE).width(20).height(20).topPercent(at).left(at / 5f));
        around.append(box);
        document.append(around);
        document.update(W, H);
        return box;
    }

    @Test
    public void whatItsPlaceDecidesIsLaidOut() {
        host.generalStyle(g -> g.overflow(Overflow.HIDDEN));
        host.append(thumb);
        document.append(host);
        document.update(W, H);
        assertEquals(0f, host.box().maxScrollTop(), 0.001f);
        assertTrue("past its host's end, it can be scrolled to", layouts(() -> thumb.layout(l -> l.top(400))) > 0);
        assertTrue(host.box().maxScrollTop() > 200f);
        assertTrue("held at both ends, its size is its insets'", layouts(() -> thumb.layout(l -> l.heightAuto().top(10).bottom(30))) > 0);
        assertTrue(layouts(() -> thumb.layout(l -> l.top(20))) > 0);
        assertEquals(150f, thumb.box().height(), 0.001f);
    }
}
