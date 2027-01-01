package com.crystalgui.workbench.preview;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.api.paint.pattern.CgGrid;
import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.BoxPainter;
import com.crystalgui.widget.display.UIImage;

import java.util.Arrays;
import javax.annotation.Nullable;

import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.render.SvgHit;
import com.crystalgraphics.svg.render.SvgPainter;

/** A picture, on a {@link PictureCanvas} with the grid between its pixels over it, or by itself in a {@link PictureCard}. */
final class PictureElement extends UIImage {

    static final String CLASS = "picture-canvas-picture";

    /** From this many screen pixels to one of the picture's, its pixels are drawn square and the grid shows: both IDEs' 3. */
    private static final float PIXELS_SHOW = 3f;
    private static final CgGrid GRID = CgGrid.lines(0x59808080).cell(1f);
    /** A transparency square, in the canvas's pixels at any zoom. */
    private static final float SQUARE = 8f;

    @Nullable
    private final PictureCanvas canvas;
    @Nullable
    private SvgPicture drawing;
    @Nullable
    private CgImage image;
    @Nullable
    private CgBrush brush;
    /** The size of it drawn, and the last one the others were let go for. */
    @Nullable
    private CgImage drawnAs, keptFor;

    /** Kept from paint to paint, for where the sheet rounds it. */
    @Nullable
    private CgCornerRadii corners;

    /** The shape marked over a drawing: the corners of its box, in viewBox units. Null for none. */
    @Nullable
    private float[] outline;

    void outline(@Nullable float[] corners) {
        if (Arrays.equals(outline, corners)) return;
        outline = corners;
        repaint();
    }

    /** The shape of the drawing at {@code (x, y)} in this element's own space, or null. */
    @Nullable
    SvgNode shapeAt(float x, float y) {
        Box box = box();
        if (drawing == null || box == null) return null;
        return SvgHit.shapeAt(drawing.document(), x, y, box.width(), box.height());
    }

    /** Where the viewBox is drawn in this element: x, y and the two scales. */
    private float[] viewBoxFit(SvgDocument svg, float width, float height) {
        float[] box = svg.viewBox();
        return SvgPainter.fit(box == null ? 0f : box[0], box == null ? 0f : box[1], box == null ? width : box[2],
                box == null ? height : box[3], svg.aspect(), 0f, 0f, width, height);
    }

    private void paintOutline(CgCanvas out, float width, float height) {
        if (outline == null || drawing == null) return;
        float[] fit = viewBoxFit(drawing.document(), width, height);
        CgVectorPath.Builder path = CgVectorPath.builder();
        for (int i = 0; i < 8; i += 2) {
            float x = fit[0] + outline[i] * fit[2], y = fit[1] + outline[i + 1] * fit[3];
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        // One and a half screen pixels, whatever the canvas's zoom
        float line = 1.5f / (canvas == null ? 1f : canvas.getZoom());
        out.stroke(path.close().build(), CgStroke.of(line), computedStyle().argb(StylePropertyRegistry.OUTLINE_COLOR));
    }

    PictureElement(@Nullable PictureCanvas canvas) {
        this.canvas = canvas;
        addClass(CLASS);
    }

    void show(@Nullable SvgPicture next, @Nullable CgImage pixels) {
        if (drawing != null && drawing != next) drawing.release();
        if (image != null && image != pixels) image.release();
        drawing = next;
        image = pixels;
        outline = null;
        drawnAs = keptFor = null;
        brush = next != null ? CgBrush.svg(next) : pixels != null ? CgBrush.image(pixels) : null;
        Box box = box();
        if (box != null) box.markLayoutDirty();
        repaint();
    }

    @Nullable
    CgImage image() {
        return image;
    }

    /** Each size a zoom passed through is decoded, in memory and on the GPU: once it rests, only the one drawn is kept. */
    void letGoOfOtherSizes() {
        if (drawnAs == null || drawnAs == keptFor || !drawnAs.loaded()) return;
        keptFor = drawnAs;
        image.keepOnly(drawnAs);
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
        if (image != null) drawnAs = close ? image : image.sized(width * out.deviceScale(), height * out.deviceScale());
        // Drawn here with the picture, not as its CSS background: a background's size would follow a zoom a frame late.
        // The sheet's background is the squares between these
        int squares = computedStyle().argb(StylePropertyRegistry.BORDER_TOP_COLOR);
        if (squares >>> 24 != 0) {
            out.fill(0f, 0f, width, height, CgGrid.checker(squares, 0).cell(canvas == null ? SQUARE : SQUARE / canvas.getZoom()));
        }
        corners = BoxPainter.contentCorners(box, computedStyle(), corners);
        if (corners != null) {
            out.save();
            out.clip(0f, 0f, width, height, corners);
        }
        out.image(drawn, 0f, 0f, width, height);
        if (corners != null) out.restore();
        paintOutline(out, width, height);
        if (canvas != null && canvas.isGridShown() && close) out.fill(0f, 0f, width, height, GRID.width(1f / out.deviceScale()));
        if (out.incompleteDraws() != loading) repaint();
    }
}
