package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** CSS math in every kind of value, and percentages mixed with pixels, which layout adds. */
public class CssMathValuesTest extends UiDocumentTestBase {

    private UIElement outer, inner;

    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".outer { width: 200px; height: 100px; } " + css));
        outer = new UIElement().addClass("outer");
        inner = new UIElement().addClass("inner");
        outer.append(inner);
        document.append(outer);
        frame();
        frame();
    }

    @Test
    public void percentagesAndPixelsAreAddedByLayout() {
        build(".inner { width: calc(100% - 20px); height: min(50%, 40px); margin-left: calc(10% + 1px); }");
        assertEquals(180f, inner.box().width(), 0.5f);
        assertEquals(40f, inner.box().height(), 0.5f);
        assertEquals(21f, inner.box().x(), 0.5f);
    }

    @Test
    public void anEmInsideAMixAndAViewportUnitBesideOne() {
        build(".inner { font-size: 10px; width: calc(100% - 2em); height: calc(10vh + 2em); }"
                + " .outer { flex-direction: row; gap: calc(5% + 2px) 0px; }");
        assertEquals(180f, inner.box().width(), 0.5f);
    }

    @Test
    public void mathThatComesToOneUnitIsThatLiteralEverywhere() {
        build(".inner { opacity: calc(0.25 * 2); letter-spacing: calc(1px + 2px); z-index: calc(2 * 3);"
                + " width: calc(2 * 3ch); font-size: 10px; height: round(up, 11px, 5px); }");
        assertEquals(0.5f, inner.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
        assertEquals(3f, inner.computedStyle().get(StylePropertyRegistry.LETTER_SPACING), 0.001f);
        // `ch` in math is the font's own, 0.6em in the UI face, as outside it
        assertEquals(36f, inner.box().width(), 0.5f);
        assertEquals(15f, inner.box().height(), 0.5f);
    }

    @Test
    public void whatFoldsAndWhatStays() {
        assertEquals("rotate(90deg) blur(4px)", CssMath.fold("rotate(calc(45deg * 2)) blur(max(4px, 2px))"));
        assertEquals("200ms", CssMath.fold("calc(0.1s * 2)"));
        assertEquals("1", CssMath.fold("sin(90deg)"));
        assertEquals("7", CssMath.fold("sqrt(pow(7, 2))"));
        assertEquals("1", CssMath.fold("progress(150px, 0px, 100px)"));
        assertEquals("1.5", CssMath.fold("progress(no-clamp 150px, 0px, 100px)"));
        assertEquals("calc(100% - 2px)", CssMath.fold("calc(100% - 2px)"));
        assertEquals("calc(1px + 1s)", CssMath.fold("calc(1px + 1s)"));
        assertEquals("url(max(1,2).png) \"calc(1)\"", CssMath.fold("url(max(1,2).png) \"calc(1)\""));
        assertEquals("minmax(10px, 1fr)", CssMath.fold("minmax(calc(5px * 2), 1fr)"));
        assertNull(CssMath.mixed("calc(1px + 1s)"));
        assertEquals(46f, CssMath.mixed("clamp(10px, 50% - 4px, 80px)").resolve(100f), 0.001f);
    }
}
