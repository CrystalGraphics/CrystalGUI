package com.crystalgui.style;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.DrawableFit;

/** {@code background-size} and {@code -position} with lengths, and where they put an image. */
public class BackgroundPlacementTest {

    private static DrawableAlign at(String css) {
        return new DrawableAlign.Value(css).compute();
    }

    private static DrawableFit sized(String css) {
        return new DrawableFit.Size(css).compute();
    }

    @Test
    public void keywordsAreStillTheNamedPlaces() {
        assertSame(DrawableAlign.CENTER, at("center"));
        assertSame(DrawableAlign.BOTTOM_LEFT, at("bottom left"));
        assertSame(DrawableAlign.TOP_RIGHT, at("100% 0%"));
        assertSame(DrawableAlign.TOP, at("center top"));
        assertSame(DrawableFit.FILL, sized("100% 100%"));
        assertSame(DrawableFit.NONE, sized("auto auto"));
    }

    @Test
    public void lengthsAndOffsets() {
        assertEquals(new DrawableAlign(0.3f, 0f, 0f, 10f), at("30% 10px"));
        assertEquals(new DrawableAlign(1f, -4f, 0f, 6f), at("right 4px top 6px"));
        // Three values are background-position's alone
        assertNull(at("right 25% center"));
        assertEquals(new DrawableAlign(0.75f, 0f, 0.5f, 0f), DrawableAlign.Value.background("right 25% center"));
        assertNull(at("center left 1px top"));
        assertEquals("right 4.0px top 6.0px", DrawableAlign.write(at("right 4px top 6px")));
        assertEquals(at("30% 10px"), at(DrawableAlign.write(at("30% 10px"))));
        assertNull(at("left right"));
        assertNull(at("10px 10px 10px"));
        assertNull(sized("-4px"));
        assertNull(sized("1px 2px 3px"));
    }

    /** In a 200 by 100 box: 20 by 10 pixels, 4 in from the right and 25% of the height down. */
    @Test
    public void theImageLandsThere() {
        float[] out = new float[4];
        new CgUiImagePainter().fit(CgUiImage.NONE, 0f, 0f, 200f, 100f, sized("20px 10%"), at("right 4px top 25%"), out);
        assertArrayEquals(new float[] {176f, 22.5f, 20f, 10f}, out, 0.01f);
    }
}
