package com.crystalgui.widget.scene.tool;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.widget.scene.SceneCamera;

/**
 * Handles that move, turn or scale something along an axis, drawn over a pivot at a constant size on screen: three.js's
 * {@code TransformControls} (MIT), ported, in the shape of Unreal's {@code UCombinedTransformGizmo} (a mode, a space,
 * one active handle). {@link TransformTool} drives one over the selection; a tool of your own may drive its own.
 *
 * <pre>{@code
 * TransformGizmo gizmo = new TransformGizmo().mode(TransformGizmo.Mode.ROTATE);
 * gizmo.target(x, y, z, rotation);                                // the pivot, and the local axes' rotation
 * gizmo.hover(ctx);                                               // in a tool's hover: which handle is under the pointer
 * gizmo.draw(ctx);
 * if (gizmo.grab(ctx)) { ... }                                    // in its press: a handle was taken
 * TransformGizmo.Delta d = gizmo.drag(ctx);                       // in its drag: how far from the grab
 * }</pre>
 *
 * <ul>
 *   <li>X is red, Y green, Z blue, as Blender's; the handle under the pointer is drawn yellow.</li>
 *   <li>Ctrl snaps: a whole block, 15 degrees, a tenth of the scale. Ctrl and Shift snap a translation to a sixteenth
 *       of a block, a texture pixel.</li>
 * </ul>
 */
public final class TransformGizmo {

    /** What a drag does. */
    public enum Mode { TRANSLATE, ROTATE, SCALE }

    /** Whether the axes are the world's or the target's own. */
    public enum Space { WORLD, LOCAL }

    /**
     * How far a drag has gone from its grab: an offset (translate), an angle about {@link #axis} (rotate), or a factor
     * along it (scale).
     */
    public record Delta(Mode mode, Vector3f axis, Vector3f offset, float angle, float factor) {
    }

    private static final int[] COLOURS = {0xFFFF3352, 0xFF8BDC00, 0xFF2890FF};
    private static final int HOVERED = 0xFFFFE000;
    /** The handles' length, and how near the pointer must come to take one, in the view's units. */
    private static final float SIZE = 80f, GRAB = 8f;
    private static final int RING = 48;

