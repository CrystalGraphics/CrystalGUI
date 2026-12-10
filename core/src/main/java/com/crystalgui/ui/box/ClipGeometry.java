package com.crystalgui.ui.box;

import javax.annotation.Nullable;

import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.api.vector.CgFillRule;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.property.visual.ClipPath;
import dev.vfyjxf.taffy.geometry.FloatRect;

/**
 * Where a {@code clip-path} or {@code border-shape} shape falls on a box, in the box's own space: what the painter
 * cuts and what the pointer is tested against, from one place.
 *
 * <p>A rectangle or ellipse is {@code left, top, width, height} then its eight corner radii, from the top left
 * clockwise; a polygon, path or {@code shape()} is {@link ClipPath.Outlines}.</p>
 */
final class ClipGeometry {

    /** The numbers {@link #rect} writes. */
    static final int RECT = 12;

    /** The reference box: {@code clip}'s geometry box, as {@code left, top, width, height}. */
    private static void reference(ClipPath clip, Box box, float[] into) {
        float width = box.width(), height = box.height();
        float left = 0f, top = 0f, right = 0f, bottom = 0f;
        ClipPath.GeometryBox which = clip.box() == null ? ClipPath.GeometryBox.BORDER_BOX : clip.box();
        if (which == ClipPath.GeometryBox.PADDING_BOX || which == ClipPath.GeometryBox.CONTENT_BOX
                || which == ClipPath.GeometryBox.HALF_BORDER_BOX) {
            FloatRect b = box.border();
            float part = which == ClipPath.GeometryBox.HALF_BORDER_BOX ? 0.5f : 1f;
            left = b.left * part;
            top = b.top * part;
            right = b.right * part;
            bottom = b.bottom * part;
        }
        if (which == ClipPath.GeometryBox.CONTENT_BOX) {
            FloatRect p = box.padding();
            left += p.left;
            top += p.top;
            right += p.right;
            bottom += p.bottom;
        }
        if (which == ClipPath.GeometryBox.MARGIN_BOX) {
            FloatRect m = box.margin();
            left = -m.left;
            top = -m.top;
            right = -m.right;
            bottom = -m.bottom;
        }
        into[0] = left;
        into[1] = top;
        into[2] = Math.max(0f, width - left - right);
        into[3] = Math.max(0f, height - top - bottom);
    }

    /** The outlines over {@code box}, moved into place; null unless the shape is one of points. */
    @Nullable
    static ClipPath.Outlines outlines(ClipPath clip, Box box) {
        if (!clip.isOutlined()) return null;
        float[] ref = new float[4];
        reference(clip, box, ref);
        ClipPath.Outlines outlines = clip.outlines(ref[2], ref[3]);
        float[] p = outlines.points();
        if (ref[0] != 0f || ref[1] != 0f) {
            for (int i = 0; i < p.length; i += 2) {
                p[i] += ref[0];
                p[i + 1] += ref[1];
            }
        }
        return outlines;
    }

    /** The shape as a rectangle and radii in {@code into}; for outlines, their bounds with square corners. */
    static void rect(ClipPath clip, Box box, float[] into) {
        for (int i = 4; i < RECT; i++) into[i] = 0f;
        ClipPath.Outlines outlines = outlines(clip, box);
        if (outlines != null) {
            // The bounds: what an outline rings, and what is empty when the corners enclose nothing
            float[] p = outlines.points();
            float left = p.length > 0 ? p[0] : 0f, top = p.length > 0 ? p[1] : 0f, right = left, bottom = top;
            for (int i = 2; i < p.length; i += 2) {
                left = Math.min(left, p[i]);
                right = Math.max(right, p[i]);
                top = Math.min(top, p[i + 1]);
                bottom = Math.max(bottom, p[i + 1]);
            }
            into[0] = left;
            into[1] = top;
            into[2] = right - left;
            into[3] = bottom - top;
            return;
        }
        reference(clip, box, into);
        float x = into[0], y = into[1], w = into[2], h = into[3];
        ClipPath.Ellipse round = clip.ellipse();
        if (round != null) {
            ellipse(round, w, h, into);
            into[0] += x;
            into[1] += y;
            return;
        }
        float left = clip.left().resolve(w), top = clip.top().resolve(h);
        float right = clip.right().resolve(w), bottom = clip.bottom().resolve(h);
        switch (clip.reading()) {
            case INSET -> {
                into[2] = w - left - right;
                into[3] = h - top - bottom;
            }
            case RECT -> {
                into[2] = Math.max(0f, right - left);
                into[3] = Math.max(0f, bottom - top);
            }
            case XYWH -> {
                into[2] = Math.max(0f, right);
                into[3] = Math.max(0f, bottom);
            }
        }
        into[0] = x + left;
        into[1] = y + top;
        if (clip.ownsBox()) ownCorners(box, into[0], into[1], into);
        else corners(clip.round(), into);
        fit(into);
    }

