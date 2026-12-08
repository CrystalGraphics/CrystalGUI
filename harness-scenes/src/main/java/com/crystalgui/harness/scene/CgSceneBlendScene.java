package com.crystalgui.harness.scene;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgShadingModels;
import com.crystalgraphics.api.material.CgSurfaceMaterial;
import com.crystalgraphics.api.mesh.CgMesh;
import com.crystalgraphics.api.mesh.CgMeshShapes;
import com.crystalgraphics.gpu.resource.CgReadback;
import com.crystalgraphics.gpu.resource.CgTexture2D;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.platform.PlatformServiceHarness;
import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.render.view.CgView;
import org.joml.Matrix4f;

/**
 * The gate for a material blending in a 3D scene: an orange wall, and in front of it a blue cube each under
 * {@code MULTIPLY}, {@code DARKEN} and {@code LIGHTEN}, read back from the view's picture. Those three answer the same in
 * the HDR scene's linear light as in encoded colour. Prints {@code [scene-blend] PASS} or the failures, and ends itself.
 */
public class CgSceneBlendScene implements InteractiveSceneLifecycle {

    private static final int W = 640, H = 360, SETTLE = 20, GIVE_UP = 600, TOLERANCE = 6;
    private static final Matrix4f PROJECTION = new Matrix4f().perspective((float) Math.toRadians(60), (float) W / H, 0.1f, 100f);
    private static final int WALL = 0xFFCC7333, PANE = 0xFF4D99E6;
    private static final CgBlendMode[] MODES = {CgBlendMode.MULTIPLY, CgBlendMode.DARKEN, CgBlendMode.LIGHTEN};
    /** Multiply, the lesser and the greater of the two, a channel at a time. */
    private static final int[][] EXPECTED = {{0x3E, 0x45, 0x2E}, {0x4D, 0x73, 0x33}, {0xCC, 0x99, 0xE6}};
    private static final float[] AT = {-1.5f, 0f, 1.5f};

    private final CgScene scene = new CgScene();
    private final CgView view = CgView.of(scene);
    private final CgMaterial[] materials = new CgMaterial[MODES.length];
    private final byte[][] pixels = new byte[MODES.length][];
    private int frame, readAt = -1;
    private boolean running = true;

    @Override
    public void init(HarnessContext ctx) {
        CgMesh cube = CgMeshShapes.cube();
        scene.mesh(cube, CgSurfaceMaterial.of("harness:blend_wall").shading(CgShadingModels.UNLIT).tint(WALL).build())
                .at(0, 0, -8).scale(12f).spawn();
        for (int i = 0; i < MODES.length; i++) {
            materials[i] = CgSurfaceMaterial.of("harness:blend_" + MODES[i].name().toLowerCase()).blend(MODES[i])
                    .shading(CgShadingModels.UNLIT).tint(PANE).build();
            scene.mesh(cube, materials[i]).at(AT[i], 0, -4).scale(0.9f).spawn();
        }
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo info) {
        if (readAt >= 0 && frame > readAt + 30 || frame > GIVE_UP) {
            report();
            running = false;
            return;
        }
        scene.environment().set(CgView.main().environment());
        scene.tick(1.0 / 60.0);
        view.camera().set(0, 0, 0, new Matrix4f(), PROJECTION);
        CgTexture2D picture = view.renderPicture(W, H, 0xFF000000);
        boolean ready = CgPipelinePrecache.remaining() == 0;
        for (CgMaterial material : materials) ready &= material.precache();
        if (readAt < 0 && frame >= SETTLE && ready) readAt = frame + SETTLE;
        if (frame == readAt) {
            for (int i = 0; i < MODES.length; i++) read(picture, i);
        }
        frame++;
    }

    private void read(CgTexture2D picture, int which) {
        float halfWidth = (float) (3.55 * Math.tan(Math.toRadians(30))) * W / H;
        int x = Math.round(W / 2f + AT[which] / halfWidth * (W / 2f));
        CgReadback.texture(picture, 0, x, H / 2, 1, 1, data -> {
            byte[] out = new byte[4];
            data.get(out);
            pixels[which] = out;
        });
    }

    private void report() {
        int failed = PlatformServiceHarness.validationErrors() > 0 ? 1 : 0;
        for (int i = 0; i < MODES.length; i++) {
            if (pixels[i] == null) {
                System.out.println("[scene-blend] FAIL " + MODES[i] + ": nothing read back");
                failed++;
                continue;
            }
            int r = pixels[i][0] & 0xFF, g = pixels[i][1] & 0xFF, b = pixels[i][2] & 0xFF;
            boolean right = Math.abs(r - EXPECTED[i][0]) <= TOLERANCE && Math.abs(g - EXPECTED[i][1]) <= TOLERANCE
                    && Math.abs(b - EXPECTED[i][2]) <= TOLERANCE;
            if (!right) failed++;
            System.out.printf("[scene-blend] %s%s: (%d, %d, %d), expected (%d, %d, %d)%n", right ? "" : "FAIL ", MODES[i],
                    r, g, b, EXPECTED[i][0], EXPECTED[i][1], EXPECTED[i][2]);
        }
        System.out.println("[scene-blend] " + (failed == 0 ? "PASS" : failed + " failed"));
    }

    @Override
    public void dispose() {
        view.releasePicture();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean uses3DCamera() {
        return false;
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return true;
    }
}
