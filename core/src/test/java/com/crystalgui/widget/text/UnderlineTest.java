package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;

import org.junit.Test;

import com.crystalgraphics.api.text.CgBakedGlyphs;
import com.crystalgraphics.api.text.CgShapedParagraph;
import com.crystalgraphics.api.text.CgTextDecorationRect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code text-decoration-thickness} and {@code text-underline-offset} reach the lines the layout bakes. */
public class UnderlineTest extends UiDocumentTestBase {

    @Test
    public void theLineTakesBothLengths() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; text-decoration-line: underline; }"
                + " .thick { text-decoration-thickness: 5px; text-underline-offset: 4px; }"));
        UIText text = new UIText("underlined");
        document.append(text);
        frame();
        CgTextDecorationRect usual = underline(text);
        text.addClass("thick");
        frame();
        CgTextDecorationRect thick = underline(text);
        assertEquals(5f, thick.thickness(), 0.01f);
        // y is the line's middle: the offset, to its top on a whole pixel, and half of it
        assertEquals((float) Math.floor(baseline(text) + 4f + 0.5f) + 2.5f, thick.y(), 0.01f);
        text.removeClass("thick");
        frame();
        assertEquals(usual.y(), underline(text).y(), 0.01f);
    }

    @Test
    public void theShorthandTakesAThickness() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; text-decoration: underline 3px red; }"));
        UIText text = new UIText("underlined");
        document.append(text);
        frame();
        assertEquals(3f, underline(text).thickness(), 0.01f);
        assertEquals(0xFFFF0000, underline(text).argbColor());
    }

    /** Each style is the same line made of other rectangles, and a change of style lays the text out again. */
    @Test
    public void theStylesDrawTheLineInPieces() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; text-decoration: underline 2px; }"
                + " .double { text-decoration-style: double; } .dotted { text-decoration-style: dotted; }"
                + " .wavy { text-decoration: underline 2px wavy; }"));
        UIText text = new UIText("underlined");
        document.append(text);
        frame();
        CgTextDecorationRect solid = underline(text);
        assertEquals(1, baked(text).decorations().length);

        text.addClass("double");
        frame();
        CgTextDecorationRect[] both = baked(text).decorations();
        assertEquals(2, both.length);
        // the thickness and a pixel below
        assertEquals(solid.y() + 3f, both[1].y(), 0.01f);
        assertEquals(solid.x1(), both[1].x1(), 0.01f);

        text.removeClass("double");
        text.addClass("dotted");
        frame();
        CgTextDecorationRect[] dots = baked(text).decorations();
        assertTrue(dots.length > 5);
        assertEquals(2f, dots[0].x1() - dots[0].x0(), 0.01f);
        assertEquals(dots[0].x0() + 4f, dots[1].x0(), 0.01f);
        assertTrue(dots[dots.length - 1].x1() <= solid.x1() + 0.01f);

        text.removeClass("dotted");
        text.addClass("wavy");
        frame();
        float top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        for (CgTextDecorationRect piece : baked(text).decorations()) {
            top = Math.min(top, piece.y());
            bottom = Math.max(bottom, piece.y());
        }
        assertEquals(solid.y(), top, 0.2f);
        assertEquals(solid.y() + 5f, bottom, 0.2f);
    }

    private static CgBakedGlyphs baked(UIText text) {
        try {
            Method shaped = UIText.class.getDeclaredMethod("ensureShaped");
            shaped.setAccessible(true);
            return ((CgShapedParagraph) shaped.invoke(text)).layout(0f, 0f).baked();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static CgTextDecorationRect underline(UIText text) {
        return baked(text).decorations()[0];
    }

    private static float baseline(UIText text) {
        return baked(text).penY()[0];
    }
}