    /** An ellipse is a rounded rectangle whose corners meet, for the paint and the hit test alike. */
    private static void ellipse(ClipPath.Ellipse round, float w, float h, float[] into) {
        float cx = round.centreX().resolve(w), cy = round.centreY().resolve(h);
        float nearX = Math.min(Math.abs(cx), Math.abs(w - cx)), farX = Math.max(Math.abs(cx), Math.abs(w - cx));
        float nearY = Math.min(Math.abs(cy), Math.abs(h - cy)), farY = Math.max(Math.abs(cy), Math.abs(h - cy));
        float rx, ry;
        if (round.circle()) {
            ClipPath.Extent extent = round.extentX();
            // CSS resolves a circle's percentage against the box's diagonal over root two
            if (round.radiusX() != null) rx = round.radiusX().resolve((float) Math.sqrt((w * w + h * h) / 2f));
            else if (extent.corner()) rx = (float) Math.hypot(extent.farthest() ? farX : nearX, extent.farthest() ? farY : nearY);
            else rx = extent.farthest() ? Math.max(farX, farY) : Math.min(nearX, nearY);
            ry = rx;
        } else {
            // To a corner, an ellipse keeps its sides' proportions
            float cornerX = round.extentX().corner() ? (float) Math.sqrt(2.0) : 1f;
            float cornerY = round.extentY().corner() ? (float) Math.sqrt(2.0) : 1f;
            rx = round.radiusX() != null ? round.radiusX().resolve(w) : (round.extentX().farthest() ? farX : nearX) * cornerX;
            ry = round.radiusY() != null ? round.radiusY().resolve(h) : (round.extentY().farthest() ? farY : nearY) * cornerY;
        }
        into[0] = cx - rx;
        into[1] = cy - ry;
        into[2] = 2f * rx;
        into[3] = 2f * ry;
        for (int i = 4; i < RECT; i += 2) {
            into[i] = rx;
            into[i + 1] = ry;
        }
    }

    private static void corners(ClipPath.Corners corners, float[] into) {
        for (int i = 0; i < 8; i++) {
            into[4 + i] = corners.radii().get(i).resolve(Math.max(0f, i % 2 == 0 ? into[2] : into[3]));
        }
    }

    /** A box named alone is clipped with the element's corners, less what lies between that box and the border. */
    private static void ownCorners(Box box, float left, float top, float[] into) {
        float width = box.width(), height = box.height();
        BoxPainter.Radii r = BoxPainter.radiiOf(box.node().computedStyle(), width, height, new BoxPainter.Radii());
        BoxPainter.Radii in = r.inset(top, width - left - into[2], height - top - into[3], left);
        float[] radii = {in.rxTL, in.ryTL, in.rxTR, in.ryTR, in.rxBR, in.ryBR, in.rxBL, in.ryBL};
        System.arraycopy(radii, 0, into, 4, 8);
    }

    /** CSS's one factor where two radii on a side add up past it. */
    private static void fit(float[] r) {
        float w = Math.max(0f, r[2]), h = Math.max(0f, r[3]);
        float f = BoxPainter.fit(1f, w, r[4] + r[6]);
        f = BoxPainter.fit(f, w, r[10] + r[8]);
        f = BoxPainter.fit(f, h, r[5] + r[11]);
        f = BoxPainter.fit(f, h, r[7] + r[9]);
        if (f < 1f) {
            for (int i = 4; i < RECT; i++) r[i] *= f;
        }
    }

    /** The shape as a path; empty where it encloses nothing. {@code scratch} is {@link #RECT} long. */
    static CgVectorPath path(ClipPath clip, Box box, float[] scratch) {
        CgVectorPath.Builder path = CgVectorPath.builder();
        ClipPath.Outlines outlines = outlines(clip, box);
        if (outlines != null) {
            float[] p = outlines.points();
            int from = 0;
            for (int to : outlines.ends()) {
                path.moveTo(p[from], p[from + 1]);
                for (int i = from + 2; i < to; i += 2) path.lineTo(p[i], p[i + 1]);
                path.close();
                from = to;
            }
            if (outlines.evenOdd()) path.fillRule(CgFillRule.EVEN_ODD);
            return path.build();
        }
        rect(clip, box, scratch);
        float[] r = scratch;
        if (r[2] > 0f && r[3] > 0f) {
            path.addRoundRect(r[0], r[1], r[2], r[3],
                    new CgCornerRadii(r[4], r[5], r[6], r[7], r[8], r[9], r[10], r[11]));
        }
        return path.build();
    }

    /** Whether {@code (x, y)} is inside the rectangle and radii {@link #rect} wrote. */
    static boolean inside(float[] r, float x, float y) {
        float px = x - r[0], py = y - r[1], w = r[2], h = r[3];
        if (px < 0f || py < 0f || px >= w || py >= h) return false;
        return !outside(px, py, r[4], r[5]) && !outside(w - px, py, r[6], r[7])
                && !outside(w - px, h - py, r[8], r[9]) && !outside(px, h - py, r[10], r[11]);
    }

    private static boolean outside(float dx, float dy, float rx, float ry) {
        if (rx <= 0f || ry <= 0f || dx >= rx || dy >= ry) return false;
        float nx = (rx - dx) / rx, ny = (ry - dy) / ry;
        return nx * nx + ny * ny > 1f;
    }

    private ClipGeometry() {
    }
}
