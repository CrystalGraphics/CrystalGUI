package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

import com.crystalgraphics.svg.style.SvgBasicStyleSource;
import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.style.SvgStyle;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** The two style sources read the same document to the same values wherever both can. */
public class BasicSourceParityTest extends UiDocumentTestBase {

    private static final String SVG = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 50">
              <style>.box { fill: #ff8800; stroke: #0044ff } g > .box { stroke-width: 4px } #only { opacity: .25 }</style>
              <g id="g" fill="red" stroke-linejoin="round" transform="rotate(90 10 10)">
                <rect id="r" class="box" x="1" y="2" width="30" height="20" rx="3" stroke-width="2" opacity="0.5"
                      style="stroke-dasharray: 4 2; stroke-linecap: round"/>
                <circle id="only" cx="40" cy="25" r="9" fill-opacity=".5" fill-rule="evenodd"/>
              </g>
              <polyline id="p" points="0,0 10,10 20,0" fill="none" stroke="green" stroke-opacity=".4" visibility="hidden"/>
              <path id="d" d="M0 0 L10 10 Z" stroke-miterlimit="7" paint-order="stroke" vector-effect="non-scaling-stroke"/>
            </svg>
            """;

    @Test
    public void bothSourcesGiveTheSameValues() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement cascade = SvgElement.parse(SVG);
        assertNotNull(cascade);
        document.append(cascade);
        frame();
        SvgDocument basic = SvgDocument.parse(SVG, new SvgBasicStyleSource());
        assertNotNull(basic);
        for (String id : new String[] {"g", "r", "only", "p", "d"}) {
            SvgNode a = cascade.find(id), b = basic.find(id);
            assertNotNull(id, a);
            same(id, a.svgStyle(), b.svgStyle());
        }
    }

    private static void same(String id, SvgStyle a, SvgStyle b) {
        assertEquals(id + " fill", a.fill().argb(), b.fill().argb());
        assertEquals(id + " stroke", a.stroke().argb(), b.stroke().argb());
        assertEquals(id + " opacity", a.opacity(), b.opacity(), 1e-4f);
        assertEquals(id + " fill-opacity", a.fillOpacity(), b.fillOpacity(), 1e-4f);
        assertEquals(id + " stroke-opacity", a.strokeOpacity(), b.strokeOpacity(), 1e-4f);
        assertEquals(id + " stroke-width", a.strokeWidth(100f), b.strokeWidth(100f), 1e-4f);
        assertEquals(id + " even-odd", a.evenOdd(), b.evenOdd());
        assertEquals(id + " cap", a.lineCap(), b.lineCap());
        assertEquals(id + " join", a.lineJoin(), b.lineJoin());
        assertEquals(id + " miter", a.miterLimit(), b.miterLimit(), 1e-4f);
        assertEquals(id + " dashes", a.dashes(100f).length, b.dashes(100f).length);
        assertEquals(id + " visible", a.visible(), b.visible());
        assertEquals(id + " stroke-first", a.strokeFirst(), b.strokeFirst());
        assertEquals(id + " non-scaling", a.nonScalingStroke(), b.nonScalingStroke());
        assertEquals(id + " x", a.x(100f), b.x(100f), 1e-4f);
        assertEquals(id + " cx", a.cx(100f), b.cx(100f), 1e-4f);
        assertEquals(id + " r", a.r(100f), b.r(100f), 1e-4f);
        assertEquals(id + " rx", a.rx(100f), b.rx(100f), 1e-4f);
        assertEquals(id + " width", a.width().resolve(100f), b.width().resolve(100f), 1e-4f);
        var ma = a.transform(null, 100f, 50f);
        var mb = b.transform(null, 100f, 50f);
        assertEquals(id + " has a transform", ma != null, mb != null);
        if (ma != null) {
            assertEquals(id + " m00", ma.m00(), mb.m00(), 1e-3f);
            assertEquals(id + " m10", ma.m10(), mb.m10(), 1e-3f);
            assertEquals(id + " m30", ma.m30(), mb.m30(), 1e-3f);
            assertEquals(id + " m31", ma.m31(), mb.m31(), 1e-3f);
        }
    }
}
