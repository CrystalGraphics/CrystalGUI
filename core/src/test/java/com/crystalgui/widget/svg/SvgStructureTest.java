package com.crystalgui.widget.svg;

import com.crystalgraphics.svg.paint.SvgPattern;
import com.crystalgraphics.svg.element.SvgShape;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.svg.paint.SvgMask;
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.element.SvgUse;
import com.crystalgraphics.svg.element.SvgViewport;
import com.crystalgraphics.svg.style.SvgStyle;
import com.crystalgraphics.svg.style.SvgUsedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** Structure the reader and the cascade give an svg: viewports, conditions, sizes of a use, bare lengths, context paints. */
public class SvgStructureTest extends UiDocumentTestBase {

    private static final String NS = "xmlns='http://www.w3.org/2000/svg'";

    private SvgElement load(String body) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("<svg " + NS + " width='100' height='100'>" + body + "</svg>");
        assertNotNull(svg);
        document.append(svg);
        frame();
        return svg;
    }

    @Test
    public void anSvgInsideAnSvgIsAViewportWithItsOwnViewBox() {
        SvgElement svg = load("<svg id='in' x='10' y='10' width='40' height='40' viewBox='0 0 10 10'><circle r='5'/></svg>");
        SvgViewport inner = (SvgViewport) svg.find("in");
        assertEquals(10f, inner.viewBox()[2], 0f);
        assertFalse("clipped unless the author says otherwise", inner.svgStyle().overflowVisible());
    }

    @Test
    public void overflowVisibleLetsAViewportDrawOutside() {
        SvgElement svg = load("<svg id='in' overflow='visible' width='4' height='4'/>");
        assertTrue(svg.find("in").svgStyle().overflowVisible());
    }

    @Test
    public void anElementWhoseLanguageFailsIsNotDrawn() {
        SvgElement svg = load("<switch><g id='fr' systemLanguage='fr'/><g id='en' systemLanguage='en'/><g id='any'/></switch>");
        assertFalse(svg.find("fr").drawn());
        assertTrue(svg.find("en").drawn());
        assertTrue(svg.find("any").drawn());
    }

    @Test
    public void anAttributeSelectorSeesTheNodesAttributes() {
        SvgElement svg = load("<circle id='c' cx='50' data-kind='gem big' r='4'/>");
        assertEquals("50", svg.element(svg.find("c")).attributeText("cx"));
        assertEquals("gem big", svg.element(svg.find("c")).attributeText("data-kind"));
        assertNull(svg.element(svg.find("c")).attributeText("cy"));
    }

    @Test
    public void aUseReachesInsideAGroupWhoseConditionFails() {
        SvgElement svg = load("<g requiredExtensions='x'><rect id='r' width='1' height='1'/></g>"
                + "<rect id='gone' requiredExtensions='x' width='1' height='1'/>");
        assertNotNull(svg.find("r"));
        assertNull(svg.find("gone"));
    }

    @Test
    public void aUseKeepsTheSizeItsAttributesWriteWhateverTheStyleSays() {
        SvgElement svg = load("<symbol id='s'/><use id='u' href='#s' width='100' height='50' style='width:200px'/>");
        SvgUse use = (SvgUse) svg.find("u");
        assertEquals(100f, use.width(), 0f);
        assertEquals(50f, use.height(), 0f);
    }

    @Test
    public void aMaskKeepsItsRegionAndContentUnits() {
        SvgElement svg = load("<mask id='m' x='0' y='0' width='1' height='0.5' maskContentUnits='objectBoundingBox'/>");
        SvgMask mask = (SvgMask) svg.find("m");
        assertTrue(mask.contentBoundingBox());
        float[] region = mask.regionFor(10, 20, 100, 100);
        assertEquals(10f, region[0], 0f);
        assertEquals(50f, region[3], 0f);
    }

    @Test
    public void aBareNumberInAStyleIsPixelsForTheLengthsSvgAllowsIt() {
        SvgElement svg = load("<rect id='r' width='10' height='10' style='stroke-width:4;stroke:red'/>"
                + "<style>#q { stroke-width: 6; }</style><rect id='q' width='1' height='1'/>");
        assertEquals(4f, svg.find("r").svgStyle().strokeWidth(100f), 0f);
        assertEquals(6f, svg.find("q").svgStyle().strokeWidth(100f), 0f);
    }

    @Test
    public void contextPaintsAndPaintOrderAreReadWhereTheyAreWritten() {
        SvgElement svg = load("<g style='paint-order: markers stroke'><rect id='r' fill='context-stroke' stroke='context-fill'/></g>"
                + "<g color='green'><rect id='c' fill='currentcolor'/></g><rect id='n' fill='currentcolor'/>");
        SvgNode rect = svg.find("r");
        assertEquals("context-stroke", rect.contextPaint("fill"));
        assertEquals("context-fill", rect.contextPaint("stroke"));
        assertEquals("markers stroke", rect.written("paint-order"));
        assertTrue(svg.find("c").declaresColor());
        assertFalse(svg.find("n").declaresColor());
    }

    @Test
    public void aCopyInheritsFromTheUseUnlessARuleOrAttributeSaysOtherwise() {
        SvgElement svg = load("<style>.blue { fill: blue; }</style><defs><g id='g'><rect id='bare' width='4' height='4'/>"
                + "<rect id='ruled' class='blue' width='4' height='4'/></g></defs><use id='u' href='#g' fill='#ff0000'/>");
        SvgStyle from = svg.find("u").svgStyle();
        SvgStyle bare = new SvgUsedStyle(svg.find("bare"), svg.find("g"), from);
        assertEquals(0xFFFF0000, bare.fill().argb());
        SvgStyle ruled = new SvgUsedStyle(svg.find("ruled"), svg.find("g"), from);
        assertEquals(0xFF0000FF, ruled.fill().argb());
    }

    @Test
    public void aGroupsFontSizeReachesItsText() {
        SvgElement svg = load("<g font-size='30'><g><text id='t'>a</text></g></g>");
        assertEquals(30f, (float) ((UIElement) svg.find("t").host()).computedStyle()
                .get(StylePropertyRegistry.FONT_SIZE), 0f);
    }

    @Test
    public void whatTheReaderGivesAForeignObjectStays() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'><foreignObject id='f' class='c' "
                + "x='1' y='2' width='3' height='4'/></svg>");
        SvgNode object = svg.find("f");
        assertNotNull(object);
        assertTrue(object.classes().contains("c"));
    }

    @Test
    public void colorInterpolationIsNotAColor() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'>"
                + "<rect id='r' style='color-interpolation: sRGB' width='1' height='1'/></svg>");
        assertFalse(svg.find("r").declaresColor());
    }

    @Test
    public void anIdIsFoundAfterItIsGivenAndNotAfterItsNodeLeaves() {
        SvgElement svg = new SvgElement();
        SvgShape rect = SvgShape.rect(0, 0, 1, 1);
        svg.append(rect);
        assertNull(svg.find("late"));
        rect.id("late");
        assertSame(rect, svg.find("late"));
        svg.svgDocument().remove(rect);
        assertNull(svg.find("late"));
    }

    @Test
    public void aDocumentsOwnEntitiesAreExpanded() {
        SvgElement svg = SvgElement.parse("<!DOCTYPE svg [<!ENTITY dot \"<circle id='dot' r='2'/>\">]>"
                + "<svg xmlns='http://www.w3.org/2000/svg'><g>&dot;</g></svg>");
        assertNotNull(svg.find("dot"));
    }

    @Test
    public void aPatternTakesWhatItDoesNotSayFromItsHref() {
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg'>"
                + "<pattern id='dots' width='40' height='30' patternUnits='userSpaceOnUse'><circle r='5'/></pattern>"
                + "<pattern id='turned' href='#dots' height='20' patternTransform='rotate(45)'/></svg>");
        SvgPattern.Tile tile = ((SvgPattern) svg.find("turned")).resolve(svg.svgDocument());
        assertEquals(40f, tile.width(), 0f);
        assertEquals(20f, tile.height(), 0f);
        assertTrue(tile.userSpace());
        assertNotNull(tile.matrix());
        assertSame(svg.find("dots"), tile.content());
    }

    /** Every element of an svg turns about the corner of the drawing, and the svg itself about its own middle. */
    @Test
    public void everythingInAnSvgTurnsAboutTheCornerOfTheDrawing() {
        SvgElement svg = load("<g id='g'><path id='p' d='M0 0 H9'/></g><use id='u' href='#p'/><text id='t'>a</text>"
                + "<image id='i'/><a id='a'/><svg id='s'/><clipPath id='c'/>");
        for (String id : new String[] {"g", "p", "u", "t", "i", "a", "s", "c"}) {
            UIElement twin = svg.element(svg.find(id));
            assertEquals(id, 0f, twin.computedStyle().get(StylePropertyRegistry.TRANSFORM_ORIGIN_X).resolve(100f), 0f);
            assertEquals(id, 0f, twin.computedStyle().get(StylePropertyRegistry.TRANSFORM_ORIGIN_Y).resolve(100f), 0f);
        }
        assertEquals(50f, svg.computedStyle().get(StylePropertyRegistry.TRANSFORM_ORIGIN_X).resolve(100f), 0f);
    }

    /** Ordinary text in a foreignObject is painted with its own color, as it is outside a drawing. */
    @Test
    public void aDrawingsPaintStopsAtItsForeignObjects() {
        SvgElement svg = load("<foreignObject id='f' width='9' height='9'/>");
        UIElement text = new UIElement();
        svg.element(svg.find("f")).append(text);
        document.update(100, 100);
        UIElement outside = new UIElement();
        document.append(outside);
        document.update(100, 100);
        assertEquals(outside.computedStyle().get(StylePropertyRegistry.FILL_COLOR), text.computedStyle().get(StylePropertyRegistry.FILL_COLOR));
        assertFalse(svg.computedStyle().get(StylePropertyRegistry.FILL_COLOR).equals(text.computedStyle().get(StylePropertyRegistry.FILL_COLOR)));
    }

    @Test
    public void aTransformOriginWrittenWithoutUnitsIsPixels() {
        SvgElement svg = load("<g id='g'><rect id='r' x='10' y='10' width='20' height='10' transform-origin='20 15' transform='rotate(90)'/></g>");
        float[] box = SvgGeometry.bounds(svg.find("g"));
        assertEquals(15f, box[0], 0.01f);
        assertEquals(5f, box[1], 0.01f);
        assertEquals(10f, box[2], 0.01f);
        assertEquals(20f, box[3], 0.01f);
    }

    @Test
    public void currentColorOnAStopIsTheColourItInheritsInTheGradient() {
        SvgElement svg = load("<g color='yellow'><linearGradient id='g'><stop id='s' stop-color='currentColor'/></linearGradient></g>");
        assertEquals(0xFFFFFF00, svg.find("s").svgStyle().stopColor());
    }

    @Test
    public void aFillColourAttributeTakesAwayTheGradientAUsePassesDown() {
        SvgElement svg = load("<defs><linearGradient id='x'><stop stop-color='red'/></linearGradient>"
                + "<rect id='r' width='9' height='9' fill='yellow'/></defs><use id='u' href='#r' fill='url(#x)'/>");
        SvgStyle copy = svg.find("u").svgStyle().instance(svg.find("r"));
        assertNull(copy.fill().server());
        assertEquals(0xFFFFFF00, copy.fill().argb());
    }
}
