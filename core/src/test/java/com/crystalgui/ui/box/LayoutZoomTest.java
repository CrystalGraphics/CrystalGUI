package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDimension;

/**
 * Layout runs in device pixels: every length at the box's effective zoom, as Blink resolves them. A box answers its
 * own CSS pixels, as an element's {@code offsetWidth} does, so author code sees the same numbers at every zoom.
 */
public class LayoutZoomTest extends UiDocumentTestBase {

    private static final float VIEWPORT = 400f;

    @Test
    public void aZoomedBoxLaysOutLargerAndAnswersTheSame() {
        UIElement row = new UIElement().layout(l -> l.width(200).height(50).paddingHorizontal(10).paddingVertical(10).flexDirection(FlexDirection.ROW).gapAll(5f));
        UIElement a = new UIElement().layout(l -> l.width(30).height(20));
        UIElement b = new UIElement().layout(l -> l.width(30).height(20));
        row.append(a);
        row.append(b);
        document.append(row);
        document.styles().setZoom(1f, 2f);
        document.update(VIEWPORT, VIEWPORT);

        Box box = row.box();
        assertEquals("device width", 400f, box.width, 0.01f);
        assertEquals("CSS width", 200f, box.width(), 0.01f);
        assertEquals("CSS padding box", 200f, box.clientWidth(), 0.01f);
        assertEquals("CSS content box", 180f, box.contentBoxWidth(), 0.01f);
        assertEquals("second child, CSS", 45f, b.box().x(), 0.01f);
        assertEquals("second child, device", 90f, b.box().x, 0.01f);
        assertEquals(2f, box.zoom(), 0f);
    }

    @Test
    public void aZoomChangeRelaysOut() {
        UIElement node = new UIElement().layout(l -> l.width(100).height(10));
        document.append(node);
        document.update(VIEWPORT, VIEWPORT);
        assertEquals(100f, node.box().width, 0.01f);

        document.styles().setZoom(1f, 1.5f);
        document.update(VIEWPORT, VIEWPORT);
        assertEquals(150f, node.box().width, 0.01f);
        assertEquals(100f, node.box().width(), 0.01f);
    }

    @Test
    public void percentagesAreOfTheZoomedContainerAndCalcZoomsItsLengths() {
        UIElement outer = new UIElement().layout(l -> l.width(100).height(50));
        UIElement bar = new UIElement().layout(l -> l.height(10)
                .set(LayoutProperties.WIDTH, TaffyDimension.calc(CalcExpression.percentMinusLength(1f, 10f))));
        outer.append(bar);
        document.append(outer);
        document.styles().setZoom(1f, 2f);
        document.update(VIEWPORT, VIEWPORT);

        assertEquals("device: 200 - 20", 180f, bar.box().width, 0.01f);
        assertEquals("CSS: 100 - 10", 90f, bar.box().width(), 0.01f);
    }

    @Test
    public void anEmIsZoomedLikeAnyLength() {
        document.styles().addStylesheet(StyleSheet.parse(".pad { font-size: 10; padding-left: 2em; width: 100px; height: 10px; }"));
        UIElement pad = new UIElement();
        pad.addClass("pad");
        document.append(pad);
        document.styles().setZoom(1f, 2f);
        document.update(VIEWPORT, VIEWPORT);

        float css = pad.box().padding().left;
        assertEquals("an em is a CSS length", true, css > 0f);
        assertEquals("laid out at twice it", 2f * css, pad.box().padding.left, 0.01f);
    }

    @Test
    public void aMeasurableIsAskedAndAnswersInCssPixels() {
        float[] asked = new float[1];
        UIElement fixed = new Sized(asked);
        UIElement holder = new UIElement().layout(l -> l.width(120).height(60));
        holder.append(fixed);
        document.append(holder);
        document.styles().setZoom(1f, 3f);
        document.update(VIEWPORT * 2, VIEWPORT * 2);

        assertEquals("asked in CSS pixels", 120f, asked[0], 0.01f);
        // Its height is the measured axis: a column stretches its width
        assertEquals("laid out in device pixels", 45f, fixed.box().height, 0.01f);
        assertEquals("answered in CSS pixels", 15f, fixed.box().height(), 0.01f);
    }

    /** Answers 25 x 15 CSS pixels, noting the width it was offered. */
    private static final class Sized extends UIElement implements Measurable {
        private final float[] asked;

        Sized(float[] asked) {
            this.asked = asked;
        }

        @Override
        public Size measure(Constraints constraints) {
            if (constraints.hasAvailableWidth()) asked[0] = constraints.availableWidth();
            return new Size(25f, 15f);
        }
    }
}
