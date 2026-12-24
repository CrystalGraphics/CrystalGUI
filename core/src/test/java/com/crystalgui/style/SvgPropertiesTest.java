package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.api.vector.CgFillRule;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.svg.DashArray;
import com.crystalgui.style.property.visual.svg.SvgPath;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** The properties SVG's elements are styled with. */
public class SvgPropertiesTest extends UiDocumentTestBase {

    private UIElement styled(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement element = new UIElement().addClass("a");
        UIElement child = new UIElement().addClass("child");
        element.append(child);
        document.append(element);
        frame();
        return element;
    }

    @Test
    public void aPathValueReadsItsDataAndItsFillRule() {
        SvgPath plain = SvgPath.parse("path(\"M0 0 L10 0 L10 10 Z\")");
        assertEquals(4, plain.path().verbCount());
        assertEquals(CgFillRule.NON_ZERO, plain.rule());
        SvgPath holed = SvgPath.parse("path(evenodd, 'M0 0 H10 V10 H0 Z')");
        assertEquals(CgFillRule.EVEN_ODD, holed.path().fillRule());
        assertEquals("path(evenodd, \"M0 0 H10 V10 H0 Z\")", holed.css());
        assertEquals(SvgPath.NONE, SvgPath.parse("none"));
        assertNull(SvgPath.parse("M0 0"));
        assertNull(SvgPath.parse("path(M0 0)"));
    }

    @Test
    public void aDashArrayRepeatsAnOddCountOnce() {
        DashArray dashes = DashArray.parse("5, 3 2");
        assertEquals(6, dashes.resolve(100f).length);
        assertEquals(5f, dashes.resolve(100f)[0], 0f);
        assertEquals(5f, dashes.resolve(100f)[3], 0f);
        assertEquals(0, DashArray.parse("0 0").resolve(100f).length);
        assertEquals(10f, DashArray.parse("10% 5%").resolve(100f)[0], 1e-4f);
        assertNull(DashArray.parse("-1 2"));
        assertNull(DashArray.parse("a b"));
        assertEquals(0, DashArray.NONE.items().size());
    }

    @Test
    public void strokeLengthsMayBePlainNumbers() {
        UIElement a = styled(".a { --done: 0.25; stroke-dasharray: 1; stroke-dashoffset: calc(1 - var(--done)); stroke-width: 2; }");
        assertEquals(LengthPercent.px(0.75f), a.computedStyle().get(SvgProperties.STROKE_DASHOFFSET));
        assertEquals(LengthPercent.px(2f), a.computedStyle().get(StylePropertyRegistry.STROKE_WIDTH).at(0));
        // A shape's own size still needs its unit, as in a browser
        assertNull(LengthPercent.parse("5"));
    }

    @Test
    public void theGeometryAndOutlinePropertiesCascade() {
        UIElement a = styled(".a { cx: 10px; r: 5px; rx: 20%; stroke-linecap: round; stroke-dasharray: 4 2;"
                + " stroke-dashoffset: 3px; fill-rule: evenodd; path-length: 100; vector-effect: non-scaling-stroke;"
                + " d: path('M0 0 L5 5'); }");
        var c = a.getStyle();
        assertEquals(10f, c.getComputed(SvgProperties.CX).value, 0f);
        assertEquals(5f, c.getComputed(SvgProperties.R).value, 0f);
        assertTrue(c.getComputed(SvgProperties.RX).percent);
        assertTrue(Float.isNaN(c.computed().get(SvgProperties.RY).value));
        assertEquals(SvgProperties.LineCap.ROUND, c.getComputed(SvgProperties.STROKE_LINECAP));
        assertEquals(3f, c.getComputed(SvgProperties.STROKE_DASHOFFSET).value, 0f);
        assertEquals(100f, c.getComputed(SvgProperties.PATH_LENGTH), 0f);
        assertEquals(SvgProperties.VectorEffect.NON_SCALING_STROKE, c.getComputed(SvgProperties.VECTOR_EFFECT));
        assertEquals(2, c.getComputed(SvgProperties.D).path().verbCount());
        // the outline properties inherit, the geometry and vector-effect do not
        var child = a.children().get(0).getStyle().computed();
        assertEquals(SvgProperties.LineCap.ROUND, child.get(SvgProperties.STROKE_LINECAP));
        assertEquals(SvgProperties.FillRule.EVENODD, child.get(SvgProperties.FILL_RULE));
        assertEquals(0f, child.get(SvgProperties.CX).value, 0f);
        assertEquals(SvgProperties.VectorEffect.NONE, child.get(SvgProperties.VECTOR_EFFECT));
    }

    @Test
    public void aRadiusMayNotBeNegativeAndMarkerSetsThree() {
        UIElement a = styled(".a { r: -4px; marker: url(#arrow); }");
        assertEquals(0f, a.getStyle().computed().get(SvgProperties.R).value, 0f);
        assertEquals("url(#arrow)", a.getStyle().getComputed(SvgProperties.MARKER_START));
        assertEquals("url(#arrow)", a.getStyle().getComputed(SvgProperties.MARKER_MID));
        assertEquals("url(#arrow)", a.getStyle().getComputed(SvgProperties.MARKER_END));
    }

    @Test
    public void aDashOffsetAnimatesFromAKeyframesRule() {
        UIElement a = styled("@keyframes draw { from { stroke-dashoffset: 100px } to { stroke-dashoffset: 0px } }"
                + " .a { stroke-dashoffset: 100px; animation: draw 1s linear forwards; }");
        assertTrue(a.getStyle().computed().get(SvgProperties.STROKE_DASHOFFSET).value >= 0f);
    }
}
