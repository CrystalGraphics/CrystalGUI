package com.crystalgui.style;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.DrawableFit;

/** How big an SVG named by {@code url()} is drawn in a 90 by 90 box, as Chrome sizes it. */
public class SvgBackgroundSizeTest {

    private final CgUiImagePainter painter = new CgUiImagePainter();

    private float[] drawn(String root, DrawableFit fit) {
        String url = "data:image/svg+xml,<svg xmlns='http://www.w3.org/2000/svg' " + root
                + "><rect width='10' height='10'/></svg>";
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (SvgPicture.of(url) == null && System.nanoTime() < deadline) Thread.yield();
        CgUiImage image = new CgUiImage.Icon(url, false, 0xFFFFFFFF, false, 0f, null);
        float[] out = new float[4];
        painter.fit(image, 0f, 0f, 90f, 90f, fit, new DrawableAlign.Value("0% 0%").compute(), out);
        return out;
    }

    private void at(float width, float height, float[] out) {
        assertArrayEquals(new float[] {0f, 0f, width, height}, out, 0.01f);
    }

    @Test
    public void autoIsTheFilesOwnSizeElseContain() {
        at(100f, 50f, drawn("width='100' height='50'", DrawableFit.NONE));
        at(90f, 45f, drawn("viewBox='0 0 100 50'", DrawableFit.NONE));
        at(90f, 90f, drawn("", DrawableFit.NONE));
    }

    @Test
    public void aFileWithNoRatioFillsWhereItsShapeWouldBeKept() {
        at(90f, 45f, drawn("viewBox='0 0 100 50'", DrawableFit.CONTAIN));
        at(90f, 90f, drawn("viewBox='0 0 100 50' preserveAspectRatio='none'", DrawableFit.CONTAIN));
        at(90f, 90f, drawn("viewBox='0 0 100 50' preserveAspectRatio='none'", DrawableFit.NONE));
    }
}
