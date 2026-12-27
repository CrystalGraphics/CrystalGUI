package com.crystalgui.workbench.preview;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.image.CgImage;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.widget.canvas.WorldRect;
import com.crystalgui.widget.display.UIImage;

import javax.annotation.Nullable;

/** A picture, on a {@link PictureCanvas} with the grid between its pixels over it, or by itself in a {@link PictureCard}. */
final class PictureElement extends UIImage {

    static final String CLASS = "picture-canvas-picture";

    /** From this many screen pixels to one of the picture's, its pixels are drawn square and the grid shows: both IDEs' 3. */
    private static final float PIXELS_SHOW = 3f;
    private static final int GRID = 0x59808080;

    @Nullable
    private final PictureCanvas canvas;
    @Nullable
    private SvgPicture drawing;
    @Nullable
    private CgImage image;
    @Nullable
    private CgBrush brush;

    PictureElement(@Nullable PictureCanvas canvas) {
        this.canvas = canvas;
        addClass(CLASS);
    }

    void show(@Nullable SvgPicture next, @Nullable CgImage pixels) {
        if (drawing != null && drawing != next) drawing.release();
        if (image != null && image != pixels) image.release();
        drawing = next;
        image = pixels;
        brush = next != null ? CgBrush.svg(next) : pixels != null ? CgBrush.image(pixels) : null;
        Box box = box();
        if (box != null) box.markLayoutDirty();
        repaint();
    }

    @Nullable
    CgImage image() {
        return image;
    }

    float pictureWidth() {
        return drawing != null ? drawing.naturalWidth() : image != null ? image.width() : 0f;
    }

    float pictureHeight() {
        return drawing != null ? drawing.naturalHeight() : image != null ? image.height() : 0f;
    }

    @Override
    protected Size naturalSize() {
        return new Size(pictureWidth(), pictureHeight());
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        float width = box.width(), height = box.height();
        if (brush == null || width <= 0f || height <= 0f) return;
        CgCanvas out = ctx.canvas();
        long loading = out.incompleteDraws();
        boolean close = out.deviceScale() * width / Math.max(1f, pictureWidth()) >= PIXELS_SHOW;
        CgBrush drawn = image != null ? brush.sampler(close ? CgSampler.NEAREST_CLAMP : CgSampler.BILINEAR_CLAMP)
                : brush.color(computedStyle().get(StylePropertyRegistry.COLOR));
        out.image(drawn, 0f, 0f, width, height);
        if (canvas != null && canvas.isGridShown() && close) grid(out, width, height);
        if (out.incompleteDraws() != loading) repaint();
    }

    /** One line a screen pixel wide between the picture's, only where the canvas is looking. */
    private void grid(CgCanvas out, float width, float height) {
        WorldRect seen = canvas.visibleWorldRect();
        float line = 1f / out.deviceScale();
        float left = Math.max(0f, seen.x()), top = Math.max(0f, seen.y());
        float right = Math.min(width, seen.x() + seen.width()), bottom = Math.min(height, seen.y() + seen.height());
        if (right <= left || bottom <= top) return;
        for (int x = (int) Math.ceil(left); x <= right; x++) out.fill(x - line * 0.5f, top, line, bottom - top, GRID);
        for (int y = (int) Math.ceil(top); y <= bottom; y++) out.fill(left, y - line * 0.5f, right - left, line, GRID);
    }
}
