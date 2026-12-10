package com.crystalgui.ui.box;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgCanvasBox;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgStrokeCap;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.property.visual.border.BorderStyle;
import org.jetbrains.annotations.Nullable;

/**
 * The border line styles one ring cannot draw: {@code double}, {@code groove} and {@code ridge} are a ring at the edge
 * ({@link #edgeWidth}) with another inside it, and {@code dotted} and {@code dashed} are strokes along the border's
 * middle. Sides are held top, right, bottom, left. Dots and dashes follow round corners only where the four sides are
 * alike; otherwise each side is stroked straight, starting and ending on a mark.
 */
final class BorderLines {

    static final int TOP = 0, RIGHT = 1, BOTTOM = 2, LEFT = 3;

    /** Whether the side's stroke is drawn here rather than by a ring. */
    static boolean stroked(BorderStyle style) {
        return style == BorderStyle.DOTTED || style == BorderStyle.DASHED;
    }

    /** How much of a side of {@code width} the ring at the border's edge covers. */
    static float edgeWidth(BorderStyle style, float width) {
        return switch (style) {
            case DOUBLE -> width / 3f;
            case GROOVE, RIDGE -> width / 2f;
            case DOTTED, DASHED -> 0f;
            default -> width;
        };
    }

    /** The edge ring's colour: {@code groove} starts as {@code inset} and {@code ridge} as {@code outset}. */
    static int edgeColour(BorderStyle style, int argb, boolean topLeft) {
        BorderStyle as = style == BorderStyle.GROOVE ? BorderStyle.INSET
                : style == BorderStyle.RIDGE ? BorderStyle.OUTSET : style;
        return BoxPainter.shaded(argb, as, topLeft);
    }

    /** What is left to draw once the edge ring is down: the inner ring, then the strokes. */
    static void paint(CgCanvas canvas, float width, float height, float[] widths, int[] colours, BorderStyle[] styles,
                      @Nullable CgCornerRadii corners) {
        inner(canvas, width, height, widths, colours, styles, corners);
        // Square corners are stroked side by side, so that every one has a mark in it
        if (corners != null && alike(widths, colours, styles)) {
            if (stroked(styles[TOP]) && widths[TOP] > 0f) ring(canvas, width, height, widths[TOP], colours[TOP], styles[TOP], corners);
            return;
        }
        for (int side = TOP; side <= LEFT; side++) {
            if (!stroked(styles[side]) || widths[side] <= 0f) continue;
            float half = widths[side] / 2f;
            boolean across = side == TOP || side == BOTTOM;
            float x0 = side == RIGHT ? width - half : side == LEFT ? half : 0f;
            float y0 = side == BOTTOM ? height - half : side == TOP ? half : 0f;
            float x1 = across ? width : x0, y1 = across ? y0 : height;
            canvas.stroke(CgVectorPath.builder().moveTo(x0, y0).lineTo(x1, y1).build(),
                    dashes(styles[side], widths[side], across ? width : height, false), colours[side]);
        }
    }

    private static boolean alike(float[] widths, int[] colours, BorderStyle[] styles) {
        for (int side = RIGHT; side <= LEFT; side++) {
            if (widths[side] != widths[TOP] || colours[side] != colours[TOP] || styles[side] != styles[TOP]) return false;
        }
        return true;
    }

