package com.crystalgui.ui.box;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgCanvasLayer;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.paint.effect.CgShadow;
import com.crystalgraphics.api.vector.CgFillRule;
import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.property.visual.border.BorderStyle;
import com.crystalgui.style.property.visual.border.CornerShape;

/**
 * Painting a box whose corners {@code corner-shape} makes neither round nor {@code bevel}, from vector paths. Those two
 * the canvas's own box draws, and only a dashed border, a border image or glass brings a bevel here.
 */
final class CornerShapes {

    /** Points a quarter curve is flattened to. */
    private static final int SEGMENTS = 24;

    /** The box's outline at {@code x, y}: each corner its shape over its radii. */
    static CgVectorPath outline(float x, float y, float width, float height, BoxPainter.Radii r) {
        CgVectorPath.Builder path = CgVectorPath.builder();
        add(path, x, y, width, height, r);
        return path.build();
    }

    private static void add(CgVectorPath.Builder path, float x, float y, float width, float height, BoxPainter.Radii r) {
        float right = x + width, bottom = y + height;
        float[] p = new float[2];
        path.moveTo(x + r.rxTL, y);
        path.lineTo(right - r.rxTR, y);
        // A corner's curve runs from the side below it to the side beside it; going clockwise reverses two of the four
        for (int i = SEGMENTS; i >= 0; i--) {
            r.shapeTR.point(i / (double) SEGMENTS, p);
            path.lineTo(right - p[0] * r.rxTR, y + p[1] * r.ryTR);
        }
        path.lineTo(right, bottom - r.ryBR);
        for (int i = 0; i <= SEGMENTS; i++) {
            r.shapeBR.point(i / (double) SEGMENTS, p);
            path.lineTo(right - p[0] * r.rxBR, bottom - p[1] * r.ryBR);
        }
        path.lineTo(x + r.rxBL, bottom);
        for (int i = SEGMENTS; i >= 0; i--) {
            r.shapeBL.point(i / (double) SEGMENTS, p);
            path.lineTo(x + p[0] * r.rxBL, bottom - p[1] * r.ryBL);
        }
        path.lineTo(x, y + r.ryTL);
        for (int i = 0; i <= SEGMENTS; i++) {
            r.shapeTL.point(i / (double) SEGMENTS, p);
            path.lineTo(x + p[0] * r.rxTL, y + p[1] * r.ryTL);
        }
        path.close();
    }

    /** The outline {@code top, right, bottom, left} inside the box, its radii less what is beside each corner. */
    static CgVectorPath inner(float width, float height, BoxPainter.Radii r, float top, float right, float bottom,
                              float left) {
        return outline(left, top, Math.max(0f, width - left - right), Math.max(0f, height - top - bottom),
                r.inset(top, right, bottom, left));
    }

    /**
     * The border: the ring between the outline and the one {@code widths} inside it, each side its own colour and
     * style. Widths, colours and styles are top, right, bottom, left.
     */
    static void border(CgCanvas canvas, float width, float height, float[] widths, int[] colours, BorderStyle[] styles,
                       BoxPainter.Radii r) {
        boolean alike = true;
        for (int side = 1; side < 4; side++) {
            alike &= widths[side] == widths[0] && colours[side] == colours[0] && styles[side] == styles[0];
        }
        // groove, ridge, inset and outset shade the top and left otherwise than the others
        if (alike && styles[0] != BorderStyle.GROOVE && styles[0] != BorderStyle.RIDGE && styles[0] != BorderStyle.INSET
                && styles[0] != BorderStyle.OUTSET) {
            side(canvas, width, height, widths, colours[0], styles[0], 0, r);
            return;
        }
        float cx = width / 2f, cy = height / 2f;
        float[][] wedges = {{0f, 0f, width, 0f}, {width, 0f, width, height}, {width, height, 0f, height},
                {0f, height, 0f, 0f}};
        for (int side = 0; side < 4; side++) {
            if (widths[side] <= 0f) continue;
            float[] w = wedges[side];
            canvas.save();
            canvas.clip(CgVectorPath.builder().moveTo(w[0], w[1]).lineTo(w[2], w[3]).lineTo(cx, cy).close().build());
            side(canvas, width, height, widths, colours[side], styles[side], side, r);
            canvas.restore();
        }
    }

    /** One side's style, drawn all the way round: the caller clips it to the side. */
    private static void side(CgCanvas canvas, float width, float height, float[] widths, int colour, BorderStyle style,
                             int side, BoxPainter.Radii r) {
        boolean topLeft = side == BorderLines.TOP || side == BorderLines.LEFT;
        if (BorderLines.stroked(style)) {
            float stroke = widths[side], half = stroke / 2f;
            if (stroke <= 0f) return;
            float length = 2f * (width + height - 2f * stroke);
            canvas.stroke(inner(width, height, r, half, half, half, half),
                    BorderLines.dashes(style, stroke, length, true), colour);
            return;
        }
        switch (style) {
            case DOUBLE -> {
                band(canvas, width, height, widths, r, 0f, 1f / 3f, colour);
                band(canvas, width, height, widths, r, 2f / 3f, 1f, colour);
            }
            case GROOVE, RIDGE -> {
                band(canvas, width, height, widths, r, 0f, 0.5f, BorderLines.edgeColour(style, colour, topLeft));
                band(canvas, width, height, widths, r, 0.5f, 1f, BoxPainter.shaded(colour,
                        style == BorderStyle.GROOVE ? BorderStyle.OUTSET : BorderStyle.INSET, topLeft));
            }
            default -> band(canvas, width, height, widths, r, 0f, 1f, BoxPainter.shaded(colour, style, topLeft));
        }
    }

