package com.crystalgui.render.image;

import com.crystalgraphics.api.paint.brush.CgTiling;
import com.crystalgui.style.property.visual.border.image.BorderImageRepeat;
import com.crystalgui.style.property.visual.border.image.BorderImageSides;
import com.crystalgui.style.property.visual.border.image.BorderImageSlice;

/**
 * CSS {@code border-image}'s geometry: an image cut into nine and laid over a box's border area, each piece as the
 * rects of the image it shows and where they land.
 *
 * <pre>{@code
 * BorderImageGrid grid = new BorderImageGrid();     // reused: it allocates nothing after this
 * grid.cut(slice, widths, repeat, 48, 48).over(0, 0, 200, 80, border.left, border.top, border.right, border.bottom);
 * grid.pieces((x, y, w, h, sx, sy, sw, sh) -> draw(sx, sy, sw, sh, x, y, w, h));
 * }</pre>
 *
 * <ul>
 *   <li>Source rects are in the image's natural units, destinations in the box's.</li>
 *   <li>A tiled piece's cut tiles come out with their source rect cut to match: nothing needs clipping.</li>
 *   <li>At most {@value #MOST} tiles a piece; past that the rest are left out.</li>
 * </ul>
 *
 * <p>Ported from Chromium's {@code NinePieceImageGrid} and {@code NinePieceImagePainter}
 * ({@code third_party/blink/renderer/core/paint}), BSD-3-Clause.</p>
 */
public final class BorderImageGrid {

    /** Tiles drawn of one piece at most: a 1px tile over a large box is not worth a frame. */
    public static final int MOST = 512;

    /** Takes each tile: where it lands, then the source rect it shows. */
    public interface Tiles {
        void tile(float x, float y, float w, float h, float sx, float sy, float sw, float sh);
    }

    private BorderImageRepeat repeat = BorderImageRepeat.INITIAL;
    private BorderImageSlice slice = BorderImageSlice.INITIAL;
    private BorderImageSides widths = BorderImageSides.WIDTH;
    private float imageWidth, imageHeight;
    private float x, y, width, height;
    // Edges: slice in the image's units, width in the box's
    private float top, right, bottom, left;
    private float topWidth, rightWidth, bottomWidth, leftWidth;

    /** What is cut: the image's natural size and the three properties that cut and lay it. */
    public BorderImageGrid cut(BorderImageSlice slice, BorderImageSides widths, BorderImageRepeat repeat,
                               float imageWidth, float imageHeight) {
        this.slice = slice;
        this.widths = widths;
        this.repeat = repeat;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        return this;
    }

