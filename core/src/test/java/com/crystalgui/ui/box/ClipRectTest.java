package com.crystalgui.ui.box;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code rect()} and {@code xywh()} cut the same area an {@code inset()} of the same box does. */
public class ClipRectTest extends UiDocumentTestBase {

    @Test
    public void theThreeSpellingsAgree() {
        for (String css : new String[] {"inset(10px 20px 30px 40px)", "rect(10px 180px 70px 40px)",
                "xywh(40px 10px 140px 60px)"}) {
            assertArrayEquals(css, new float[] {40f, 10f, 140f, 60f}, cut(css), 0.01f);
        }
        assertArrayEquals(new float[] {0f, 0f, 200f, 50f}, cut("rect(auto auto 50px auto)"), 0.01f);
    }

    @Test
    public void theyReadBackAsWritten() {
        assertEquals("rect(10.0px 180.0px 70.0px 40.0px)", ClipPath.parse("rect(10px 180px 70px 40px)").toString());
        assertEquals("xywh(40.0px 10.0px 140.0px 60.0px)", ClipPath.parse("xywh(40px 10px 140px 60px)").toString());
        assertEquals(null, ClipPath.parse("rect(10px 180px)"));
    }

    /** The area {@code clip-path: css} leaves of a 200 by 100 box. */
    private float[] cut(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".c { width: 200px; height: 100px; clip-path: " + css + "; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        frame();
        float[] into = new float[12];
        BoxPainter.clipRect(card.box(), card.computedStyle(), into);
        document.remove(card);
        return new float[] {into[0], into[1], into[2], into[3]};
    }
}
