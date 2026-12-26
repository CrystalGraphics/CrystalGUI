package com.crystalgui.widget.display;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;

/** {@code image}: sized by its picture, as an {@code <img>} is. */
public class UIImageTest extends UiDocumentTestBase {

    private static final String STAR = "crystalgui:textures/gallery/star.png";

    /** The box of an image under {@code css}, laid out in a row that does not stretch it. */
    private Box laid(UIImage image, String css) {
        document.styles().addStylesheet(StyleSheet.parse(
                "#row { flex-direction: row; align-items: flex-start; width: 800px; height: 800px; } " + css));
        document.append(at("row", 0, 0, 800, 800).append(image));
        frame();
        frame();
        return image.box();
    }

    private static float[] naturalSize() {
        CgUiImagePainter images = new CgUiImagePainter();
        CgUiImage star = CgUiImage.Picture.of(STAR);
        return new float[] {images.intrinsicWidth(star), images.intrinsicHeight(star)};
    }

    @Test
    public void takesThePicturesSize() {
        float[] natural = naturalSize();
        assertTrue("the picture reads: " + natural[0], natural[0] > 0f);
        Box box = laid(new UIImage(STAR), "");
        assertEquals(natural[0], box.width(), 0.5f);
        assertEquals(natural[1], box.height(), 0.5f);
    }

    @Test
    public void oneSideGivenKeepsThePicturesShape() {
        float[] natural = naturalSize();
        Box box = laid(new UIImage(STAR), "image { width: 40px; }");
        assertEquals(40f, box.width(), 0.5f);
        assertEquals(40f * natural[1] / natural[0], box.height(), 0.5f);
    }

    @Test
    public void paddingIsAroundThePicture() {
        float[] natural = naturalSize();
        Box box = laid(new UIImage(STAR), "image { padding: 6px; }");
        assertEquals(natural[0] + 12f, box.width(), 0.5f);
    }

    @Test
    public void aMaxWidthShrinksItInProportion() {
        float[] natural = naturalSize();
        Box box = laid(new UIImage(STAR), "image { max-width: 24px; }");
        assertEquals(24f, box.width(), 0.5f);
        assertEquals(24f * natural[1] / natural[0], box.height(), 0.5f);
    }

    @Test
    public void srcIsAPathOrACssImage() {
        UIImage image = new UIImage(STAR);
        assertEquals(CgUiImage.Picture.of(STAR), image.source());
        image.src().set("icon(\"crystalgui:status/warning\")");
        assertTrue(image.source().toString(), image.source() instanceof CgUiImage.Icon);
        image.src().set("mymod:textures/gui/lantern.svg");
        assertTrue("an svg is drawn as shapes: " + image.source(), image.source() instanceof CgUiImage.Icon);
        image.src().set("");
        assertEquals(CgUiImage.NONE, image.source());
    }

    @Test
    public void aSourceSetInJavaIsWrittenToSrc() {
        UIImage image = new UIImage();
        CgUiImage star = CgUiImage.Picture.of(STAR);
        image.source(star);
        assertEquals(star, image.source());
        assertTrue(image.src().get(), image.src().get().contains(STAR));
    }
}
