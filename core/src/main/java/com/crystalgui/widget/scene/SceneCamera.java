package com.crystalgui.widget.scene;

import java.util.function.Supplier;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import com.crystalgraphics.camera.CgCamera;
import com.crystalgraphics.shape.bounds.CgAABBc;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.core.property.Property;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.ui.dom.UIElement;

/**
 * A {@link SceneView}'s camera: it orbits a target point at a distance, as Blender's, Blockbench's and three.js's do. Its
 * fields are {@link Property}s: bind them, save them, animate them. The orbit, pan, dolly-to-cursor and damping are
 * three.js's {@code OrbitControls} (MIT), ported.
 *
 * <pre>{@code
 * SceneCamera camera = editor.camera();
 * camera.frame();                                                  // everything in view, as Blender's Home key
 * camera.frame(editor.selection());                                // the selection, as Blender's numpad period
 * camera.view(SceneCamera.View.FRONT);                             // FRONT, BACK, LEFT, RIGHT, TOP, BOTTOM, ISOMETRIC
 * camera.projection().set(SceneCamera.Projection.ORTHOGRAPHIC);    // Blender's numpad 5
 * camera.target().set(new Vector3f(2, 1, 2));
 * camera.distance().set(12f);
 * }</pre>
 *
 * <ul>
 *   <li>Yaw 0 looks along -z, from +z; positive yaw turns the eye toward +x. Positive pitch looks down from above.</li>
 *   <li>{@code frame} and {@code view} move over the sheet's camera transition ({@code sceneview::part(camera)
 *       { transition: all 250ms ease-out }}); setting a property moves at once and ends a move under way.</li>
 *   <li>The document's thread, as every property.</li>
 * </ul>
 */
public final class SceneCamera {

    /** How the scene is projected onto the view. */
    public enum Projection { PERSPECTIVE, ORTHOGRAPHIC }

    /** A view along an axis, or the isometric one: yaw and pitch, in radians. */
    public enum View {
        FRONT(0f, 0f),
        BACK((float) Math.PI, 0f),
        LEFT((float) -Math.PI / 2f, 0f),
        RIGHT((float) Math.PI / 2f, 0f),
        TOP(0f, (float) Math.PI / 2f),
        BOTTOM(0f, (float) -Math.PI / 2f),
        /** From the front right and above, at the true isometric angle (atan(1 / sqrt 2)). */
        ISOMETRIC((float) Math.PI / 4f, (float) Math.atan(1.0 / Math.sqrt(2.0)));

        final float yaw, pitch;

