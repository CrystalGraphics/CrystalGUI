package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.svg.render.SvgHit;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;

/** What the pointer finds in an {@code svg}: text, images, bounding boxes, the drawn outline of a stroke, and selection. */
public class SvgPointerTest {

    private UIDocument document;

    @Before
    public void open() {
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
    }

    private SvgElement svg(String inside) {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 100'>" + inside + "</svg>");
        document.append(svg);
        document.update(400, 300);
        return svg;
    }

    private static Object at(SvgElement svg, float x, float y) {
        return SvgHit.shapeAt(svg.svgDocument(), x, y, 200, 100);
    }

    @Test
    public void textAndImagesAreHit() {
        SvgElement svg = svg("<text id='t' x='10' y='50' font-size='20'>Hello</text>"
                + "<image id='i' x='120' y='10' width='40' height='30' href='mymod:none.png'/>");
        assertSame(svg.find("t"), at(svg, 14, 45));
        assertSame(svg.find("i"), at(svg, 130, 20));
        assertNull(at(svg, 100, 90));
    }

    @Test
    public void boundingBoxTakesTheWholeBox() {
        SvgElement svg = svg("<circle id='c' cx='50' cy='50' r='40' style='pointer-events: bounding-box'/>");
        assertSame(svg.find("c"), at(svg, 13, 13));
    }

    @Test
    public void aMiterCornerAndADashGapAreAsDrawn() {
        SvgElement svg = svg("<path id='v' d='M20 80 L50 30 L80 80' fill='none' stroke='red' stroke-width='10'/>"
                + "<line id='d' x1='100' y1='50' x2='180' y2='50' stroke='red' stroke-width='6' stroke-dasharray='20 20'/>");
        // Above the corner, where only the miter reaches
        assertSame(svg.find("v"), at(svg, 50, 22));
        assertSame(svg.find("d"), at(svg, 110, 50));
        assertNull(at(svg, 130, 50));
    }

    @Test
    public void aDragSelectsCharactersAndAWordAndAll() {
        SvgElement svg = svg("<text x='10' y='30' font-size='20'>one two</text><text x='10' y='70' font-size='20'>three</text>");
        SvgSelection selection = new SvgSelection(svg.svgDocument());
        assertEquals(true, selection.press(10, 25));
        selection.drag(190, 25);
        assertEquals("one two", selection.text());
        selection.press(10, 25);
        selection.drag(190, 65);
        assertEquals("one two\nthree", selection.text());
        selection.press(14, 25);
        selection.word();
        assertEquals("one", selection.text());
        selection.press(14, 65);
        selection.all();
        assertEquals("three", selection.text());
    }
}
