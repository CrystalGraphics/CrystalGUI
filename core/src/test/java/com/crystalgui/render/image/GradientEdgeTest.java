package com.crystalgui.render.image;

import static org.junit.Assert.assertNotNull;

import java.util.List;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage.Gradient;

/** A radial gradient over a box of no size, or centred infinitely far, is a paint and not a throw. */
public class GradientEdgeTest {

    private static Gradient at(Gradient.Length x) {
        return Gradient.radial(new Gradient.Radial(true, Gradient.Extent.FARTHEST_CORNER, null, null, x, Gradient.Length.CENTRE),
                List.of(new Gradient.Stop(0f, 0xFFFF0000), new Gradient.Stop(1f, 0xFF0000FF)));
    }

    @Test
    public void noSizeAndInfinity() {
        assertNotNull(at(new Gradient.Length(10f, false)).paint(0f, 0f));
        assertNotNull(at(new Gradient.Length(Float.POSITIVE_INFINITY, false)).paint(50f, 50f));
    }
}
