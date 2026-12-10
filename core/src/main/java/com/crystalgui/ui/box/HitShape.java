package com.crystalgui.ui.box;

import com.crystalgui.core.data.Transform2D;
import javax.annotation.Nullable;

import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.border.CornerShape;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Where one box takes the pointer, frozen: its border box under the matrix it was composed with, and its rounded
 * corners. Tests a point exactly as {@link Box#hitTest} tests that box, with no tree to read.
 *
 * <pre>{@code
 * HitShape shape = box.hitShape();         // on the document's thread, after layout
 * boolean on = shape.contains(x, y);       // on any thread, any time after: world (surface) coordinates
 * }</pre>
 *
 * <p>Only the box itself: what it hosts is not in it. A copy, so a later layout does not move it.</p>
 */
public final class HitShape {

    private final Matrix4f worldToLocal;
    private final float width;
    private final float height;
    /** {@code rx, ry} per corner, from the top left clockwise; all zero for a square box. */
    private final float[] radii;
    private final CornerShape[] shapes;
    /** {@code border-shape}'s outer shape, which takes the corners' place: outlines, or {@link ClipGeometry#rect}. */
    @Nullable
    private final ClipPath.Outlines outlines;
    @Nullable
    private final float[] rect;

    HitShape(Matrix4f worldToLocal, float width, float height, float[] radii, CornerShape[] shapes,
             @Nullable ClipPath.Outlines outlines, @Nullable float[] rect) {
        this.worldToLocal = new Matrix4f(worldToLocal);
        this.width = width;
        this.height = height;
        this.radii = radii;
        this.shapes = shapes;
        this.outlines = outlines;
        this.rect = rect;
    }

    /** Whether the world point falls on the box: inside its border box and its corners, or its {@code border-shape}. */
    public boolean contains(float worldX, float worldY) {
        Vector4f p = new Vector4f(worldX, worldY, 0f, 1f);
        if (!Transform2D.flat(worldToLocal.transform(p))) return false;
        if (outlines != null) return outlines.contains(p.x, p.y);
        if (rect != null) return ClipGeometry.inside(rect, p.x, p.y);
        if (p.x < 0f || p.y < 0f || p.x >= width || p.y >= height) return false;
        return Box.insideCorners(p.x, p.y, width, height, radii, shapes);
    }

    @Override
    public String toString() {
        return "HitShape(" + width + "x" + height + ")";
    }
}
