package com.crystalgui.style.property.visual.image;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.CssParsingUtil;

/** {@code url()}: every way to write one, and what it becomes. */
public class ImageUrlTest {

    private static final String DATA = "data:image/gif;base64,R0lGODlhAQABAAAAACw=";

    private static CgUiImage.Picture picture(String css) {
        CgUiImage image = ImageValue.parse(css);
        assertTrue(css + " gave " + image, image instanceof CgUiImage.Picture);
        return (CgUiImage.Picture) image;
    }

    @Test
    public void quotedOrNot() {
        for (String css : new String[] {"url(mymod:a.png)", "url(\"mymod:a.png\")", "url('mymod:a.png')",
                "URL( mymod:a.png )", "url( \"mymod:a.png\" )"}) {
            assertEquals(css, "mymod:a.png", picture(css).path());
        }
        assertNull(ImageValue.parse("url()"));
        assertNull(ImageValue.parse("url(\"\")"));
    }

    @Test
    public void aDataUrlKeepsItsCommas() {
        assertEquals(DATA, picture("url(" + DATA + ")").path());
        assertEquals(DATA, picture("url(\"" + DATA + "\")").path());
        assertEquals(DATA, picture("image(\"" + DATA + "\")").path());
        CgUiImage layers = ImageValue.parse("url(" + DATA + "), url(mymod:b.png)");
        assertTrue(layers instanceof CgUiImage.Layers);
        List<CgUiImage> each = ((CgUiImage.Layers) layers).layers();
        assertEquals(2, each.size());
        assertEquals(DATA, ((CgUiImage.Picture) each.get(0)).path());
    }

    @Test
    public void imageAndSpriteTakeUrls() {
        assertEquals("mymod:a.png", picture("image(url(mymod:a.png), \"0 0 8 8\")").path());
        CgUiImage.Picture sliced = picture("sprite(url(\"mymod:p.png\"), \"0 0 16 16\", \"4 4 4 4\")");
        assertEquals("mymod:p.png", sliced.path());
        assertEquals(16, sliced.w());
    }

    @Test
    public void anSvgIsAnIconByPath() {
        CgUiImage image = ImageValue.parse("url(mymod:icons/a.SVG#top)");
        assertTrue(image instanceof CgUiImage.Icon);
        assertEquals("mymod:icons/a.SVG#top", ((CgUiImage.Icon) image).source());
        assertEquals("url(\"mymod:icons/a.SVG#top\")", image.css());
        assertEquals(image, ImageValue.parse(image.css()));
        assertTrue("a data: URL is its type", ImageValue.parse("url(data:image/png,x.svg)") instanceof CgUiImage.Picture);
        assertTrue(ImageValue.parse("url(\"data:image/svg+xml,<svg/>\")") instanceof CgUiImage.Icon);
        assertTrue(ImageValue.parse("url(https://example.com/a.svg?v=2)") instanceof CgUiImage.Icon);
    }

    @Test
    public void whatAUrlMakesWritesItselfBack() {
        for (String css : new String[] {"url(mymod:a.png)", "url(" + DATA + ")"}) {
            CgUiImage parsed = ImageValue.parse(css);
            assertEquals(parsed, ImageValue.parse(parsed.css()));
        }
        assertEquals("image", ImageKinds.matching("url(a.png)").id());
    }

    @Test
    public void commasInStringsDoNotSplit() {
        assertEquals(List.of("a", " \"b,c\"", " 'd),e'", " f(g, h)"),
                CssParsingUtil.splitTopLevelCommas("a, \"b,c\", 'd),e', f(g, h)"));
        assertEquals(List.of("\"a\\\",b\"", "c"), CssParsingUtil.splitTopLevelCommas("\"a\\\",b\",c"));
    }
}
