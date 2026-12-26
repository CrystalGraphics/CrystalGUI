package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.style.SvgStyle;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** A paint written {@code url(#id) fallback}: what the cascade reads of it. */
public class SvgPaintFallbackTest extends UiDocumentTestBase {

    private SvgStyle.Paint fillOf(String fill) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' width='10' height='10'>"
                + "<linearGradient id='lg'><stop stop-color='#008000'/></linearGradient>"
                + "<rect id='r' width='10' height='10' color='blue' fill=\"" + fill + "\"/></svg>");
        document.append(svg);
        frame();
        SvgNode rect = svg.find("r");
        assertNotNull(rect);
        return rect.svgStyle().fill();
    }

    @Test
    public void aServerWithANoneFallbackKeepsItsServer() {
        assertEquals("lg", fillOf("url(#lg) none").server());
    }

    @Test
    public void aServerWithAColourFallbackKeepsItsServer() {
        SvgStyle.Paint paint = fillOf("url(#lg) red");
        assertEquals("lg", paint.server());
        assertEquals(0xFFFF0000, paint.argb());
    }

    @Test
    public void aMissingServerPaintsItsFallback() {
        SvgStyle.Paint paint = fillOf("url(#nothere) lime");
        assertEquals(0xFF00FF00, paint.argb());
    }

    @Test
    public void aMissingServerPaintsCurrentColorWhereThatIsItsFallback() {
        assertEquals(0xFF0000FF, fillOf("url(#nothere) currentcolor").argb());
    }

    @Test
    public void aMissingServerWithNoFallbackPaintsNothing() {
        assertEquals(0, fillOf("url(#nothere)").argb());
    }
}
