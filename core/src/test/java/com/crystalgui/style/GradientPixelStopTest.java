package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.visual.image.ImageKinds;

/** Gradient stops in pixels. */
public class GradientPixelStopTest {

    private static CgUiImage.Gradient gradient(String css) {
        return (CgUiImage.Gradient) ImageKinds.parse(css);
    }

    @Test
    public void pixelsAreReadAndWrittenBack() {
        CgUiImage.Gradient stripes = gradient("repeating-linear-gradient(45deg, red 0 10px, blue 10px 20px)");
        assertEquals(4, stripes.stops().size());
        assertEquals(new CgUiImage.Gradient.Stop(20f, 0xFF0000FF, true), stripes.stops().get(3));
        assertEquals(stripes, ImageKinds.parse(stripes.css()));
        assertFalse(stripes.fitsAnySpan());
        assertTrue(gradient("linear-gradient(red 0, blue)").fitsAnySpan());
        assertNull(ImageKinds.parse("conic-gradient(red 10px, blue)"));
    }

    @Test
    public void theyAreMeasuredAlongTheLine() {
        CgUiImage.Gradient g = gradient("linear-gradient(to right, red 50px, blue 100px)");
        assertNotNull(g.paint(200f, 40f));
        assertNotNull(g.paint(400f, 40f));
    }
}