    /** Where it goes: the border image area (the border box grown by its outsets) and the box's border widths. */
    public BorderImageGrid over(float x, float y, float width, float height, float borderLeft, float borderTop,
                                float borderRight, float borderBottom) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        top = slice.top().resolve(imageHeight);
        right = slice.right().resolve(imageWidth);
        bottom = slice.bottom().resolve(imageHeight);
        left = slice.left().resolve(imageWidth);
        topWidth = widths.top().resolve(borderTop, height, top);
        rightWidth = widths.right().resolve(borderRight, width, right);
        bottomWidth = widths.bottom().resolve(borderBottom, height, bottom);
        leftWidth = widths.left().resolve(borderLeft, width, left);
        // Widths that overlap shrink together, by the tighter axis
        float across = leftWidth + rightWidth, down = topWidth + bottomWidth;
        float f = Math.min(across > 0f ? width / across : 1f, down > 0f ? height / down : 1f);
        if (f < 1f) {
            topWidth *= f;
            rightWidth *= f;
            bottomWidth *= f;
            leftWidth *= f;
        }
        // Whole units, as borders are; where the two meet, the starting edge takes the odd one
        if (width - (leftWidth + rightWidth) <= EPSILON) {
            leftWidth = Math.round(leftWidth);
            rightWidth = width - leftWidth;
        } else {
            leftWidth = (float) Math.floor(leftWidth);
            rightWidth = (float) Math.floor(rightWidth);
        }
        if (height - (topWidth + bottomWidth) <= EPSILON) {
            topWidth = Math.round(topWidth);
            bottomWidth = height - topWidth;
        } else {
            topWidth = (float) Math.floor(topWidth);
            bottomWidth = (float) Math.floor(bottomWidth);
        }
        return this;
    }

    private static final float EPSILON = 1f / 64f;

    /** The laid widths of the area's sides, after {@link #over}, in the box's units. */
    float topWidth() {
        return topWidth;
    }

    float rightWidth() {
        return rightWidth;
    }

    float bottomWidth() {
        return bottomWidth;
    }

    float leftWidth() {
        return leftWidth;
    }

    /** Every tile of every piece: corners, edges, then the middle when the slice says {@code fill}. */
    public void pieces(Tiles out) {
        float sourceWidth = imageWidth - left - right, sourceHeight = imageHeight - top - bottom;
        float innerWidth = width - leftWidth - rightWidth, innerHeight = height - topWidth - bottomWidth;
        boolean t = top > 0f && topWidth > 0f, r = right > 0f && rightWidth > 0f;
        boolean b = bottom > 0f && bottomWidth > 0f, l = left > 0f && leftWidth > 0f;
        float x1 = x + width - rightWidth, y1 = y + height - bottomWidth;
        if (t && l) out.tile(x, y, leftWidth, topWidth, 0f, 0f, left, top);
        if (t && r) out.tile(x1, y, rightWidth, topWidth, imageWidth - right, 0f, right, top);
        if (b && l) out.tile(x, y1, leftWidth, bottomWidth, 0f, imageHeight - bottom, left, bottom);
        if (b && r) out.tile(x1, y1, rightWidth, bottomWidth, imageWidth - right, imageHeight - bottom, right, bottom);

        // An edge tiles along its length, at its width over its slice
        float topScale = t ? topWidth / top : 1f, rightScale = r ? rightWidth / right : 1f;
        float bottomScale = b ? bottomWidth / bottom : 1f, leftScale = l ? leftWidth / left : 1f;
        CgTiling across = repeat.horizontal(), down = repeat.vertical();
        if (t) {
            area(out, x + leftWidth, y, innerWidth, topWidth, left, 0f, sourceWidth, top, topScale, topScale, across,
                    CgTiling.STRETCH);
        }
        if (b) {
            area(out, x + leftWidth, y1, innerWidth, bottomWidth, left, imageHeight - bottom, sourceWidth, bottom,
                    bottomScale, bottomScale, across, CgTiling.STRETCH);
        }
        if (l) {
            area(out, x, y + topWidth, leftWidth, innerHeight, 0f, top, left, sourceHeight, leftScale, leftScale,
                    CgTiling.STRETCH, down);
        }
        if (r) {
            area(out, x1, y + topWidth, rightWidth, innerHeight, imageWidth - right, top, right, sourceHeight,
                    rightScale, rightScale, CgTiling.STRETCH, down);
        }
        if (!slice.fill()) return;
        // The middle's tiles are scaled as the edges beside them are
        float middleX = t ? topScale : b ? bottomScale : 1f;
        float middleY = l ? leftScale : r ? rightScale : 1f;
        area(out, x + leftWidth, y + topWidth, innerWidth, innerHeight, left, top, sourceWidth, sourceHeight, middleX,
                middleY, across, down);
    }

    /** One piece: its source rect over its destination, each axis stretched, or tiled at the source's size scaled. */
    private void area(Tiles out, float dx, float dy, float dw, float dh, float sx, float sy, float sw, float sh,
                      float scaleX, float scaleY, CgTiling across, CgTiling down) {
        if (!(dw > 0f && dh > 0f && sw > 0f && sh > 0f)) return;
        Axis h = columns.set(across, dw, sw * scaleX), v = rows.set(down, dh, sh * scaleY);
        int count = 0;
        for (int row = 0; row < v.count; row++) {
            float ty = v.first + row * v.step;
            float y0 = Math.max(0f, ty), y1 = Math.min(dh, ty + v.tile);
            if (y1 - y0 <= 0f) continue;
            for (int column = 0; column < h.count; column++) {
                float tx = h.first + column * h.step;
                float x0 = Math.max(0f, tx), x1 = Math.min(dw, tx + h.tile);
                if (x1 - x0 <= 0f) continue;
                if (++count > MOST) return;
                // A cut tile shows the matching part of its source
                out.tile(dx + x0, dy + y0, x1 - x0, y1 - y0,
                        sx + sw * (x0 - tx) / h.tile, sy + sh * (y0 - ty) / v.tile,
                        sw * (x1 - x0) / h.tile, sh * (y1 - y0) / v.tile);
            }
        }
    }

    private final Axis columns = new Axis(), rows = new Axis();

    /** Where one axis's tiles go, from the destination's start. */
    private static final class Axis {
        float first, step, tile;
        int count;

        Axis set(CgTiling rule, float length, float natural) {
            tile = natural;
            first = 0f;
            step = natural;
            count = 1;
            switch (rule) {
                case ROUND -> {
                    count = Math.max(1, Math.round(length / natural));
                    tile = step = length / count;
                }
                case REPEAT, REPEAT_X, REPEAT_Y -> {
                    // Centred: one tile in the middle, the rest outwards from it
                    float centre = (length - natural) / 2f;
                    int before = (int) Math.ceil(centre / natural - 1e-4f);
                    first = centre - Math.max(0, before) * natural;
                    count = Math.min(MOST, (int) Math.ceil((length - first) / natural - 1e-4f));
                }
                case SPACE -> {
                    count = (int) Math.floor(length / natural);
                    if (count > 0) {
                        // The leftover goes between the tiles and at both ends
                        float space = (length - natural * count) / (count + 1);
                        first = space;
                        step = natural + space;
                    }
                }
                case STRETCH -> {
                    tile = step = length;
                }
            }
            count = Math.min(count, MOST);
            return this;
        }
    }
}
