package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.motion.OffsetPath;
import com.crystalgui.style.property.visual.motion.OffsetPoint;
import com.crystalgui.style.property.visual.motion.OffsetRotate;
import com.crystalgui.style.property.visual.transform.Transform;
import dev.vfyjxf.taffy.geometry.FloatRect;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS Motion Path: the part of a box's transform that places it along its {@code offset-path}, applied after
 * {@code scale} and before {@code transform}'s functions, as Blink does.
 */
final class MotionPath {

    /** Segments in a whole ellipse, and a quarter of them in a rounded corner. */
    private static final int AROUND = 128;

    private MotionPath() {
    }

    /** {@code transform} with the placement inserted, or {@code transform} itself where there is no path. */
    static Transform apply(Box box, ComputedStyle style, Transform transform, float originX, float originY) {
        OffsetPath path = style.get(StylePropertyRegistry.OFFSET_PATH);
        Box host = box.host();
        if (path.isNone() || host == null) return transform;

        // The containing block in its own CSS pixels, and the box's place in it in the box's own
        float zoom = host.zoom / box.zoom;
        float elementX = box.x / box.zoom, elementY = box.y / box.zoom;
        float width = host.width(), height = host.height();
        OffsetPoint position = style.get(StylePropertyRegistry.OFFSET_POSITION);
        float startX = width / 2f, startY = height / 2f;
        if (position.at() != null) {
            startX = across(position.at(), width);
            startY = down(position.at(), height);
        } else if (position.auto()) {
            startX = elementX / zoom;
            startY = elementY / zoom;
        }

        Line line;
        if (path.ray() == null) {
            line = shape(path, host, startX, startY);
        } else {
            // In the box it names, where it names one
            float[] in = {0f, 0f, width, height};
            if (path.shape() != null) {
                in = new float[ClipGeometry.RECT];
                ClipGeometry.rect(path.shape(), host, in);
            }
            line = ray(path.ray(), box, in[2], in[3], startX - in[0], startY - in[1], zoom);
            line.points[0] += in[0];
            line.points[1] += in[1];
        }
        if (line == null) return transform;
        float distance = style.get(StylePropertyRegistry.OFFSET_DISTANCE).resolve(line.length);
        float[] at = line.at(distance);

        OffsetRotate rotate = style.get(StylePropertyRegistry.OFFSET_ROTATE);
        float degrees = rotate.degrees() + (rotate.auto() ? at[2] : 0f);
        OffsetPoint anchor = style.get(StylePropertyRegistry.OFFSET_ANCHOR);
        float anchorX = anchor.at() == null ? originX : across(anchor.at(), box.width());
        float anchorY = anchor.at() == null ? originY : down(anchor.at(), box.height());

        int before = style.get(StylePropertyRegistry.TRANSLATE).ops().size()
                + style.get(StylePropertyRegistry.ROTATE).ops().size()
                + style.get(StylePropertyRegistry.SCALE).ops().size();
        List<Transform.Op> ops = new ArrayList<>(transform.ops().subList(0, before));
        ops.add(Transform.Op.translate(LengthPercent.px(at[0] * zoom - elementX - originX),
                LengthPercent.px(at[1] * zoom - elementY - originY)));
        ops.add(Transform.Op.rotate((float) Math.toRadians(degrees)));
        ops.add(Transform.Op.translate(LengthPercent.px(originX - anchorX), LengthPercent.px(originY - anchorY)));
        ops.addAll(transform.ops().subList(before, transform.ops().size()));
        return Transform.of(ops);
    }

    private static float across(DrawableAlign at, float width) {
        return at.xFactor() * width + at.xOffset();
    }

    private static float down(DrawableAlign at, float height) {
        return at.yFactor() * height + at.yOffset();
    }

    private static Line ray(OffsetPath.Ray ray, Box box, float width, float height, float startX, float startY,
                            float zoom) {
        float x = ray.at() == null ? startX : across(ray.at(), width);
        float y = ray.at() == null ? startY : down(ray.at(), height);
        double angle = Math.toRadians(ray.degrees());
        float dx = (float) Math.sin(angle), dy = (float) -Math.cos(angle);
        float nearX = Math.min(Math.abs(x), Math.abs(width - x)), farX = Math.max(Math.abs(x), Math.abs(width - x));
        float nearY = Math.min(Math.abs(y), Math.abs(height - y)), farY = Math.max(Math.abs(y), Math.abs(height - y));
        float length = switch (ray.size()) {
            case CLOSEST_SIDE -> Math.min(nearX, nearY);
            case FARTHEST_SIDE -> Math.max(farX, farY);
            case CLOSEST_CORNER -> (float) Math.hypot(nearX, nearY);
            case FARTHEST_CORNER -> (float) Math.hypot(farX, farY);
            case SIDES -> {
                // To whichever edge the ray meets first
                float toX = Math.abs(dx) < 1e-6f ? Float.MAX_VALUE : Math.max(0f, (dx > 0f ? width - x : x) / Math.abs(dx));
                float toY = Math.abs(dy) < 1e-6f ? Float.MAX_VALUE : Math.max(0f, (dy > 0f ? height - y : y) / Math.abs(dy));
                yield Math.min(toX, toY);
            }
        };
        if (ray.contain()) length = Math.max(0f, length - Math.max(box.width(), box.height()) / 2f / zoom);
        Line line = new Line(new float[]{x, y, x + dx * length, y + dy * length}, false);
        line.length = length;
        line.endless = true;
        line.degrees = ray.degrees() - 90f;
        return line;
    }

