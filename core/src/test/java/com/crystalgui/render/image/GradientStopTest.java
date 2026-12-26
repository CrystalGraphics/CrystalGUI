package com.crystalgui.render.image;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

import com.crystalgraphics.api.paint.gradient.CgGradient;
import com.crystalgui.style.property.visual.image.ImageValue;

/** Where a gradient's colours are: sums of percentages and pixels, worked out along its length. */
public class GradientStopTest {

    private static final int RED = 0xFFFF0000, BLUE = 0xFF0000FF;

    private static CgUiImage read(String css) {
        return new ImageValue(css).compute();
    }

    private static CgGradient paint(String css, float width) {
        CgUiImage image = read(css);
        assertNotNull(css, image);
        return ((CgUiImage.Gradient) image).paint(width, 10f);
    }

    @Test
    public void aSumIsWorkedOutAlongTheGradient() {
        String css = "linear-gradient(90deg, red calc(50% + 10px), blue calc(50% + 10px))";
        CgGradient wide = paint(css, 200f), narrow = paint(css, 40f);
        assertEquals("110px of 200", RED, wide.colorAt(0.53f));
        assertEquals(BLUE, wide.colorAt(0.57f));
        assertEquals("30px of 40", RED, narrow.colorAt(0.72f));
        assertEquals(BLUE, narrow.colorAt(0.78f));
    }

    @Test
    public void aSumOfOneKindIsThatKind() {
        assertEquals(read("linear-gradient(red, blue 30%)"), read("linear-gradient(red, blue calc(10% * 3))"));
        assertEquals(read("linear-gradient(red, blue 12px)"), read("linear-gradient(red, blue calc(10px + 2px))"));
    }

    @Test
    public void aColourWithSpacesKeepsThemBesideASum() {
        CgGradient paint = paint("linear-gradient(90deg, rgba(255, 0, 0, 1) calc(100% - 20px) calc(100% - 10px), blue)", 100f);
        assertEquals(RED, paint.colorAt(0.85f));
        assertEquals(BLUE, paint.colorAt(1f));
    }

    @Test
    public void itIsWrittenAsItWasRead() {
        CgUiImage image = read("linear-gradient(red calc(50% + 4px), blue)");
        assertEquals(image, read(image.css()));
        ImageValue relative = new ImageValue("linear-gradient(red calc(1em + 4px), blue)");
        assertEquals("an em is the element's own font size", read("linear-gradient(red 14px, blue)"), relative.resolveAgainst(10f));
    }
}
