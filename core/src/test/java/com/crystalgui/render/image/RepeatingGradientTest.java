package com.crystalgui.render.image;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

import com.crystalgraphics.api.paint.gradient.CgGradient;
import com.crystalgui.style.property.visual.image.ImageValue;

/** {@code repeating-*-gradient()}: the stretch between the first and last stop, over and over. */
public class RepeatingGradientTest {

    private static CgUiImage.Gradient read(String css) {
        CgUiImage image = new ImageValue(css).compute();
        assertNotNull(css, image);
        return (CgUiImage.Gradient) image;
    }

    @Test
    public void itRepeatsFromTheFirstStopToTheLast() {
        CgGradient paint = read("repeating-linear-gradient(90deg, red 0%, blue 10%, red 20%)").paint(100f, 10f);
        for (float at : new float[] {0f, 0.2f, 0.4f, 0.8f}) assertEquals("red at " + at, 0xFFFF0000, paint.colorAt(at));
        for (float at : new float[] {0.1f, 0.5f, 0.9f}) assertEquals("blue at " + at, 0xFF0000FF, paint.colorAt(at));
    }

    @Test
    public void aStartPastZeroRepeatsBackwardsToo() {
        CgGradient paint = read("repeating-linear-gradient(90deg, red 40%, blue 60%)").paint(100f, 10f);
        assertEquals("one period before the first stop", 0xFFFF0000, paint.colorAt(0.2f));
        int here = paint.colorAt(0.1f), there = paint.colorAt(0.5f);
        assertEquals(there >> 16 & 0xFF, here >> 16 & 0xFF, 2);
        assertEquals(there & 0xFF, here & 0xFF, 2);
    }

    @Test
    public void itWritesItsOwnName() {
        assertEquals("repeating-conic-gradient(#ff0000, #0000ff 25%)",
                read("repeating-conic-gradient(red, blue 25%)").css().toLowerCase());
        assertEquals(read("repeating-radial-gradient(red, blue 25%)"), read(read("repeating-radial-gradient(red, blue 25%)").css()));
    }
}
