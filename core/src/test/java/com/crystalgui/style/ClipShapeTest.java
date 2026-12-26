package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.property.visual.BorderShape;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.OverflowClipMargin;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** Every {@code clip-path} form, clicked inside and outside what it leaves. */
public class ClipShapeTest extends UiDocumentTestBase {

    private UIElement shown;
    private StyleSheet sheet;

    /** A 100px box, 10px border, 10px padding, 20px font. */
    private UIElement boxed(String clip) {
        if (shown != null) {
            document.remove(shown);
            document.styles().removeStylesheet(sheet);
        }
        sheet = StyleSheet.parse(".a { width: 100px; height: 100px; border: 10px solid red; padding: 10px;"
                + " font-size: 20px; clip-path: " + clip + "; }");
        document.styles().addStylesheet(sheet);
        shown = new UIElement().addClass("a");
        document.append(shown);
        document.update(400, 300);
        return shown;
    }

    /** {@code clip} takes the pointer at the first point and not at the second. */
    private void hits(String clip, float inX, float inY, float outX, float outY) {
        UIElement a = boxed(clip);
        assertSame(clip + " inside", a, document.boxes().hitTest(inX, inY).node());
        assertNotSame(clip + " outside", a, document.boxes().hitTest(outX, outY).node());
    }

    @Test
    public void eachShapeCuts() {
        hits("inset(10px)", 50, 50, 5, 50);
        hits("inset(0 round 40px 0 0 0)", 95, 5, 5, 5);
        hits("inset(0 round 50px / 10px)", 50, 2, 3, 2);
        hits("rect(10px 90px 90px 10px round 30px)", 50, 50, 14, 14);
        hits("xywh(20px 20px 40px 40px)", 30, 30, 70, 30);
        hits("circle(30px)", 50, 50, 10, 50);
        hits("circle(closest-side)", 50, 3, 3, 3);
        hits("circle(farthest-corner at 0 0)", 97, 97, 101, 50);
        hits("ellipse(40px 40px)", 50, 50, 5, 50);
        hits("ellipse(closest-side closest-corner at 50% 50%)", 50, 2, 2, 2);
        hits("polygon(0 0, 100% 0, 0 100%)", 20, 20, 90, 90);
        hits("polygon(nonzero round 20px, 0 0, 100% 0, 100% 100%, 0 100%)", 50, 3, 2, 2);
        hits("path(\"M0 0 H60 V60 H0 Z\")", 30, 30, 80, 30);
        hits("shape(from 0 0, hline to 100%, vline by 40px, line to 0 40px, close)", 50, 20, 50, 60);
        hits("shape(evenodd from 0 50%, curve to 100% 50% with 50% -50%, close)", 50, 30, 50, 70);
        hits("shape(from 0 50%, arc to 100% 50% of 50% cw, close)", 50, 5, 50, 70);
    }

    @Test
    public void aShapeIsMeasuredInItsBox() {
        hits("content-box", 50, 50, 15, 15);
        hits("padding-box", 15, 15, 5, 5);
        hits("inset(0) content-box", 50, 50, 15, 15);
        hits("fill-box circle(closest-side)", 50, 50, 23, 23);
        hits("half-border-box", 7, 50, 3, 50);
        hits("inset(1em) border-box", 25, 25, 15, 15);
    }

    /** A child lifted out of the flow, by position or z-index, is cut with its parent. */
    @Test
    public void liftedChildrenAreClippedToo() {
        document.styles().addStylesheet(StyleSheet.parse(".p { width: 100px; height: 100px; clip-path: inset(0 0 50px 0); }"
                + " .abs { position: absolute; left: 0px; top: 60px; width: 40px; height: 40px; }"
                + " .z { position: relative; z-index: 5; top: 60px; left: 50px; width: 40px; height: 40px; }"));
        UIElement parent = new UIElement().addClass("p");
        UIElement abs = new UIElement().addClass("abs");
        UIElement z = new UIElement().addClass("z");
        parent.append(abs);
        parent.append(z);
        document.append(parent);
        document.update(400, 300);
        assertNotSame(abs, document.boxes().hitTest(10f, 70f).node());
        assertNotSame(z, document.boxes().hitTest(60f, 70f).node());
    }

    /** Units of the window and the root work inside a shape, read as the sheet is. */
    @Test
    public void viewportUnitsWorkInAShape() {
        hits("shape(from 0 0, hline to 100%, vline to 10vh, hline to 0, close)", 50, 20, 50, 40);
        hits("inset(0 0 2rem 0)", 50, 50, 50, 70);
    }

    /** {@code overflow-clip-margin} lets a child be seen and pressed that far outside an {@code overflow: clip} box. */
    @Test
    public void theClipMarginReachesOutside() {
        document.styles().addStylesheet(StyleSheet.parse(".p { width: 100px; height: 100px; overflow: clip;"
                + " overflow-clip-margin: 10px; } .c { width: 200px; height: 20px; flex-shrink: 0; }"));
        UIElement parent = new UIElement().addClass("p");
        UIElement child = new UIElement().addClass("c");
        parent.append(child);
        document.append(parent);
        document.update(400, 300);
        assertSame(child, document.boxes().hitTest(105f, 10f).node());
        assertNotSame(child, document.boxes().hitTest(115f, 10f).node());
    }

    @Test
    public void whatCssRefusesIsRefused() {
        for (String bad : new String[] {"inset(0 round -2px)", "circle(1px 2px)", "shape(from 0 0)",
                "shape(line to 0 0, close)", "border-box content-box", "polygon(round 1px)"}) {
            assertNull(bad, ClipPath.parse(bad));
        }
    }

    @Test
    public void everyFormReadsBack() {
        for (String css : new String[] {"inset(1px round 2px 3px / 4px)", "circle(farthest-corner at 1px 2px)",
                "polygon(evenodd round 3px, 0 0, 1px 0, 0 1px)", "shape(from 0 0, close) content-box",
                "padding-box"}) {
            ClipPath read = ClipPath.parse(css);
            assertEquals(css, read, ClipPath.parse(read.toString()));
        }
        BorderShape two = BorderShape.parse("circle() border-box circle(10px) content-box");
        assertEquals(two, BorderShape.parse(two.toString()));
    }

    @Test
    public void shapesAndMarginsRefuseWhatCssDoes() {
        for (String css : new String[] {"padding-box", "padding-box circle()", "circle() padding-box margin-box"}) {
            assertNull(css, BorderShape.parse(css));
        }
        assertNull(ClipPath.parse("polygon(round 1%, 1px 2px)"));
        assertNull(OverflowClipMargin.parse("calc(100% - 50px)"));
        assertNull(OverflowClipMargin.parse("1%"));
    }
}