    private static void inner(CgCanvas canvas, float width, float height, float[] widths, int[] colours,
                              BorderStyle[] styles, @Nullable CgCornerRadii corners) {
        float[] offset = new float[4], ring = new float[4];
        int[] argb = new int[4];
        boolean any = false;
        for (int side = TOP; side <= LEFT; side++) {
            BorderStyle style = styles[side];
            if (style != BorderStyle.DOUBLE && style != BorderStyle.GROOVE && style != BorderStyle.RIDGE) continue;
            ring[side] = edgeWidth(style, widths[side]);
            offset[side] = widths[side] - ring[side];
            argb[side] = style == BorderStyle.DOUBLE ? colours[side] : BoxPainter.shaded(colours[side],
                    style == BorderStyle.GROOVE ? BorderStyle.OUTSET : BorderStyle.INSET, side == TOP || side == LEFT);
            any |= ring[side] > 0f;
        }
        if (!any) return;
        CgCanvasBox box = canvas.box(offset[LEFT], offset[TOP], width - offset[LEFT] - offset[RIGHT],
                        height - offset[TOP] - offset[BOTTOM])
                .border(ring[TOP], ring[RIGHT], ring[BOTTOM], ring[LEFT], argb[TOP], argb[RIGHT], argb[BOTTOM], argb[LEFT]);
        if (corners != null) {
            box.radii(BoxPainter.insetCorners(corners, offset[LEFT], offset[TOP], offset[RIGHT], offset[BOTTOM]));
        }
        box.draw();
    }

    /** One stroke round the whole border, following its corners. */
    private static void ring(CgCanvas canvas, float width, float height, float stroke, int argb, BorderStyle style,
                             @Nullable CgCornerRadii corners) {
        float half = stroke / 2f;
        float l = half, t = half, r = width - half, b = height - half;
        if (r <= l || b <= t) return;
        CgCornerRadii c = corners == null ? null : BoxPainter.insetCorners(corners, half, half, half, half);
        float tlx = c == null ? 0f : c.topLeftX(), tly = c == null ? 0f : c.topLeftY();
        float trx = c == null ? 0f : c.topRightX(), try_ = c == null ? 0f : c.topRightY();
        float brx = c == null ? 0f : c.bottomRightX(), bry = c == null ? 0f : c.bottomRightY();
        float blx = c == null ? 0f : c.bottomLeftX(), bly = c == null ? 0f : c.bottomLeftY();
        CgVectorPath.Builder path = CgVectorPath.builder().moveTo(l + tlx, t).lineTo(r - trx, t);
        if (trx > 0f && try_ > 0f) path.arcTo(trx, try_, 0f, false, true, r, t + try_);
        path.lineTo(r, b - bry);
        if (brx > 0f && bry > 0f) path.arcTo(brx, bry, 0f, false, true, r - brx, b);
        path.lineTo(l + blx, b);
        if (blx > 0f && bly > 0f) path.arcTo(blx, bly, 0f, false, true, l, b - bly);
        path.lineTo(l, t + tly);
        if (tlx > 0f && tly > 0f) path.arcTo(tlx, tly, 0f, false, true, l + tlx, t);
        float length = 2f * (r - l + b - t) - (tlx + trx + brx + blx + tly + try_ + bry + bly) * (1f - 0.7854f);
        canvas.stroke(path.close().build(), dashes(style, stroke, length, true), argb);
    }

    /**
     * Round dots a width apart, or dashes of three widths with gaps the same, stretched so a whole number fits
     * {@code length}. An open line starts and ends on a mark.
     */
    private static CgStroke dashes(BorderStyle style, float width, float length, boolean closed) {
        CgStroke stroke = CgStroke.of(width);
        if (style == BorderStyle.DOTTED) {
            float step = closed ? length / Math.max(1, Math.round(length / (2f * width)))
                    : Math.max(0f, length - width) / Math.max(1, Math.round((length - width) / (2f * width)));
            stroke = stroke.cap(CgStrokeCap.ROUND).dash(0.001f, Math.max(0.001f, step - 0.001f));
            return closed ? stroke : stroke.dashOffset(-width / 2f);
        }
        float dash = 3f * width;
        int marks = closed ? Math.max(1, Math.round(length / (2f * dash)))
                : Math.max(1, Math.round((length / dash + 1f) / 2f));
        float unit = length / (closed ? 2 * marks : 2 * marks - 1);
        return stroke.dash(unit, unit);
    }

    private BorderLines() {
    }
}
