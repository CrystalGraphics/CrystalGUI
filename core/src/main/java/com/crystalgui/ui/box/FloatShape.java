package com.crystalgui.ui.box;

import com.crystalgraphics.api.paint.gradient.CgGradient;
import com.crystalgraphics.api.text.CgLineShape;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.image.ImageKinds;
import dev.vfyjxf.taffy.geometry.FloatRect;

import java.util.List;
import javax.annotation.Nullable;

/**
 * CSS {@code shape-outside}, {@code shape-margin} and {@code shape-image-threshold}: what a float takes of each line
 * beside it, as thin cuts. Other floats still go round its margin box. Shapes, boxes and the linear, radial and conic
 * gradients; a picture leaves the margin box.
 */
final class FloatShape {

    /** How finely a shape is followed, in CSS pixels. */
    private static final float BAND = 1f;
    private static final int CORNER = 16;

    /** The leftmost and rightmost of a shape between two heights of the box, in {@code into}; false where none reaches. */
    private interface Spans {
        boolean between(float top, float bottom, float[] into);
    }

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
        LengthPercent apart = LengthPercent.parse(style.get(WebCompat.SHAPE_MARGIN));
        float margin = apart == null ? 0f : Math.max(0f, apart.resolve(across));
        Spans spans;
        ClipPath shape = ClipPath.parse(written);
        if (shape == null) {
            CgGradient paint = gradient(box, written);
            if (paint == null) return false;
            spans = opaque(box, paint, threshold(style.get(WebCompat.SHAPE_IMAGE_THRESHOLD)));
        } else {
            if (shape == ClipPath.NONE) return false;
            if (shape.box() == null) shape = shape.in(ClipPath.GeometryBox.MARGIN_BOX);
            ClipPath.Outlines outlines = ClipGeometry.outlines(shape, box);
            if (outlines != null) {
                spans = (top, bottom, into) -> spans(outlines.points(), outlines.ends(), top, bottom, into);
            } else {
                float[] rect = new float[ClipGeometry.RECT];
                ClipGeometry.rect(shape, box, rect);
                if (rect[2] <= 0f || rect[3] <= 0f) return true;
                // A rounded rectangle grows by its margin exactly
                float[] points = outline(rect, margin);
                int[] ends = {points.length};
                margin = 0f;
                spans = (top, bottom, into) -> spans(points, ends, top, bottom, into);
            }
        }
        FloatRect own = box.margin();
        float[] span = new float[2];
        float from = Float.NaN, cut = 0f;
        for (float at = 0f; ; at += BAND) {
            float next = Float.NaN;
            if (at < height) {
                float top = at - own.top, under = Math.min(height, at + BAND) - own.top;
                if (spans.between(top - margin, under + margin, span)) {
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

    @Nullable
    private static CgGradient gradient(Box box, String css) {
        if (!css.contains("gradient(") || !(ImageKinds.parse(css) instanceof CgUiImage.Gradient image)) return null;
        CgGradient paint = image.paint(box.contentBoxWidth(), box.contentBoxHeight());
        CgGradient.Shape shape = paint.shape();
        return paint.isComplete() && (shape == CgGradient.Shape.LINEAR || shape == CgGradient.Shape.RADIAL
                || shape == CgGradient.Shape.CONIC) ? paint : null;
    }

    private static float threshold(String written) {
        LengthPercent value = LengthPercent.parse(written);
        if (value != null && written.endsWith("%")) return Math.max(0f, Math.min(1f, value.resolve(1f)));
        try {
            return Math.max(0f, Math.min(1f, Float.parseFloat(written)));
        } catch (NumberFormatException e) {
            return 0f;
        }
    }

    /** Where a gradient over the content box is more opaque than {@code threshold}, a sample to a pixel. */
    private static Spans opaque(Box box, CgGradient paint, float threshold) {
        FloatRect border = box.border(), padding = box.padding();
        float left = border.left + padding.left, top = border.top + padding.top;
        float width = box.contentBoxWidth(), height = box.contentBoxHeight();
        int cut = Math.round(threshold * 255f);
        return (from, to, into) -> {
            into[0] = Float.MAX_VALUE;
            into[1] = -Float.MAX_VALUE;
            float first = Math.max(0f, from - top), last = Math.min(height, to - top);
            for (float y = first + 0.5f; y < last; y += 1f) {
                for (float x = 0.5f; x < width; x += 1f) {
                    if (paint.colorAt(along(paint, x, y, width, height)) >>> 24 <= cut) continue;
                    into[0] = Math.min(into[0], left + x - 0.5f);
                    into[1] = Math.max(into[1], left + x + 0.5f);
                }
            }
            return into[1] >= into[0];
        };
    }

    /** How far along its stops a gradient is at {@code (x, y)} of a {@code width x height} box. */
    private static float along(CgGradient paint, float x, float y, float width, float height) {
        float a = paint.geometry(0), b = paint.geometry(1), c = paint.geometry(2), d = paint.geometry(3);
        return switch (paint.shape()) {
            case RADIAL -> (float) Math.hypot((x - a * width) / (c * width), (y - b * height) / (d * height));
            case CONIC -> {
                double turns = (Math.atan2(x - a * width, b * height - y) - Math.toRadians(c)) / (Math.PI * 2.0);
                yield (float) (turns - Math.floor(turns));
            }
            default -> {
                double radians = Math.toRadians(a), sin = Math.sin(radians), cos = Math.cos(radians);
                double line = Math.abs(width * sin) + Math.abs(height * cos);
                yield (float) (((x - width / 2f) * sin - (y - height / 2f) * cos) / line + 0.5);
            }
        };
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
