package com.crystalgui.harness.scene;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialInstance;
import com.crystalgraphics.api.mesh.CgMeshShapes;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.camera.CgCamera;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.render.graph.CgDepthAccess;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.camera.Camera3D;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.scene.test.HarnessWorld;
import com.crystalgraphics.render.graph.CgGraphTexture;
import com.crystalgraphics.render.graph.CgLoad;
import com.crystalgraphics.render.graph.CgRasterPass;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.render.target.CgRenderTarget;
import com.crystalgraphics.render.view.CgView;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Spike: a tilted panel in the world whose picture is painted in the frame, beginning with the world behind it, then a
 * pane of CSS glass and an opaque card on the 2D canvas. Where the mapping is right the panel's clear parts cannot be
 * told from the world around them.
 */
public class CgUiWorldBackdropScene implements InteractiveSceneLifecycle {

    private static final boolean SHOTS = Boolean.getBoolean("crystalgui.harness.backdrop.shots");
    private static final float WIDE = 6, TALL = 3.4f;
    private static final int PX = 1024, PY = 580;

    private final Matrix4f model = new Matrix4f();
    private final CgCanvas canvas = new CgCanvas();
    private Camera3D camera;
    private CgRenderTarget picture;
    private CgMaterialInstance behind, shown;
    private CgRenderStage.Registration stage;
    private int frames;

    @Override
    public void init(HarnessContext ctx) {
        camera = ctx.getCamera3D();
        camera.moveCamera(0, 2, 6);
        camera.setYaw(0);
        picture = CgRenderTarget.create("backdrop_spike", PX, PY, CgRenderTarget.Format.RGBA16F);
        behind = CgMaterial.load("cgui_harness:shaders/world_backdrop.shader").instance();
        shown = CgMaterial.load("crystalgraphics:shaders/materials/surface/picture.shader").instance();
        shown.sampler("_Picture", 0, picture.texture());
        // Things to be seen through it, at different depths
        int[] colours = {0xFFE0483E, 0xFF3FA65B, 0xFF3B7DD8, 0xFFE8B931, 0xFF8E5BD0};
        for (int i = 0; i < colours.length; i++) {
            int colour = colours[i];
            CgScene.client().quad(1.1f, 2.6f, null).solid()
                    .paint((c, w, h) -> c.box(0, 0, w, h).fill(colour).draw())
                    .at(-4 + i * 2, 1.6, -5 - i % 2 * 2).spawn();
        }
        stage = CgRenderStage.TRANSLUCENT.register(1000, this::paint);
    }

    private void paint(CgStageFrame frame) {
        // One shot without the panel, to measure the backdrop against
        if (frame.view() != CgView.main() || SHOTS && frames > 90 && frames <= 120) return;
        CgCamera eye = frame.camera();
        Quaternionf turned = new Quaternionf().rotationY((float) Math.toRadians(25))
                .rotateX((float) Math.toRadians(-8));
        model.translation((float) (0.3 - eye.x()), (float) (2.2 - eye.y()), (float) (0 - eye.z()))
                .rotate(turned).scale(WIDE, TALL, 1);
        homography(new Matrix4f(eye.projection()).mul(eye.view()).mul(model));

        CgGraphTexture into = CgGraphTexture.imported("backdrop_spike", picture.beginDraw(false));
        CgCamera flat = new CgCamera().screenLens(PX, PY);
        CgRasterPass first = frame.recording().raster("spike.behind").color(into, CgLoad.CLEAR).camera(flat)
                .readsColor(frame.target());
        first.draw(CgMeshShapes.quad(), behind)
                .transform(new Matrix4f().translation(PX / 2f, PY / 2f, 0).scale(PX, -PY, 1));
        first.end();

        canvas.begin(frame.recording(), into, CgLoad.load(), flat, 1);
        canvas.box(90, 90, 460, 400).radius(28).fill(0x30FFFFFF).backdropFilter(CgBackdropFilter.acrylic(18, 1.4f, 0.1f,
                0x2000E0FF)).border(2, 0x80FFFFFF).draw();
        canvas.box(620, 120, 320, 110).radius(16).fill(0xFF1B2430).border(2, 0xFF4DA3FF).draw();
        canvas.box(620, 260, 320, 46).radius(23).fill(0xFF4DA3FF).draw();
        canvas.box(4, 4, PX - 8, PY - 8).radius(18).border(3, 0xFFFFFFFF).draw();
        canvas.end();
        picture.drawn();

        CgRasterPass panel = frame.recording().raster("spike.panel").color(frame.target(), CgLoad.load())
                .depth(frame.depth(), CgLoad.load(), CgDepthAccess.WRITE).camera(eye);
        panel.draw(CgMeshShapes.quad(), shown).transform(new Matrix4f(model));
        panel.end();
    }

    /* From the picture's (u, v) to where the camera sees that point: linear in (u, v, 1) before the divide */
    private void homography(Matrix4f clip) {
        Vector4f origin = clip.transform(new Vector4f(-0.5f, 0.5f, 0, 1));
        Vector4f along = clip.transform(new Vector4f(0.5f, 0.5f, 0, 1)).sub(origin);
        Vector4f up = clip.transform(new Vector4f(-0.5f, -0.5f, 0, 1)).sub(origin);
        Vector3f w = new Vector3f(along.w, up.w, origin.w);
        behind.vec4("_Hx", (along.x + along.w) / 2, (up.x + up.w) / 2, (origin.x + origin.w) / 2, 0);
        behind.vec4("_Hy", (along.y + along.w) / 2, (up.y + up.w) / 2, (origin.y + origin.w) / 2, 0);
        behind.vec4("_Hw", w.x, w.y, w.z, 0);
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        frames++;
        HarnessWorld.fire(ctx, camera.getViewMatrix(), ctx.getProjection());
        if (!SHOTS) return;
        if (frames == 90) ctx.getArtifactService().requestCapture("front");
        if (frames == 119) ctx.getArtifactService().requestCapture("off");
        if (frames == 121) {
            camera.moveCamera(5, 2.4f, 4);
            camera.setYaw(49);
        }
        if (frames == 180) ctx.getArtifactService().requestCapture("side");
    }

    @Override
    public boolean editorEnvironment() {
        return true;
    }

    @Override
    public boolean uses3DCamera() {
        return true;
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return true;
    }

    @Override
    public boolean isRunning() {
        return !SHOTS || frames < 190;
    }

    @Override
    public void dispose() {
        if (stage != null) stage.close();
        if (picture != null) picture.release();
    }
}