    /** The ring from {@code from} to {@code to} of the border's widths in from the outline. */
    private static void band(CgCanvas canvas, float width, float height, float[] w, BoxPainter.Radii r, float from,
                             float to, int colour) {
        CgVectorPath.Builder ring = CgVectorPath.builder();
        add(ring, w[3] * from, w[0] * from, width - (w[1] + w[3]) * from, height - (w[0] + w[2]) * from,
                r.inset(w[0] * from, w[1] * from, w[2] * from, w[3] * from));
        float innerWidth = width - (w[1] + w[3]) * to, innerHeight = height - (w[0] + w[2]) * to;
        if (innerWidth > 0f && innerHeight > 0f) {
            add(ring, w[3] * to, w[0] * to, innerWidth, innerHeight,
                    r.inset(w[0] * to, w[1] * to, w[2] * to, w[3] * to));
        }
        canvas.fill(ring.fillRule(CgFillRule.EVEN_ODD).build(), colour);
    }

    /**
     * {@code box-shadow} along the shape, the first shadow on top. A shadow's material is not drawn, only its colour.
     *
     * @param widths the border's, top, right, bottom, left: an inset shadow stays inside them
     */
    static void shadows(CgCanvas canvas, float width, float height, BoxPainter.Radii r, float[] widths,
                        @Nullable CgShadow[] shadows, boolean inset) {
        if (shadows == null) return;
        for (int i = shadows.length - 1; i >= 0; i--) {
            CgShadow s = shadows[i];
            float reach = Math.abs(s.dx()) + Math.abs(s.dy()) + Math.abs(s.spread()) + s.blur() * 2f + 1f;
            canvas.save();
            CgVectorPath.Builder cast = CgVectorPath.builder();
            if (inset) {
                canvas.clip(inner(width, height, r, widths[0], widths[1], widths[2], widths[3]));
                // Everything but the hole, which spreads inwards
                float t = widths[0] + s.spread(), left = widths[3] + s.spread();
                float w = width - widths[1] - widths[3] - 2f * s.spread();
                float h = height - widths[0] - widths[2] - 2f * s.spread();
                cast.addRect(-reach, -reach, width + 2f * reach, height + 2f * reach);
                if (w > 0f && h > 0f) {
                    add(cast, left + s.dx(), t + s.dy(), w, h, r.inset(t, widths[1] + s.spread(),
                            widths[2] + s.spread(), left));
                }
                cast.fillRule(CgFillRule.EVEN_ODD);
            } else {
                // Not under the box itself, as CSS has it
                CgVectorPath.Builder outside = CgVectorPath.builder()
                        .addRect(-reach, -reach, width + 2f * reach, height + 2f * reach);
                add(outside, 0f, 0f, width, height, r);
                canvas.clip(outside.fillRule(CgFillRule.EVEN_ODD).build());
                float w = width + 2f * s.spread(), h = height + 2f * s.spread();
                if (w > 0f && h > 0f) {
                    add(cast, s.dx() - s.spread(), s.dy() - s.spread(), w, h,
                            r.inset(-s.spread(), -s.spread(), -s.spread(), -s.spread()));
                }
            }
            if (s.blur() > 0f) {
                try (CgCanvasLayer layer = canvas.layer(-reach, -reach, width + 2f * reach, height + 2f * reach)
                        .filter(CgFilter.blur(s.blur() / 2f))) {
                    canvas.fill(cast.build(), s.argb());
                }
            } else {
                canvas.fill(cast.build(), s.argb());
            }
            canvas.restore();
        }
    }

    /** {@code box-shadow} along any outline, a spread drawn as a stroke of it. As the other, materials aside. */
    static void shadows(CgCanvas canvas, float width, float height, CgVectorPath outline,
                        @Nullable CgShadow[] shadows, boolean inset) {
        if (shadows == null) return;
        for (int i = shadows.length - 1; i >= 0; i--) {
            CgShadow s = shadows[i];
            float reach = Math.abs(s.dx()) + Math.abs(s.dy()) + Math.abs(s.spread()) + s.blur() * 2f + 1f;
            CgVectorPath around = CgVectorPath.builder().addRect(-reach, -reach, width + 2f * reach, height + 2f * reach)
                    .add(outline).fillRule(CgFillRule.EVEN_ODD).build();
            canvas.save();
            canvas.clip(inset ? outline : around);
            try (CgCanvasLayer layer = canvas.layer(-reach, -reach, width + 2f * reach, height + 2f * reach)) {
                if (s.blur() > 0f) layer.filter(CgFilter.blur(s.blur() / 2f));
                canvas.save().translate(s.dx(), s.dy());
                canvas.fill(inset ? around : outline, s.argb());
                if (s.spread() > 0f) canvas.stroke(outline, CgStroke.of(2f * s.spread()), s.argb());
                canvas.restore();
            }
            canvas.restore();
        }
    }

    private CornerShapes() {
    }
}
