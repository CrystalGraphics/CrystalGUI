package com.crystalgui.widget.svg;

import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.element.SvgImage;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgraphics.svg.element.SvgUse;
import com.crystalgraphics.svg.paint.SvgClipPath;
import com.crystalgraphics.svg.paint.SvgFilter;
import com.crystalgraphics.svg.paint.SvgGradient;
import com.crystalgraphics.svg.paint.SvgMask;
import com.crystalgraphics.svg.paint.SvgStop;
import com.crystalgraphics.svg.parse.SvgReader;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;


import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** SVG text read into an {@code svg} and its nodes. */
public class SvgReaderTest extends UiDocumentTestBase {

    private static final String SAMPLE = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 50" width="200" height="100">
              <title>Sample</title>
              <defs><circle id="dot" r="5"/></defs>
              <g id="g" fill="red" transform="rotate(90 10 10)">
                <use href="#dot" x="30" y="25"/>
                <rect id="r" class="box" x="1" y="2" width="30" height="20" rx="3" stroke="#00f" stroke-width="2"
                      opacity="0.5" style="stroke-dasharray: 4 2"/>
              </g>
              <polyline id="p" points="0,0 10,10 20,0" fill="none"/>
              <text>skipped</text>
            </svg>
            """;

    private SvgElement owner;

    private UIElement el(SvgNode node) {
        return owner.element(node);
    }

    private SvgElement load(String css) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        if (css != null) document.styles().addStylesheet(StyleSheet.parse(css));
        SvgElement svg = SvgElement.parse(SAMPLE);
        assertNotNull(svg);
        document.append(svg);
        owner = svg;
        frame();
        return svg;
    }

    @Test
    public void theTreeIsReadAndTheSvgIsSizedFromItsAttributes() {
        SvgElement svg = load(null);
        assertEquals(200f, svg.box().width(), 0.5f);
        assertEquals(100f, svg.box().height(), 0.5f);
        assertTrue(svg.find("dot") instanceof SvgShape);
        assertTrue(svg.find("g") instanceof SvgGroup);
        assertTrue(svg.find("p") instanceof SvgShape s && s.kind() == SvgShape.Kind.POLYLINE);
        assertNull("text is skipped", svg.find("none"));
        assertEquals("title, defs, g, the polyline and the text", 5, svg.svgDocument().children().size());
    }

    @Test
    public void attributesThatAreStyleBecomePresentationAttributes() {
        SvgElement svg = load(null);
        var rect = (SvgShape) svg.find("r");
        var style = el(rect).computedStyle();
        assertEquals(1f, style.get(SvgProperties.X).value, 0f);
        assertEquals(3f, style.get(SvgProperties.RX).value, 0f);
        assertEquals(2f, style.get(StylePropertyRegistry.STROKE_WIDTH).at(0).value, 0f);
        assertEquals(0.5f, style.get(StylePropertyRegistry.OPACITY), 0f);
        assertEquals(0xFF0000FF, style.get(StylePropertyRegistry.STROKE_COLOR).colors().get(0).resolve(0));
        // from the group, by inheritance; and the style attribute is inline
        assertEquals(0xFFFF0000, style.argb(StylePropertyRegistry.FILL_COLOR));
        assertEquals(4f, style.get(SvgProperties.STROKE_DASHARRAY).resolve(100f)[0], 0f);
        assertTrue(el(rect).hasClass("box"));
        var group = (SvgGroup) svg.find("g");
        assertTrue(!el(group).computedStyle().get(StylePropertyRegistry.TRANSFORM).isIdentity());
        assertEquals(0, el(((SvgShape) svg.find("p"))).computedStyle().get(StylePropertyRegistry.FILL_COLOR).resolve(0xFFFFFFFF));
    }

    @Test
    public void aSheetsRuleBeatsAPresentationAttribute() {
        SvgElement svg = load("#r { stroke-width: 9px; x: 4px; }");
        var style = el(((SvgShape) svg.find("r"))).computedStyle();
        assertEquals(9f, style.get(StylePropertyRegistry.STROKE_WIDTH).at(0).value, 0f);
        assertEquals(4f, style.get(SvgProperties.X).value, 0f);
    }

    @Test
    public void aUseNamesItsTargetAndPolylinesKeepTheirPoints() {
        SvgElement svg = load(null);
        SvgNode use = ((SvgGroup) svg.find("g")).children().get(0);
        assertEquals("dot", ((SvgUse) use).href());
        var polyline = (SvgShape) svg.find("p");
        assertEquals(3, polyline.geometry(polyline.svgStyle(), 100, 50).verbCount());
    }

    @Test
    public void transformListsGetTheirUnitsAndCentres() {
        assertEquals("translate(10.0px, 20.0px)", SvgReader.transform("translate(10,20)"));
        assertEquals("translate(10.0px, 0.0px)", SvgReader.transform("translate(10)"));
        assertEquals("scale(2.0, 2.0)", SvgReader.transform("scale(2)"));
        assertEquals("translate(5.0px, 6.0px) rotate(30.0deg) translate(-5.0px, -6.0px)",
                SvgReader.transform("rotate(30 5 6)"));
        assertEquals("skewX(10.0deg) matrix(1, 0, 0, 1, 5, 5)", SvgReader.transform("skewX(10) matrix(1 0 0 1 5,5)"));
    }

    @Test
    public void whatIsNotSvgIsRefused() {
        assertNull(SvgElement.parse("<html/>"));
        assertNull(SvgElement.parse("<svg"));
    }

    @Test
    public void aDoctypeIsReadAndNothingItNamesIsFetched() {
        assertNotNull(SvgElement.parse("<!DOCTYPE svg PUBLIC '-//W3C//DTD SVG 1.1//EN' 'http://127.0.0.1:1/none.dtd'>"
                + "<svg xmlns='http://www.w3.org/2000/svg'/>"));
        assertNotNull(SvgElement.parse("<!DOCTYPE svg [<!ENTITY x SYSTEM 'file:///nonexistent'>]><svg xmlns='http://www.w3.org/2000/svg'/>"));
    }

    @Test
    public void gradientsAreReadWithTheirStopsAndNamedByPaints() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10" width="100" height="100">
                  <defs><linearGradient id="g" spreadMethod="reflect"><stop offset="0" stop-color="red"/>
                    <stop offset="50%" stop-color="blue" stop-opacity="0.5"/></linearGradient>
                    <radialGradient id="r" href="#g"/></defs>
                  <rect id="a" width="10" height="10" fill="url(#g)" stroke="url(#r)"/>
                </svg>""");
        document.append(svg);
        owner = svg;
        frame();
        var gradient = (SvgGradient) svg.find("g");
        assertEquals(2, gradient.children().size());
        assertEquals(0.5f, ((SvgStop) gradient.children().get(1)).offset(), 0f);
        var style = el(((SvgShape) svg.find("a"))).computedStyle();
        assertTrue(style.get(StylePropertyRegistry.FILL_IMAGE) instanceof com.crystalgui.render.image.CgUiImage.Picture p
                && p.path().equals("#g"));
        assertTrue(style.get(StylePropertyRegistry.STROKE_IMAGE) instanceof com.crystalgui.render.image.CgUiImage.Picture q
                && q.path().equals("#r"));
        assertEquals(0.5f, el(((SvgStop) gradient.children().get(1))).computedStyle().get(SvgProperties.STOP_OPACITY), 0f);
    }

    @Test
    public void clipPathsAndMasksAreNamedByReferences() {
        var ref = com.crystalgui.style.property.visual.ClipPath.parse("url(#round)");
        assertEquals("round", ref.reference());
        assertTrue(ref.isNone());
        assertNull(com.crystalgui.style.property.visual.ClipPath.parse("url(round)"));
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10" width="100" height="100">
                  <defs><clipPath id="c" clipPathUnits="objectBoundingBox"><circle r="0.5"/></clipPath>
                    <mask id="m"><rect width="10" height="10" fill="white"/></mask></defs>
                  <rect id="a" width="10" height="10" clip-path="url(#c)" mask="url(#m)"/>
                </svg>""");
        document.append(svg);
        owner = svg;
        frame();
        assertTrue(svg.find("c") instanceof SvgClipPath clip && clip.boundingBox());
        assertTrue(svg.find("m") instanceof SvgMask);
        var style = el(((SvgShape) svg.find("a"))).computedStyle();
        assertEquals("c", style.get(StylePropertyRegistry.CLIP_PATH).reference());
        assertTrue(style.get(StylePropertyRegistry.MASK_IMAGE) instanceof com.crystalgui.render.image.CgUiImage.Picture p
                && p.path().equals("#m"));
    }

    @Test
    public void filtersAreNamedByReferenceAndCompileToAChain() {
        var list = com.crystalgui.style.property.StylePropertyRegistry.FILTER.valueParser.parse("blur(2px) url(#f)").compute();
        assertEquals(2, list.size());
        assertEquals("f", list.get(1).referenceId());
        assertEquals("blur(2px) url(#f)", list.toString());
        assertTrue("a reference draws nothing off an svg", list.toCg(0xFF000000).ops().size() == 1);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10" width="100" height="100">
                  <filter id="f" color-interpolation-filters="sRGB"><feGaussianBlur stdDeviation="2 1"/><feColorMatrix type="saturate" values="0"/>
                    <feFlood flood-color="red"/></filter>
                  <rect id="a" width="10" height="10" filter="url(#f)"/>
                </svg>""");
        document.append(svg);
        owner = svg;
        frame();
        var filter = (SvgFilter) svg.find("f");
        assertEquals("one graph step of blur, matrix and flood", 3, filter.compile(null, 10f, 10f).ops().get(0).graph().nodes().size());
        assertEquals("f", el(((SvgShape) svg.find("a"))).computedStyle().get(StylePropertyRegistry.FILTER).get(0).referenceId());
    }

    @Test
    public void textIsReadWithItsRunsAndStyle() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" width="100" height="100">
                  <text id="t" x="50" y="60" font-size="12" fill="gold" text-anchor="middle">
                    Hello <tspan dy="-4" fill="red">big</tspan> world</text>
                </svg>""");
        document.append(svg);
        owner = svg;
        frame();
        SvgText text = (SvgText) svg.svgDocument().children().get(0);
        assertEquals("Hello ", text.content());
        assertEquals("Hello big world", text.plainText().replace("  ", " "));
        assertEquals("the tspan and the words after it", 2, text.runs().size());
        assertEquals(-4f, text.runs().get(0).dy(), 0f);
        var style = el(text).computedStyle();
        assertEquals(12f, style.get(StylePropertyRegistry.FONT_SIZE), 0f);
        assertEquals(0xFFFFD700, style.argb(StylePropertyRegistry.FILL_COLOR));
        assertEquals(SvgProperties.TextAnchor.MIDDLE, style.get(SvgProperties.TEXT_ANCHOR));
        assertEquals(0xFFFF0000, el(text.runs().get(0)).computedStyle().argb(StylePropertyRegistry.FILL_COLOR));
        assertTrue(el(text).isDisplayed());
    }

    @Test
    public void anImageIsReadWithItsRectangleAndHref() {
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
                  <image id="i" href="mymod:textures/a.png" x="5" y="6" width="30" height="20" preserveAspectRatio="none"/></svg>""");
        SvgImage image = (SvgImage) svg.find("i");
        assertEquals("mymod:textures/a.png", image.href());
        assertEquals(30f, image.width(), 0f);
        assertEquals("none", image.aspect());
    }

    @Test
    public void aTextPathAndAGradientTransformAreRead() {
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
                  <defs><linearGradient id="g" gradientTransform="rotate(90 0.5 0.5)"><stop offset="0"/><stop offset="1"/></linearGradient></defs>
                  <path id="p" d="M0 50 L100 50"/>
                  <text id="t"><textPath href="#p" startOffset="25%">on a line</textPath></text></svg>""");
        SvgText text = (SvgText) svg.find("t");
        SvgText run = text.runs().get(0);
        assertEquals("p", run.pathId());
        assertEquals(0.25f, run.startOffset(), 0f);
        assertTrue(run.startPercent());
        assertEquals("on a line", run.content());
        assertTrue(svg.find("g") instanceof SvgGradient);
    }

    @Test
    public void aFilterWithNamedResultsCompilesToAGraph() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10" width="100" height="100">
                  <filter id="f" x="0" y="0" width="2" height="2" color-interpolation-filters="sRGB">
                    <feGaussianBlur in="SourceAlpha" stdDeviation="2" result="b"/>
                    <feOffset in="b" dx="1" dy="1" result="o"/>
                    <feFlood flood-color="black" result="c"/>
                    <feComposite in="c" in2="o" operator="in" result="s"/>
                    <feMerge><feMergeNode in="s"/><feMergeNode in="SourceGraphic"/></feMerge>
                    <feBogus/></filter>
                  <rect width="10" height="10" filter="url(#f)"/></svg>""");
        document.append(svg);
        owner = svg;
        frame();
        var filter = (SvgFilter) svg.find("f");
        var graph = filter.compile(null, 10f, 10f).ops().get(0).graph();
        assertEquals(java.util.List.of(com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.BLUR,
                com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.OFFSET, com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.FLOOD,
                com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.COMPOSITE, com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.MERGE),
                graph.nodes().stream().map(com.crystalgraphics.api.paint.effect.CgFilterGraph.Node::kind).toList());
        assertEquals("the offset reads the blur by name", 0, graph.nodes().get(1).inputs()[0]);
        assertEquals("the blur reads SourceAlpha", com.crystalgraphics.api.paint.effect.CgFilterGraph.SOURCE_ALPHA, graph.nodes().get(0).inputs()[0]);
        float[] region = filter.regionFor(null, 10f, 10f);
        assertEquals("no bounds: the whole svg", 10f, region[2], 0f);
    }

    @Test
    public void filtersWorkInLinearRgbByDefaultAndConvertAtTheEdges() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10" width="100" height="100">
                  <filter id="f"><feGaussianBlur stdDeviation="2"/></filter>
                  <rect width="10" height="10" filter="url(#f)"/></svg>""");
        document.append(svg);
        owner = svg;
        frame();
        var kinds = ((SvgFilter) svg.find("f")).compile(null, 10f, 10f).ops().get(0).graph().nodes().stream()
                .map(com.crystalgraphics.api.paint.effect.CgFilterGraph.Node::kind).toList();
        assertEquals(java.util.List.of(com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.CONVERT,
                com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.BLUR,
                com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.CONVERT), kinds);
    }

    @Test
    public void aSubregionCutsAPrimitiveAndATileReadsItsInputsRect() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10" width="100" height="100">
                  <filter id="f" x="0" y="0" width="100" height="100" filterUnits="userSpaceOnUse" color-interpolation-filters="sRGB">
                    <feFlood x="1" y="2" width="3" height="4" result="a"/><feTile in="a"/></filter>
                  <rect width="10" height="10" filter="url(#f)"/></svg>""");
        document.append(svg);
        owner = svg;
        frame();
        var nodes = ((SvgFilter) svg.find("f")).compile(null, 10f, 10f).ops().get(0).graph().nodes();
        assertEquals(com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.CROP, nodes.get(1).kind());
        assertEquals(3f, nodes.get(1).values()[2], 0f);
        var tile = nodes.get(2);
        assertEquals(com.crystalgraphics.api.paint.effect.CgFilterGraph.Kind.TILE, tile.kind());
        assertEquals("the tile is the flood's subregion", 4f, tile.values()[3], 0f);
    }
}
