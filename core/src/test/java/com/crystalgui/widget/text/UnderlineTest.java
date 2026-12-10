package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;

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
        // y is the line's middle: the offset, to its top, and half of it
        assertEquals(baseline(text) + 4f + 2.5f, thick.y(), 0.01f);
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
