package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.visual.border.BorderStyle;

/** {@code inset} darkens the top and left, {@code outset} the right and bottom. */
public class BorderShadeTest {

    @Test
    public void theLitSidesKeepTheirColour() {
        int gold = 0xFFFFD700;
        assertEquals(gold, BoxPainter.shaded(gold, BorderStyle.SOLID, true));
        assertEquals(gold, BoxPainter.shaded(gold, BorderStyle.INSET, false));
        assertEquals(gold, BoxPainter.shaded(gold, BorderStyle.OUTSET, true));
        int dark = BoxPainter.shaded(gold, BorderStyle.INSET, true);
        assertEquals(dark, BoxPainter.shaded(gold, BorderStyle.OUTSET, false));
        assertEquals(0xFFAB9000, dark);
        assertEquals(0x80545454, BoxPainter.shaded(0x80000000, BorderStyle.INSET, true));
    }

    /** The ring at the edge takes a third of a double side, half a groove or ridge, and none of a stroked one. */
    @Test
    public void theEdgeRingIsAsWideAsItsStyleSays() {
        org.junit.Assert.assertEquals(3f, BorderLines.edgeWidth(BorderStyle.DOUBLE, 9f), 0f);
        org.junit.Assert.assertEquals(4f, BorderLines.edgeWidth(BorderStyle.RIDGE, 8f), 0f);
        org.junit.Assert.assertEquals(0f, BorderLines.edgeWidth(BorderStyle.DASHED, 8f), 0f);
        org.junit.Assert.assertEquals(8f, BorderLines.edgeWidth(BorderStyle.SOLID, 8f), 0f);
        int gold = 0xFFFFD700;
        org.junit.Assert.assertNotEquals("a groove's top is shaded", gold, BorderLines.edgeColour(BorderStyle.GROOVE, gold, true));
        org.junit.Assert.assertEquals("and a ridge's is not", gold, BorderLines.edgeColour(BorderStyle.RIDGE, gold, true));
    }
}
