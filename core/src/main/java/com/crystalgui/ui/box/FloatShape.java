package com.crystalgui.ui.box;

import com.crystalgraphics.api.text.CgLineShape;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.compat.WebCompat;
import dev.vfyjxf.taffy.geometry.FloatRect;

import java.util.List;

/**
 * CSS {@code shape-outside} and {@code shape-margin}: what a float takes of each line beside it, as thin cuts. Other
 * floats still go round its margin box. Shapes and boxes only; an image or gradient leaves the margin box.
 */
final class FloatShape {

    /** How finely a shape is followed, in CSS pixels. */
    private static final float BAND = 1f;
    private static final int CORNER = 16;

    private FloatShape() {
    }

    /**
     * Adds what {@code box}'s shape cuts from the lines, and answers whether it has one.
     *
     * @param y      the top of its margin box in the run
     * @param width  its margin box's width
     * @param taken  what the floats before it already take from its side
     * @param across the containing block's width, which a percentage margin is of
     */
    static boolean cuts(Box box, float y, float width, float height, float taken, boolean right, float across,
                        List<CgLineShape.Cut> out) {
        ComputedStyle style = box.node.computedStyle();
        String written = style.get(WebCompat.SHAPE_OUTSIDE);
        if (written.equals("none")) return false;
        ClipPath shape = ClipPath.parse(written);
        if (shape == null || shape == ClipPath.NONE) return false;
        if (shape.box() == null) shape = shape.in(ClipPath.GeometryBox.MARGIN_BOX);
        LengthPercent apart = LengthPercent.parse(style.get(WebCompat.SHAPE_MARGIN));
        float margin = apart == null ? 0f : Math.max(0f, apart.resolve(across));
        float[] points;
        int[] ends;
        ClipPath.Outlines outlines = ClipGeometry.outlines(shape, box);
        if (outlines != null) {
            points = outlines.points();
            ends = outlines.ends();
        } else {
            float[] rect = new float[ClipGeometry.RECT];
            ClipGeometry.rect(shape, box, rect);
            // A rounded rectangle grows by its margin exactly
            if (rect[2] <= 0f || rect[3] <= 0f) return true;
            points = outline(rect, margin);
            ends = new int[]{points.length};
            margin = 0f;
        }
        FloatRect own = box.margin();
        float[] span = new float[2];
        float from = Float.NaN, cut = 0f;
        for (float at = 0f; ; at += BAND) {
            float next = Float.NaN;
            if (at < height) {
                float top = at - own.top, under = Math.min(height, at + BAND) - own.top;
                if (spans(points, ends, top - margin, under + margin, span)) {
                    // The float area stops at the margin box
                    float left = Math.max(0f, span[0] - margin + own.left);
                    float to = Math.min(width, span[1] + margin + own.left);
                    if (to > left) next = taken + (right ? width - left : to);
                }
            }
            if (Float.compare(next, cut) != 0 || at >= height) {
                if (!Float.isNaN(from) && !Float.isNaN(cut)) {
                    out.add(new CgLineShape.Cut(y + from, y + Math.min(at, height), cut, right));
                }
                from = at;
                cut = next;
            }
            if (at >= height) return true;
        }
    }

    /** The leftmost and rightmost of the outlines between two heights, in {@code into}; false where none reaches. */
    private static boolean spans(float[] p, int[] ends, float top, float bottom, float[] into) {
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int c = 0, start = 0; c < ends.length; start = ends[c], c++) {
            for (int i = start, last = ends[c] - 2; i < ends[c]; last = i, i += 2) {
                float ax = p[last], ay = p[last + 1], bx = p[i], by = p[i + 1];
                if (Math.max(ay, by) <= top || Math.min(ay, by) >= bottom) continue;
                float t0 = 0f, t1 = 1f;
                if (ay != by) {
                    float a = (top - ay) / (by - ay), b = (bottom - ay) / (by - ay);
                    t0 = Math.max(0f, Math.min(a, b));
                    t1 = Math.min(1f, Math.max(a, b));
                }
                float x0 = ax + (bx - ax) * t0, x1 = ax + (bx - ax) * t1;
                min = Math.min(min, Math.min(x0, x1));
                max = Math.max(max, Math.max(x0, x1));
            }
        }
        into[0] = min;
        into[1] = max;
        return max >= min;
    }

    /** {@link ClipGeometry#rect}'s rounded rectangle grown by {@code by}, as one outline. */
    private static float[] outline(float[] r, float by) {
        float left = r[0] - by, top = r[1] - by, right = r[0] + r[2] + by, bottom = r[1] + r[3] + by;
        float[] out = new float[(CORNER + 1) * 8];
        int at = 0;
        for (int corner = 0; corner < 4; corner++) {
            float rx = r[4 + corner * 2], ry = r[5 + corner * 2];
            // A square corner grown by a margin is round by it
            rx += by;
            ry += by;
            float cx = corner == 1 || corner == 2 ? right - rx : left + rx;
            float cy = corner >= 2 ? bottom - ry : top + ry;
            for (int i = 0; i <= CORNER; i++) {
                double angle = Math.PI * (1.0 + 0.5 * corner + 0.5 * i / CORNER);
                out[at++] = cx + rx * (float) Math.cos(angle);
                out[at++] = cy + ry * (float) Math.sin(angle);
            }
        }
        return out;
    }
}
