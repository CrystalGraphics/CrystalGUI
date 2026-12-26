package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.render.InkOverflow;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** An outer {@code svg} cuts what sticks out of it, unless {@code overflow: visible} says not to. */
public class SvgOverflowTest extends UiDocumentTestBase {

    private SvgElement svg(String css) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(css));
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' width='10' height='10'>"
                + "<circle cx='10' cy='5' r='5'/></svg>");
        document.append(svg);
        frame();
        return svg;
    }

    @Test
    public void staysInsideItsBoxByDefault() {
        assertEquals(InkOverflow.NONE, svg("").inkOverflow());
    }

    @Test
    public void overflowVisibleLetsItsShapesOut() {
        assertEquals(InkOverflow.UNBOUNDED, svg("svg { overflow: visible; }").inkOverflow());
    }
}
