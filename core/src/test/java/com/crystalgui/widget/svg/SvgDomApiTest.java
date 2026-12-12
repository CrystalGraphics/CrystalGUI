package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgraphics.svg.element.SvgPathSegment;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgraphics.svg.element.SvgStyleNode;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgraphics.svg.element.SvgUse;
import com.crystalgraphics.svg.paint.SvgFilterPrimitive;
import com.crystalgraphics.svg.paint.SvgMarker;
import com.crystalgraphics.svg.render.SvgHit;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;

/** The SVG DOM's members as Java methods: geometry attributes, path data, queries, timing, pan and zoom. */
public class SvgDomApiTest {

    private UIDocument document;

    @Before
    public void open() {
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("svg.__dom__ { width: 200px; height: 100px; }"));
    }

    private SvgElement svg(String inside) {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 100'>" + inside + "</svg>");
        svg.addClass("__dom__");
        document.append(svg);
        layout();
        return svg;
    }

    private void layout() {
        document.update(400, 300);
    }

    @Test
    public void geometryReadsAndWrites() {
        SvgElement svg = svg("<circle id='c' cx='10' cy='20' r='30'/><rect id='r' x='1' y='2' width='50%' height='4' rx='1'/>"
                + "<line id='l' x1='1' y1='2' x2='3' y2='4'/><use id='u' href='#c' x='5'/>");
        SvgShape circle = (SvgShape) svg.find("c"), rect = (SvgShape) svg.find("r"), line = (SvgShape) svg.find("l");
        assertEquals(10f, circle.cx(), 0f);
        assertEquals(30f, circle.r(), 0f);
        circle.cx(40f).r(5f);
        rect.x(9f).width(12f);
        line.x2(30f);
        layout();
        assertEquals(40f, circle.cx(), 0f);
        assertEquals(5f, circle.r(), 0f);
        assertEquals(9f, rect.x(), 0f);
        assertEquals(12f, rect.width(), 0f);
        assertEquals(1f, rect.rx(), 0f);
        assertEquals(30f, line.x2(), 0f);
        assertEquals(5f, ((SvgUse) svg.find("u")).x(), 0f);
    }

    @Test
    public void pathDataAndTransforms() {
        SvgElement svg = svg("<path id='p' d='M0 0 H10 V10 Z'/>");
        SvgShape path = (SvgShape) svg.find("p");
        List<SvgPathSegment> data = path.getPathData();
        assertEquals('M', data.get(0).type());
        assertEquals('Z', data.get(data.size() - 1).type());
        assertEquals(2, SvgGeometry.pathSegmentAtLength(path, 15f));
        path.setPathData(List.of(new SvgPathSegment('M', 0, 0), new SvgPathSegment('L', 4, 0)));
        layout();
        assertEquals(2, path.getPathData().size());
        path.transform("translate(3, 4)");
        layout();
        assertEquals(3f, path.transform().m30(), 0f);
        assertSame(svg.svgDocument(), path.viewportElement());
        assertSame(svg.svgDocument(), path.farthestViewportElement());
        assertNotNull(svg.screenCTM(path));
    }

    @Test
    public void rectanglesFindShapes() {
        SvgElement svg = svg("<rect id='a' x='10' y='10' width='20' height='20'/><rect id='b' x='100' y='10' width='20' height='20'/>");
        SvgNode a = svg.find("a");
        assertEquals(List.of(a), SvgGeometry.intersectionList(svg.svgDocument(), 0, 0, 15, 15));
        assertEquals(List.of(), SvgGeometry.enclosureList(svg.svgDocument(), 0, 0, 15, 15));
        assertTrue(SvgGeometry.checkEnclosure(a, 0, 0, 40, 40));
        assertTrue(SvgGeometry.checkIntersection(a, 25, 25, 5, 5));
    }

    @Test
    public void panAndZoomMoveWhatIsHit() {
        SvgElement svg = svg("<rect id='a' x='0' y='0' width='10' height='10'/>");
        svg.svgDocument().currentScale(2f).currentTranslate(50f, 0f);
        assertNull(SvgHit.shapeAt(svg.svgDocument(), 5, 5, 200, 100));
        assertSame(svg.find("a"), SvgHit.shapeAt(svg.svgDocument(), 65, 15, 200, 100));
    }

    @Test
    public void timingTextFiltersMarkersAndSheets() {
        SvgElement svg = svg("<rect id='r' width='1' height='1'><animate id='n' attributeName='x' from='0' to='1' begin='2s' dur='1s'/></rect>"
                + "<text id='t' x='0' y='20'>abcdef</text><style id='s' title='main'>rect { fill: #ff0000 }</style>");
        SvgAnimation animation = (SvgAnimation) svg.find("n");
        assertSame(svg.find("r"), animation.targetElement());
        assertEquals(2f, animation.getStartTime(), 0.001f);
        assertEquals(0f, animation.getCurrentTime(), 0f);
        SvgText text = (SvgText) svg.find("t");
        assertTrue(SvgGeometry.subStringLength(text, 1, 2) > 0f);
        assertTrue(SvgGeometry.subStringLength(text, 0, 6) > SvgGeometry.subStringLength(text, 0, 3));
        SvgStyleNode sheet = (SvgStyleNode) svg.find("s");
        assertEquals("main", sheet.title());
        assertEquals(0xFFFF0000, svg.find("r").svgStyle().fill().argb());
        sheet.disabled(true);
        layout();
        assertEquals(0xFF000000, svg.find("r").svgStyle().fill().argb());
        assertEquals("2.0 3.0", new SvgFilterPrimitive("feGaussianBlur").setStdDeviation(2, 3).attribute("stdDeviation"));
        assertEquals(30f, new SvgMarker().setOrientToAngle(30f).orientAngle(), 0f);
    }
}
