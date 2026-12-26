package com.crystalgui.style.property.visual.image;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.sheet.StyleSheet;

/** {@code image-set()}: what it reads, and which option a device scale draws. */
public class ImageSetTest {

    private static CgUiImage.ImageSet set(String css) {
        return (CgUiImage.ImageSet) ImageValue.parse(css);
    }

    private static String path(CgUiImage.ImageSet set, float scale) {
        return ((CgUiImage.Picture) set.pick(scale).image()).path();
    }

    @Test
    public void picksTheSmallestThatCoversElseTheLargest() {
        CgUiImage.ImageSet set = set("image-set(\"a:3.png\" 3x, \"a:1.png\" 1x, url(a:2.png) 2x)");
        assertEquals("a:1.png", path(set, 1f));
        assertEquals("a:2.png", path(set, 1.5f));
        assertEquals("a:2.png", path(set, 2f));
        assertEquals("a:3.png", path(set, 2.5f));
        assertEquals("a:3.png", path(set, 4f));
        assertEquals("a:1.png", path(set, 0.5f));
    }

    @Test
    public void unitsAndDefaults() {
        CgUiImage.ImageSet set = set("image-set(\"a:a.png\", \"a:b.png\" 192dpi, \"a:c.png\" 3dppx)");
        assertEquals(1f, set.options().get(0).resolution(), 0f);
        assertEquals(2f, set.options().get(1).resolution(), 1e-4f);
        assertEquals(3f, set.options().get(2).resolution(), 0f);
        assertEquals(set, set(set.css()));
    }

    @Test
    public void anUnreadableTypeIsDroppedAndTheFirstOfAResolutionKept() {
        CgUiImage.ImageSet set = set("image-set(\"a:a.avif\" type(\"image/avif\"), \"a:w.webp\" type(\"image/webp\"), "
                + "\"a:late.png\" 1x)");
        assertEquals(1, set.options().size());
        assertEquals("a:w.webp", path(set, 1f));
        assertEquals(CgUiImage.NONE, ImageValue.parse("image-set(\"a:a.avif\" type(\"image/avif\"))"));
    }

    @Test
    public void aGradientCanBeAnOption() {
        CgUiImage.ImageSet set = set("image-set(linear-gradient(red, blue) 2x)");
        assertEquals(true, set.options().get(0).image() instanceof CgUiImage.Gradient);
    }

    @Test
    public void whatIsNotOne() {
        for (String bad : new String[] {"image-set()", "image-set(\"a:a.png\" -1x)", "image-set(\"a:a.png\" 1x 2x)",
                "image-set(\"a:a.png\" wide)", "image-set(image-set(\"a:a.png\") 2x)", "image-set(none 1x)"}) {
            assertNull(bad, ImageValue.parse(bad));
        }
        // Valid CSS, and a candidate of no resolution is never drawn
        assertSame(CgUiImage.NONE, ImageValue.parse("image-set(\"a:a.png\" 0x)"));
    }

    @Test
    public void itsStringsResolveAgainstTheSheet() {
        StyleSheet sheet = StyleSheet.parse(".a { background-image: image-set(\"one.png\" 1x, url(two.png) 2x); }",
                "mymod:ui/menus/menu.css");
        CgUiImage.ImageSet set = (CgUiImage.ImageSet) sheet.getRules().get(0).declarations().get(0).value().compute();
        assertEquals("mymod:ui/menus/one.png", path(set, 1f));
        assertEquals("mymod:ui/menus/two.png", path(set, 2f));
        // A type() string is not a URL
        sheet = StyleSheet.parse(".a { background-image: image-set(\"one.png\" type(\"image/png\")); }",
                "mymod:ui/menus/menu.css");
        set = (CgUiImage.ImageSet) sheet.getRules().get(0).declarations().get(0).value().compute();
        assertEquals("mymod:ui/menus/one.png", path(set, 1f));
    }
}