    private Mode mode = Mode.TRANSLATE;
    private Space space = Space.WORLD;
    private final Vector3f pivot = new Vector3f();
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f[] axes = {new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)};
    private int hovered = -1, active = -1;
    private final Vector3f grabbed = new Vector3f(), planeNormal = new Vector3f();

    public TransformGizmo mode(Mode mode) {
        this.mode = mode;
        return this;
    }

    public Mode mode() {
        return mode;
    }

    public TransformGizmo space(Space space) {
        this.space = space;
        axes();
        return this;
    }

    public Space space() {
        return space;
    }

    /** The pivot it stands on, and the rotation its local axes follow; null for none. */
    public TransformGizmo target(double x, double y, double z, @Nullable Quaternionfc rotation) {
        pivot.set((float) x, (float) y, (float) z);
        this.rotation.set(rotation == null ? new Quaternionf() : new Quaternionf(rotation));
        axes();
        return this;
    }

    /** The handle being dragged, 0 to 2 for x, y and z; -1 for none. */
    public int active() {
        return active;
    }

    /** Which handle is under the pointer now: 0 to 2, or -1. */
    public int hover(SceneToolContext ctx) {
        hovered = active >= 0 ? active : handleAt(ctx);
        return hovered;
    }

    /** Its handles, as previews drawn over everything. */
    public void draw(SceneToolContext ctx) {
        float len = SIZE * ctx.camera().worldPerPixel(pivot.x, pivot.y, pivot.z, ctx.height());
        ScenePreview p = ctx.preview();
        for (int i = 0; i < 3; i++) {
            int colour = i == hovered ? HOVERED : COLOURS[i];
            Vector3f a = axes[i];
            if (mode == Mode.ROTATE) {
                Vector3f u = perpendicular(a, new Vector3f()), v = new Vector3f(a).cross(u);
                Vector3f prev = null;
                for (int s = 0; s <= RING; s++) {
                    double t = 2 * Math.PI * s / RING;
                    Vector3f q = new Vector3f(pivot).fma((float) Math.cos(t) * len, u).fma((float) Math.sin(t) * len, v);
                    if (prev != null) p.lineOnTop(prev.x, prev.y, prev.z, q.x, q.y, q.z, colour);
                    prev = q;
                }
            } else {
                Vector3f end = new Vector3f(pivot).fma(len, a);
                p.lineOnTop(pivot.x, pivot.y, pivot.z, end.x, end.y, end.z, colour);
                float k = len * 0.06f;
                if (mode == Mode.SCALE) cube(p, end, k, colour);
                else cone(p, end, a, k * 1.6f, colour);
            }
        }
    }

    /** Takes the handle under the pointer, if any: true where one was taken, and the drag measures from here. */
    public boolean grab(SceneToolContext ctx) {
        int handle = handleAt(ctx);
        if (handle < 0) return false;
        Vector3f o = new Vector3f(), d = new Vector3f();
        ctx.ray(o, d);
        Vector3f a = axes[handle];
        if (mode == Mode.ROTATE) planeNormal.set(a);
        else {
            // The plane holding the axis that faces the eye most (three.js's eye-facing plane per axis)
            planeNormal.set(d).cross(a).cross(a);
            if (planeNormal.lengthSquared() < 1e-8f) return false;
            planeNormal.normalize();
        }
        if (!intersect(o, d, grabbed)) return false;
        active = handle;
        hovered = handle;
        return true;
    }

    /** How far the pointer has taken the grabbed handle; null where none is grabbed or the ray misses its plane. */
    @Nullable
    public Delta drag(SceneToolContext ctx) {
        if (active < 0) return null;
        Vector3f o = new Vector3f(), d = new Vector3f(), at = new Vector3f();
        ctx.ray(o, d);
        if (!intersect(o, d, at)) return null;
        Vector3f a = new Vector3f(axes[active]);
        int mods = ctx.modifiers();
        boolean snap = CgModifiers.hasCtrl(mods), fine = CgModifiers.hasShift(mods);
        switch (mode) {
            case TRANSLATE -> {
                float along = new Vector3f(at).sub(grabbed).dot(a);
                if (snap) along = fine ? Math.round(along * 16f) / 16f : Math.round(along);
                return new Delta(mode, a, new Vector3f(a).mul(along), 0f, 1f);
            }
            case ROTATE -> {
                Vector3f u0 = new Vector3f(grabbed).sub(pivot), u1 = new Vector3f(at).sub(pivot);
                float angle = (float) Math.atan2(new Vector3f(u0).cross(u1).dot(a), u0.dot(u1));
                if (snap) angle = (float) (Math.round(angle / Math.toRadians(15)) * Math.toRadians(15));
                return new Delta(mode, a, new Vector3f(), angle, 1f);
            }
            default -> {
                float from = new Vector3f(grabbed).sub(pivot).dot(a), to = new Vector3f(at).sub(pivot).dot(a);
                float factor = Math.abs(from) < 1e-5f ? 1f : Math.max(0.01f, to / from);
                if (snap) factor = Math.max(0.1f, Math.round(factor * 10f) / 10f);
                return new Delta(mode, a, new Vector3f(), 0f, factor);
            }
        }
    }

    /** Lets the grabbed handle go. */
    public void release() {
        active = -1;
    }

    // ── Inside ───────────────────────────────────────────────────────────────────────────────

    private void axes() {
        axes[0].set(1, 0, 0);
        axes[1].set(0, 1, 0);
        axes[2].set(0, 0, 1);
        if (space == Space.LOCAL) for (Vector3f a : axes) rotation.transform(a);
    }

    // The handle nearest the pointer on screen, within reach; -1 for none
    private int handleAt(SceneToolContext ctx) {
        SceneCamera cam = ctx.camera();
        float w = ctx.width(), h = ctx.height(), px = ctx.pointerX(), py = ctx.pointerY();
        float len = SIZE * cam.worldPerPixel(pivot.x, pivot.y, pivot.z, h);
        int best = -1;
        float bestDistance = GRAB;
        Vector3f s0 = new Vector3f(), s1 = new Vector3f();
        for (int i = 0; i < 3; i++) {
            Vector3f a = axes[i];
            float nearest = Float.MAX_VALUE;
            if (mode == Mode.ROTATE) {
                Vector3f u = perpendicular(a, new Vector3f()), v = new Vector3f(a).cross(u);
                boolean have = false;
                for (int s = 0; s <= RING; s++) {
                    double t = 2 * Math.PI * s / RING;
                    Vector3f q = new Vector3f(pivot).fma((float) Math.cos(t) * len, u).fma((float) Math.sin(t) * len, v);
                    if (!cam.project(q.x, q.y, q.z, w, h, s1)) {
                        have = false;
                        continue;
                    }
                    if (have) nearest = Math.min(nearest, toSegment(px, py, s0, s1));
                    s0.set(s1);
                    have = true;
                }
            } else {
                Vector3f end = new Vector3f(pivot).fma(len, a);
                if (cam.project(pivot.x, pivot.y, pivot.z, w, h, s0) && cam.project(end.x, end.y, end.z, w, h, s1)) {
                    nearest = toSegment(px, py, s0, s1);
                }
            }
            if (nearest < bestDistance) {
                bestDistance = nearest;
                best = i;
            }
        }
        return best;
    }

    private boolean intersect(Vector3f o, Vector3f d, Vector3f out) {
        float denominator = planeNormal.dot(d);
        if (Math.abs(denominator) < 1e-6f) return false;
        float t = new Vector3f(pivot).sub(o).dot(planeNormal) / denominator;
        if (t < 0f) return false;
        out.set(o).fma(t, d);
        return true;
    }

    private static float toSegment(float px, float py, Vector3f a, Vector3f b) {
        float dx = b.x - a.x, dy = b.y - a.y, l2 = dx * dx + dy * dy;
        float t = l2 == 0f ? 0f : Math.max(0f, Math.min(1f, ((px - a.x) * dx + (py - a.y) * dy) / l2));
        float cx = a.x + dx * t - px, cy = a.y + dy * t - py;
        return (float) Math.sqrt(cx * cx + cy * cy);
    }

    private static Vector3f perpendicular(Vector3f a, Vector3f out) {
        out.set(Math.abs(a.y) < 0.9f ? 0f : 1f, Math.abs(a.y) < 0.9f ? 1f : 0f, 0f).cross(a).normalize();
        return out;
    }

    private static void cone(ScenePreview p, Vector3f tip, Vector3f a, float size, int colour) {
        Vector3f u = perpendicular(a, new Vector3f()), v = new Vector3f(a).cross(u);
        Vector3f base = new Vector3f(tip).fma(-size * 2f, a);
        for (int s = 0; s < 4; s++) {
            double t = Math.PI / 2 * s;
            Vector3f r = new Vector3f(base).fma((float) Math.cos(t) * size, u).fma((float) Math.sin(t) * size, v);
            p.lineOnTop(r.x, r.y, r.z, tip.x, tip.y, tip.z, colour);
        }
    }

    private static void cube(ScenePreview p, Vector3f c, float k, int colour) {
        float[][] o = {{-k, -k, -k}, {k, -k, -k}, {k, -k, k}, {-k, -k, k}, {-k, k, -k}, {k, k, -k}, {k, k, k}, {-k, k, k}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] e : edges) {
            p.lineOnTop(c.x + o[e[0]][0], c.y + o[e[0]][1], c.z + o[e[0]][2], c.x + o[e[1]][0], c.y + o[e[1]][1], c.z + o[e[1]][2], colour);
        }
    }
}
