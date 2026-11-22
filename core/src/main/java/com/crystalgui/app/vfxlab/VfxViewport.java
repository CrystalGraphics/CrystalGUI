package com.crystalgui.app.vfxlab;

import java.util.Locale;

import org.joml.Vector3f;

import com.crystalgraphics.render.scene.CgScene;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.scene.SceneCamera;
import com.crystalgui.widget.scene.SceneNavigation;
import com.crystalgui.widget.scene.SceneView;
import com.crystalgui.widget.text.UIText;

/**
 * The lab's 3D view: a {@link SceneView} of the lab's own scene, flying as Unreal's and Unity's scene views do (drag
 * looks around, the wheel dollies, W, A, S and D fly once it has focus, Q and E down and up, Ctrl faster), with the
 * world's axes top right and the frame rate and particles top left. {@link VfxLab} owns it and ticks its scene.
 */
final class VfxViewport extends SceneView {

    static final String CLASS = "lab-viewport";

    /** Where it opens: the eye from the lab's origin, looking back at it. */
    private static final float START_X = 10f, START_Y = 4f, START_Z = 14f;
    /** Nanoseconds the frame rate is counted over. */
    private static final long FPS_WINDOW = 500_000_000L;
    /** The axis gizmo's centre from the top-right corner, and its arms' length. */
    private static final float GIZMO_INSET = 30f, GIZMO_ARM = 18f;
    /** x red, y blue, z green, as the grid draws its axes. */
    private static final int[] GIZMO_COLORS = {0xFFFF3352, 0xFF4F8DFF, 0xFF8CDB00};

    private final double originY;
    private final UIText stats = new UIText("");
    private long fpsSince, lastVersion = Long.MIN_VALUE;
    private int fpsDraws, fps;
    private volatile int particles;

    /** The lab's view of {@code scene}, about the lab's origin at height {@code originY}. */
    VfxViewport(CgScene scene, double originY) {
        super(scene);
        this.originY = originY;
        addClass(CLASS);
        navigation().set(SceneNavigation.FLY);
        UIText hint = new UIText("Drag to look  ·  click, then WASD to fly, Q / E down and up, Ctrl faster  ·  wheel to dolly");
        hint.addClass("lab-hint");
        hint.setHitTest(false);
        stats.addClass("lab-stats");
        stats.setHitTest(false);
        append(hint, stats);
        resetCamera();
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.animation().every(this, delta -> {
                count();
                stats.setText(String.format(Locale.ROOT, "%d fps  ·  %,d particles", fps, particles));
                return true;
            });
        });
    }

    /** Puts the eye back where the viewport opened, looking at the lab's origin. */
    void resetCamera() {
        SceneCamera c = camera();
        float d = (float) Math.sqrt(START_X * START_X + START_Y * START_Y + START_Z * START_Z);
        c.target().set(new Vector3f(0f, (float) originY, 0f));
        c.distance().set(d);
        c.yaw().set((float) Math.atan2(START_X, START_Z));
        c.pitch().set((float) Math.asin(START_Y / d));
    }

    /** The particles its view drew last frame: the lab reads them on the render thread. */
    void particles(int count) {
        particles = count;
    }

    /** Where the eye is, absolute: the lab keeps its floor and sky about it. */
    Vector3f eye() {
        return camera().eye(new Vector3f());
    }

    /** Frees its view's picture. On the render thread. */
    void release() {
        view().releasePicture();
    }

    // Each drawing of its view is a frame: counted over half a second
    private void count() {
        long version = paintedVersion(), now = System.nanoTime();
        if (version == lastVersion) return;
        lastVersion = version;
        if (++fpsDraws == 1) fpsSince = now;
        if (now - fpsSince >= FPS_WINDOW) {
            fps = Math.round((fpsDraws - 1) * 1e9f / (now - fpsSince));
            fpsDraws = 1;
            fpsSince = now;
        }
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        super.paintContent(ctx, box);
        float w = box.width();
        if (w > 0f) paintGizmo(ctx, w - GIZMO_INSET, GIZMO_INSET);
    }

    /** The world's axes as the eye sees them, from ({@code cx}, {@code cy}). */
    private void paintGizmo(CgUiPaintContext ctx, float cx, float cy) {
        float yaw = camera().yaw().get(), pitch = -camera().pitch().get();
        float sinYaw = (float) Math.sin(yaw), cosYaw = (float) Math.cos(yaw);
        float sinPitch = (float) Math.sin(pitch), cosPitch = (float) Math.cos(pitch);
        // Each axis on the eye's right and up: right is (cos yaw, 0, -sin yaw), up is right x forward.
        float[] right = {cosYaw, 0f, -sinYaw};
        float[] up = {sinYaw * sinPitch, cosPitch, cosYaw * sinPitch};
        for (int axis = 0; axis < 3; axis++) {
            float x = cx + right[axis] * GIZMO_ARM, y = cy - up[axis] * GIZMO_ARM;
            ctx.canvas().spline().line(cx, cy, x, y).width(8f).color(GIZMO_COLORS[axis]).draw();
            ctx.canvas().fill(x - 4f, y - 4f, 8f, 8f, GIZMO_COLORS[axis]);
        }
    }
}