        View(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    /** Short of straight up or down, so the up vector never lines up with the view. */
    private static final float PITCH_LIMIT = (float) Math.PI / 2f - 1e-4f;
    private static final float MIN_DISTANCE = 0.05f, MAX_DISTANCE = 4096f;
    /** How far past its bounding sphere a framed box sits. */
    private static final float FRAME_MARGIN = 1.15f;
    /** An orthographic eye's distance back from the target beyond the orbit distance, so nothing near clips. */
    private static final float ORTHO_BACK = 512f;

    private final Property<Vector3fc> target = Property.of(new Vector3f());
    private final Property<Float> distance = Property.of(12f);
    private final Property<Float> yaw = Property.of(View.ISOMETRIC.yaw);
    private final Property<Float> pitch = Property.of(View.ISOMETRIC.pitch);
    private final Property<Projection> projection = Property.of(Projection.PERSPECTIVE);
    /** The vertical field of view in degrees, perspective's; orthographic shows as much at the target. */
    private final Property<Float> fov = Property.of(50f);
    /** three.js's {@code dampingFactor}: 0 moves at once; toward 1 a drag glides on after it ends. */
    private final Property<Float> damping = Property.of(0f);

    /** What {@link #frame()} frames: every block and component; set by the view. */
    private Supplier<CgAABBc> everything = () -> null;

    /** The element whose document times a move; without one a move is at once. @see #owner */
    @Nullable
    private UIElement owner;
    /** A move: the target's three coordinates, the distance, the yaw and the pitch, on the owner's document's time. */
    @Nullable
    private AnimatedValue move;
    private final float[] moveTo = new float[6];
    private long moveNanos = 250_000_000L;
    private CgEasing moveEasing = CgEasings.OUT_CUBIC;
    /** Set while this class writes its own properties, so a write of its own does not end the move. */
    private boolean writing;

    // three.js's sphericalDelta and panOffset: what damping lets out over the next frames
    private float yawDelta, pitchDelta;
    private final Vector3f panDelta = new Vector3f();

    private final Vector3f scratch = new Vector3f(), right = new Vector3f(), up = new Vector3f(), forward = new Vector3f();

    public SceneCamera() {
        // A property set from outside ends a move under way, where it is
        Runnable stop = () -> {
            if (!writing && move != null) move.stop();
        };
        target.changed.connect((was, now) -> stop.run());
        distance.changed.connect((was, now) -> stop.run());
        yaw.changed.connect((was, now) -> stop.run());
        pitch.changed.connect((was, now) -> stop.run());
    }

    public Property<Vector3fc> target() {
        return target;
    }

    public Property<Float> distance() {
        return distance;
    }

    public Property<Float> yaw() {
        return yaw;
    }

    public Property<Float> pitch() {
        return pitch;
    }

    public Property<Projection> projection() {
        return projection;
    }

    public Property<Float> fov() {
        return fov;
    }

    public Property<Float> damping() {
        return damping;
    }

    /** Frames everything the view holds: its level's blocks and its scene's components. Nothing held: no move. */
    public void frame() {
        frame(everything.get());
    }

    /** Frames the selection; an empty one frames nothing. */
    public void frame(SceneSelection selection) {
        frame(selection.bounds());
    }

    /** Frames {@code box}: its centre the target, the eye back far enough to show it whole. */
    public void frame(@Nullable CgAABBc box) {
        frame(box, true);
    }

    /** {@link #frame(CgAABBc)}, at once where {@code !moving}: a view's first framing, before anyone sees it. */
    void frame(@Nullable CgAABBc box, boolean moving) {
        if (box == null) return;
        float cx = (float) ((box.minX() + box.maxX()) / 2), cy = (float) ((box.minY() + box.maxY()) / 2);
        float cz = (float) ((box.minZ() + box.maxZ()) / 2);
        double ex = box.maxX() - box.minX(), ey = box.maxY() - box.minY(), ez = box.maxZ() - box.minZ();
        float radius = (float) (Math.sqrt(ex * ex + ey * ey + ez * ez) / 2) * FRAME_MARGIN;
        float d = (float) (Math.max(radius, 0.5f) / Math.sin(Math.toRadians(fov.get()) / 2));
        if (moving) moveTo(scratch.set(cx, cy, cz), clampDistance(d), yaw.get(), pitch.get());
        else set(scratch.set(cx, cy, cz), clampDistance(d), yaw.get(), pitch.get());
    }

    /** Turns to {@code view} about the target, the distance kept. */
    public void view(View view) {
        view(view, true);
    }

    /** {@link #view(View)}, at once where {@code !moving}: a document's first view. */
    void view(View view, boolean moving) {
        if (moving) moveTo(scratch.set(target.get()), distance.get(), view.yaw, view.pitch);
        else set(scratch.set(target.get()), distance.get(), view.yaw, view.pitch);
    }

    /**
     * Whether a move ({@link #view(View)}, a framing) is under way: what is projected through the camera now is not
     * where it ends.
     * <pre>{@code
     * view.camera().view(SceneCamera.View.FRONT);
     * // later frames: wait for the turn before projecting a handle to the screen
     * if (!view.camera().moving()) view.camera().project(x, y, z, w, h, out);
     * }</pre>
     */
    public boolean moving() {
        return move != null && move.isRunning();
    }

    /** Toggles perspective and orthographic, as Blender's numpad 5. */
    public void toggleProjection() {
        projection.set(projection.get() == Projection.PERSPECTIVE ? Projection.ORTHOGRAPHIC : Projection.PERSPECTIVE);
    }

    // ── What the navigation drives (three.js's rotateLeft/rotateUp, pan, dolly) ─────────────────────────

    /** Orbits by a drag of {@code dx}, {@code dy} pixels in a view {@code height} pixels tall: its height a full turn. */
    void orbit(float dx, float dy, float height) {
        float h = Math.max(1f, height);
        yawDelta -= (float) (2 * Math.PI * dx / h);
        pitchDelta += (float) (2 * Math.PI * dy / h);
        if (damping.get() <= 0f) settle(1f);
    }

    /** Pans by a drag: the point under the pointer stays under it, at the target's depth. */
    void pan(float dx, float dy, float height) {
        basis();
        float worldPerPixel = 2f * halfHeight() / Math.max(1f, height);
        panDelta.fma(-dx * worldPerPixel, right).fma(dy * worldPerPixel, up);
        if (damping.get() <= 0f) settle(1f);
    }

    /**
     * Dollies by {@code scale} (above 1 in, below out) toward the point under pixel {@code (px, py)} of a
     * {@code width} x {@code height} view: three.js's {@code zoomToCursor}.
     */
    void dolly(float scale, float px, float py, float width, float height) {
        Vector3f before = pointAtTargetDepth(px, py, width, height, new Vector3f());
        float d = clampDistance(distance.get() / scale);
        set(target.get(), d, yaw.get(), pitch.get());
        Vector3f after = pointAtTargetDepth(px, py, width, height, new Vector3f());
        set(before.sub(after).add(target.get()), d, yaw.get(), pitch.get());
    }

    /** Looks about the eye by a drag, the eye kept: a fly camera's mouse look. */
    void look(float dx, float dy, float height) {
        basis();
        Vector3f eye = eye(new Vector3f());
        float h = Math.max(1f, height);
        float y = yaw.get() - (float) (Math.PI * dx / h), p = clampPitch(pitch.get() + (float) (Math.PI * dy / h));
        // The eye stays put: the target swings round it at the same distance
        float d = distance.get();
        Vector3f toEye = direction(y, p, new Vector3f()).mul(d);
        set(eye.sub(toEye), d, y, p);
    }

    /** Moves the eye and the target together: forward along the view, right, and up the world's y. */
    void fly(float forwardBy, float rightBy, float upBy) {
        basis();
        Vector3f t = new Vector3f(target.get()).fma(forwardBy, forward).fma(rightBy, right).add(0f, upBy, 0f);
        set(t, distance.get(), yaw.get(), pitch.get());
    }

    /** The element whose document times its moves: the view it belongs to. */
    void owner(UIElement view) {
        owner = view;
    }

    /** One frame of what damping lets out (a move plays on its own). Returns whether anything moved. */
    boolean advance(float deltaSeconds) {
        boolean changed = false;
        float f = damping.get();
        if (f > 0f && (Math.abs(yawDelta) > 1e-5f || Math.abs(pitchDelta) > 1e-5f || panDelta.lengthSquared() > 1e-10f)) {
            // three.js: apply dampingFactor of the delta, keep the rest for the frames after, at 60 a second
            settle(1f - (float) Math.pow(1f - f, deltaSeconds * 60f));
            changed = true;
        }
        return changed;
    }

    /** The sheet's move: its duration and easing, from {@code sceneview::part(camera)}'s transition. */
    void transition(long nanos, CgEasing easing) {
        moveNanos = nanos;
        moveEasing = easing;
    }

    void everything(Supplier<CgAABBc> bounds) {
        everything = bounds;
    }

    // ── What the view draws and picks through ──────────────────────────────────────────────────────

    /**
     * The engine's camera for a view {@code aspect} wide to its height: relative to the eye, as a host's world camera is,
     * so a scene far from the origin (a lab {@code 8192} below the world) draws without jitter. One camera, made again
     * by each call: copy it to keep it.
     */
    public CgCamera camera(float aspect) {
        basis();
        float d = distance.get();
        Vector3f eye = lensEye;
        if (projection.get() == Projection.PERSPECTIVE) {
            eye(eye);
            lens.perspectiveLens(fov.get(), aspect, Math.max(0.01f, d * 0.005f), d * 50f + 2048f);
        } else {
            float h = halfHeight();
            eye.set(target.get()).fma(-(d + ORTHO_BACK), forward);
            CgCamera.orthographicMatrix(lens.projection(), -h * aspect, h * aspect, -h, h, 0.05f, d + ORTHO_BACK * 2f + 2048f);
        }
        look.setLookAt(0f, 0f, 0f, forward.x, forward.y, forward.z, 0f, 1f, 0f);
        return lens.set(eye.x, eye.y, eye.z, look, lens.projection());
    }

    // What camera(aspect) makes, again each call
    private final CgCamera lens = new CgCamera();
    private final Vector3f lensEye = new Vector3f();
    private final Matrix4f look = new Matrix4f();

    /**
     * The ray through pixel {@code (px, py)} of a {@code width} x {@code height} view, top left the origin: its origin
     * into {@code origin}, its unit direction into {@code direction}.
     */
    public void ray(float px, float py, float width, float height, Vector3f origin, Vector3f direction) {
        basis();
        float nx = 2f * px / Math.max(1f, width) - 1f, ny = 1f - 2f * py / Math.max(1f, height);
        float h = halfHeight() / (projection.get() == Projection.PERSPECTIVE ? distance.get() : 1f);
        float aspect = width / Math.max(1f, height);
        if (projection.get() == Projection.PERSPECTIVE) {
            eye(origin);
            direction.set(forward).fma(nx * h * aspect, right).fma(ny * h, up).normalize();
        } else {
            origin.set(target.get()).fma(-(distance.get() + ORTHO_BACK), forward).fma(nx * h * aspect, right).fma(ny * h, up);
            direction.set(forward);
        }
    }

    /**
     * Where world point {@code (x, y, z)} falls in a {@code width} x {@code height} view: {@code out} x and y in pixels
     * from the top left, z its depth along the view. False where it lies behind the eye.
     */
    public boolean project(double x, double y, double z, float width, float height, Vector3f out) {
        basis();
        Vector3f eye = projection.get() == Projection.PERSPECTIVE ? eye(new Vector3f())
                : new Vector3f(target.get()).fma(-(distance.get() + ORTHO_BACK), forward);
        float rx = (float) (x - eye.x), ry = (float) (y - eye.y), rz = (float) (z - eye.z);
        float depth = rx * forward.x + ry * forward.y + rz * forward.z;
        if (depth <= 1e-4f) return false;
        float sx = rx * right.x + ry * right.y + rz * right.z, sy = rx * up.x + ry * up.y + rz * up.z;
        float h = halfHeight(), aspect = width / Math.max(1f, height);
        if (projection.get() == Projection.PERSPECTIVE) {
            float scale = distance.get() / depth;
            sx *= scale;
            sy *= scale;
        }
        out.set((sx / (h * aspect) + 1f) * 0.5f * width, (1f - sy / h) * 0.5f * height, depth);
        return true;
    }

    /** Blocks one pixel spans at world point {@code (x, y, z)} in a view {@code height} pixels tall: a gizmo's size. */
    public float worldPerPixel(double x, double y, double z, float height) {
        if (projection.get() == Projection.ORTHOGRAPHIC) return 2f * halfHeight() / Math.max(1f, height);
        basis();
        Vector3f eye = eye(new Vector3f());
        float depth = (float) ((x - eye.x) * forward.x + (y - eye.y) * forward.y + (z - eye.z) * forward.z);
        return 2f * Math.max(depth, 1e-3f) * (float) Math.tan(Math.toRadians(fov.get()) / 2) / Math.max(1f, height);
    }

    /** The eye's absolute position. */
    public Vector3f eye(Vector3f out) {
        return direction(yaw.get(), pitch.get(), out).mul(distance.get()).add(target.get());
    }

    // ── Inside ──────────────────────────────────────────────────────────────────────────────────

    private void moveTo(Vector3fc t, float d, float y, float p) {
        UIElement view = owner;
        if (moveNanos <= 0L || view == null || view.document() == null) {
            set(t, d, y, p);
            return;
        }
        Vector3fc at = target.get();
        float fromYaw = yaw.get();
        if (move == null) {
            move = new AnimatedValue(view, value -> {
                writing = true;
                try {
                    set(scratch.set(value.value(0), value.value(1), value.value(2)), value.value(3), value.value(4),
                            value.value(5));
                } finally {
                    writing = false;
                }
            }, at.x(), at.y(), at.z(), distance.get(), fromYaw, pitch.get());
        }
        moveTo[0] = t.x();
        moveTo[1] = t.y();
        moveTo[2] = t.z();
        moveTo[3] = d;
        // The short way round
        moveTo[4] = fromYaw + (float) Math.IEEEremainder(y - fromYaw, 2 * Math.PI);
        moveTo[5] = clampPitch(p);
        move.snapTo(at.x(), at.y(), at.z(), distance.get(), fromYaw, pitch.get())
                .animateTo(moveNanos / 1e9, moveEasing, moveTo);
    }

    // Lets out a share of what the drags and damping hold
    private void settle(float share) {
        float y = yaw.get() + yawDelta * share, p = clampPitch(pitch.get() + pitchDelta * share);
        Vector3f t = new Vector3f(target.get()).fma(share, panDelta);
        yawDelta -= yawDelta * share;
        pitchDelta -= pitchDelta * share;
        panDelta.mul(1f - share);
        set(t, distance.get(), y, p);
    }

    private void set(Vector3fc t, float d, float y, float p) {
        if (!t.equals(target.get())) target.set(new Vector3f(t));
        if (d != distance.get()) distance.set(d);
        if (y != yaw.get()) yaw.set(y);
        float clamped = clampPitch(p);
        if (clamped != pitch.get()) pitch.set(clamped);
    }

    // The point under a pixel on the plane through the target facing the eye
    private Vector3f pointAtTargetDepth(float px, float py, float width, float height, Vector3f out) {
        basis();
        float nx = 2f * px / Math.max(1f, width) - 1f, ny = 1f - 2f * py / Math.max(1f, height);
        float h = halfHeight(), aspect = width / Math.max(1f, height);
        return out.set(target.get()).fma(nx * h * aspect, right).fma(ny * h, up);
    }

    // Half the view's height at the target, in blocks
    private float halfHeight() {
        return distance.get() * (float) Math.tan(Math.toRadians(fov.get()) / 2);
    }

    // The unit vector from the target to the eye
    private static Vector3f direction(float yaw, float pitch, Vector3f out) {
        float cp = (float) Math.cos(pitch);
        return out.set((float) Math.sin(yaw) * cp, (float) Math.sin(pitch), (float) Math.cos(yaw) * cp);
    }

    // forward (target from the eye), right and up, from yaw and pitch
    private void basis() {
        direction(yaw.get(), pitch.get(), forward).negate();
        float y = yaw.get();
        right.set((float) Math.cos(y), 0f, (float) -Math.sin(y));
        right.cross(forward, up);
        up.normalize();
    }

    private static float clampPitch(float p) {
        return Math.max(-PITCH_LIMIT, Math.min(PITCH_LIMIT, p));
    }

    private static float clampDistance(float d) {
        return Math.max(MIN_DISTANCE, Math.min(MAX_DISTANCE, d));
    }
}
