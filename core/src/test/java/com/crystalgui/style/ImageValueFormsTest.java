package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ObjectFit;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.image.ImageKinds;

/** CSS's forms of image(), cross-fade(), a gradient's centre, object-fit and contrast-color(). */
public class ImageValueFormsTest {

    @Test
    public void imageTakesAColourAndRefusesWhatIsNoPath() {
        assertEquals(CgUiImage.color(0xFFFF0000), ImageKinds.parse("image(red)"));
        assertNotNull(ImageKinds.parse("image(\"mymod:a.png\")"));
        assertNull(ImageKinds.parse("image()"));
        assertNull(ImageKinds.parse("image(none)"));
        assertNull(ImageKinds.parse("image(notacolor)"));
        assertNull(ImageKinds.parse("image(red, blue)"));
    }

    @Test
    public void crossFadeTakesAColourByName() {
        assertNotNull(ImageKinds.parse("cross-fade(url(mymod:a.png) 40%, transparent)"));
        assertEquals(ImageKinds.parse("cross-fade(red 75%, blue)"), ImageKinds.parse("cross-fade(red, 25% blue)"));
        assertEquals(ImageKinds.parse("cross-fade(red 50%, blue)"), ImageKinds.parse("cross-fade(red, blue)"));
    }

    @Test
    public void aGradientCentreKeepsItsOrder() {
        assertNotNull(ImageKinds.parse("radial-gradient(at top left, red, blue)"));
        assertNotNull(ImageKinds.parse("radial-gradient(at right 30% top 60px, red, blue)"));
        assertNull(ImageKinds.parse("radial-gradient(at top 0px, red, blue)"));
    }

    @Test
    public void objectFitScalesDown() {
        assertEquals(ObjectFit.SCALE_DOWN, StylePropertyRegistry.OBJECT_FIT.valueParser.parse("scale-down").compute());
    }

    @Test
    public void contrastColorIsBlackOrWhite() {
        assertEquals(Integer.valueOf(0xFFFFFFFF), ColorValue.parseCssColor("contrast-color(navy)"));
        assertEquals(Integer.valueOf(0xFF000000), ColorValue.parseCssColor("contrast-color(pink)"));
        assertNull(ColorValue.parseCssColor("contrast-color(nope)"));
    }
}
