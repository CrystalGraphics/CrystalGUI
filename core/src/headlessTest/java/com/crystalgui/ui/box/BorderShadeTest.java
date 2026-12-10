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
}
