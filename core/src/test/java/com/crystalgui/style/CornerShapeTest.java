package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.visual.border.CornerShape;
import com.crystalgui.style.property.visual.border.CornerShapeProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code corner-shape}: what it reads as, and which part of a corner takes the pointer. */
public class CornerShapeTest extends UiDocumentTestBase {

    private UIElement shown;
    private StyleSheet sheet;

    private UIElement boxed(String shape) {
        if (shown != null) {
            document.remove(shown);
            document.styles().removeStylesheet(sheet);
        }
        sheet = StyleSheet.parse(".a { width: 100px; height: 100px; border-radius: 40px; corner-shape: " + shape + "; }");
        document.styles().addStylesheet(sheet);
        shown = new UIElement().addClass("a");
        document.append(shown);
        document.update(400, 300);
        return shown;
    }

    /** How far down the diagonal, from the top left corner, the first pixel the box takes is. */
    private int firstHit(UIElement a) {
        for (int i = 0; i < 100; i++) {
            if (a.box().hitShape().contains(i + 0.5f, i + 0.5f)) {
                assertSame("the box and its hit shape agree", a, document.boxes().hitTest(i + 0.5f, i + 0.5f).node());
                if (i > 0) assertNotSame(a, document.boxes().hitTest(i - 0.5f, i - 0.5f).node());
                return i;
            }
        }
        return 100;
    }

    @Test
    public void eachShapeCutsItsOwnCorner() {
        // The diagonal of a 40px corner, from CSS's superellipses
        assertEquals(12, firstHit(boxed("round")), 1);
        assertEquals(6, firstHit(boxed("squircle")), 1);
        assertEquals(20, firstHit(boxed("bevel")), 1);
        assertEquals(28, firstHit(boxed("scoop")), 1);
        assertEquals(40, firstHit(boxed("notch")), 1);
        assertEquals(0, firstHit(boxed("square")), 1);
        assertEquals(20, firstHit(boxed("superellipse(0)")), 1);
    }

    @Test
    public void theShorthandsSetTheirCorners() {
        document.styles().addStylesheet(StyleSheet.parse(".b { corner-shape: bevel scoop notch;"
                + " corner-left-shape: squircle; corner-end-end-shape: superellipse(infinity); }"));
        UIElement b = new UIElement().addClass("b");
        document.append(b);
        document.update(400, 300);
        assertEquals(CornerShape.SQUIRCLE, b.computedStyle().get(CornerShapeProperties.TOP_LEFT));
        assertEquals(CornerShape.SCOOP, b.computedStyle().get(CornerShapeProperties.TOP_RIGHT));
        assertEquals(CornerShape.SQUARE, b.computedStyle().get(CornerShapeProperties.BOTTOM_RIGHT));
        assertEquals(CornerShape.SQUIRCLE, b.computedStyle().get(CornerShapeProperties.BOTTOM_LEFT));
    }

    /** CSS blends how far along the diagonal the curve passes, not {@code k}. */
    @Test
    public void shapesBlendAlongTheDiagonal() {
        CornerShape halfway = CornerShape.lerp(CornerShape.SCOOP, CornerShape.ROUND, 0.5f);
        assertEquals(0f, halfway.k(), 0.01f);
        assertTrue(CornerShape.lerp(CornerShape.ROUND, CornerShape.SQUARE, 0.5f).k() > 1f);
        assertFalse(CornerShape.lerp(CornerShape.NOTCH, CornerShape.SCOOP, 0.5f).square());
    }
}