    private static Line shape(OffsetPath path, Box host, float startX, float startY) {
        ClipPath shape = path.shape();
        ClipPath.Outlines outlines = ClipGeometry.outlines(shape, host);
        if (outlines != null) {
            int to = outlines.ends().length > 0 ? outlines.ends()[0] : 0;
            if (to < 4) return null;
            float[] points = new float[to];
            System.arraycopy(outlines.points(), 0, points, 0, to);
            return new Line(points, shape.polygon() != null && shape.polygon().path() == null);
        }
        float[] rect = new float[ClipGeometry.RECT];
        ClipPath.Ellipse round = shape.ellipse();
        if (round != null && !path.placed()) {
            ClipPath.GeometryBox box = shape.box();
            FloatRect border = host.border(), padding = host.padding();
            boolean content = box == ClipPath.GeometryBox.CONTENT_BOX;
            float left = box == ClipPath.GeometryBox.PADDING_BOX || content ? border.left + (content ? padding.left : 0f) : 0f;
            float top = box == ClipPath.GeometryBox.PADDING_BOX || content ? border.top + (content ? padding.top : 0f) : 0f;
            shape = ClipPath.ellipse(new ClipPath.Ellipse(round.circle(), round.radiusX(), round.radiusY(),
                    round.extentX(), round.extentY(), LengthPercent.px(startX - left), LengthPercent.px(startY - top)))
                    .in(box);
        }
        ClipGeometry.rect(shape, host, rect);
        return round != null ? ellipse(rect) : rounded(rect);
    }

    /** From 3 o'clock, clockwise. */
    private static Line ellipse(float[] r) {
        float rx = r[2] / 2f, ry = r[3] / 2f, cx = r[0] + rx, cy = r[1] + ry;
        float[] points = new float[(AROUND + 1) * 2];
        for (int i = 0; i <= AROUND; i++) {
            double a = Math.PI * 2 * i / AROUND;
            points[i * 2] = cx + rx * (float) Math.cos(a);
            points[i * 2 + 1] = cy + ry * (float) Math.sin(a);
        }
        return new Line(points, true);
    }

    /** From the end of the top left corner, clockwise. */
    private static Line rounded(float[] r) {
        float x = r[0], y = r[1], w = r[2], h = r[3];
        List<float[]> points = new ArrayList<>();
        points.add(new float[]{x + r[4], y});
        corner(points, x + w - r[6], y + r[7], r[6], r[7], -90);
        corner(points, x + w - r[8], y + h - r[9], r[8], r[9], 0);
        corner(points, x + r[10], y + h - r[11], r[10], r[11], 90);
        corner(points, x + r[4], y + r[5], r[4], r[5], 180);
        float[] flat = new float[points.size() * 2];
        for (int i = 0; i < points.size(); i++) {
            flat[i * 2] = points.get(i)[0];
            flat[i * 2 + 1] = points.get(i)[1];
        }
        return new Line(flat, true);
    }

    private static void corner(List<float[]> points, float cx, float cy, float rx, float ry, int from) {
        int steps = rx > 0f && ry > 0f ? AROUND / 4 : 0;
        for (int i = 0; i <= steps; i++) {
            double a = Math.toRadians(from + 90.0 * i / Math.max(1, steps));
            points.add(new float[]{cx + rx * (float) Math.cos(a), cy + ry * (float) Math.sin(a)});
        }
    }

    /** A polyline walked by length. A closed one wraps; a ray goes on past its end; any other stops. */
    private static final class Line {

        private final float[] points;
        private final boolean closed;
        float length;
        boolean endless;
        /** A ray of no length has no segment to take a direction from. */
        float degrees;

        Line(float[] points, boolean closed) {
            this.points = points;
            this.closed = closed;
            int count = points.length / 2;
            for (int i = 1; i < count + (closed ? 1 : 0); i++) length += segment(i);
        }

        private float segment(int i) {
            int to = i % (points.length / 2) * 2, from = (i - 1) * 2;
            return (float) Math.hypot(points[to] - points[from], points[to + 1] - points[from + 1]);
        }

        /** {@code x, y} and the direction in degrees clockwise from rightward, {@code distance} along. */
        float[] at(float distance) {
            if (endless) {
                double a = Math.toRadians(degrees);
                return new float[]{points[0] + distance * (float) Math.cos(a), points[1] + distance * (float) Math.sin(a),
                        degrees};
            }
            if (closed && length > 0f) {
                float wrapped = distance % length;
                distance = wrapped < 0f ? wrapped + length : wrapped;
            } else {
                distance = Math.max(0f, Math.min(length, distance));
            }
            int count = points.length / 2;
            int last = count - (closed ? 0 : 1);
            for (int i = 1; i <= last; i++) {
                float each = segment(i);
                if (each <= 0f) continue;
                if (distance <= each || i == last) {
                    int to = i % count * 2, from = (i - 1) * 2;
                    float t = distance / each;
                    float dx = points[to] - points[from], dy = points[to + 1] - points[from + 1];
                    return new float[]{points[from] + dx * t, points[from + 1] + dy * t,
                            (float) Math.toDegrees(Math.atan2(dy, dx))};
                }
                distance -= each;
            }
            return new float[]{points[0], points[1], 0f};
        }
    }
}
