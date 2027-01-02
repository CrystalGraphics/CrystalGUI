package com.crystalgui.harness.scene;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgGenericFamily;
import com.crystalgraphics.api.font.CgSystemFontFace;
import com.crystalgraphics.api.font.CgSystemFonts;
import com.crystalgraphics.api.mesh.CgMesh;
import com.crystalgraphics.api.mesh.CgMeshShapes;
import com.crystalgraphics.collision.CgCollisionWorld;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.camera.Camera3D;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.scene.test.HarnessWorld;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.api.material.CgSurfaceMaterial;
import com.crystalgraphics.platform.input.CgInputListener;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.world.CgEntityQuery;
import com.crystalgraphics.platform.world.CgWorldQuery;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.render.scene.component.CgQuadComponent;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.world.placement.CgPlacementFeel;
import com.crystalgraphics.world.placement.CgPlacementRules;
import com.crystalgraphics.world.placement.client.CgPlacementControls;
import com.crystalgraphics.world.placement.client.CgPlacementGhost;
import com.crystalgraphics.world.placement.session.CgPlaced;
import com.crystalgraphics.world.placement.session.CgPlacementSession;
import com.crystalgraphics.world.placement.solve.CgPlacements;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import javax.annotation.Nullable;

/**
 * Picking a screen up and hanging it, in a room with walls, a pillar, a table, a step and a low ceiling. It starts
 * with one in hand.
 *
 * <pre>{@code
 * python -I CrystalGraphics/tools/devbuild/harness.py --build --mode=cgui-world-placement
 * }</pre>
 *
 * Click places, right-click or Escape puts it away, scroll sizes it, Alt and scroll pushes it out or pulls it in, Alt
 * stops snapping, R turns it. Empty-handed: N takes a new one, a click on a screen lifts it, U takes the last back
 * down. The feel numbers are read from {@code harness-output/cgui-world-placement/feel.properties} whenever it changes.
 *
 * <p>{@code -Dcrystalgui.harness.placement.shots=true} looks at a wall, the floor, the pillar and open air by itself,
 * photographs each and exits.</p>
 */
public class CgUiWorldPlacementScene implements InteractiveSceneLifecycle, CgInputListener {

    private static final boolean SHOTS = Boolean.getBoolean("crystalgui.harness.placement.shots");
    private static final Path FEEL = Paths.get("harness-output", "cgui-world-placement", "feel.properties");

    /* Each is x0, y0, z0, x1, y1, z1 in blocks, the upper bound excluded */
    private static final int[][] ROOM = {
            {-8, 0, -9, 8, 6, -8},    // the far wall
            {-9, 0, -8, -8, 4, 0},    // a side wall
            {3, 0, -5, 4, 4, -4},     // a pillar
            {-5, 0, -4, -3, 1, -3},   // a table
            {-7, 0, -8, -5, 1, -6},   // a step
            {4, 4, -8, 8, 5, -4},     // a low ceiling
    };

    private final List<Screen> screens = new ArrayList<>();
    private final CgPlacementRules rules = CgPlacementRules.of(16f / 9).width(1, 12).reach(24);
    private final CgPlacementFeel feel = new CgPlacementFeel();
    private final CgCollisionWorld world = CgCollisionWorld.of(new Blocks(), CgEntityQuery.NONE);

    private CgPlacementSession session;
    private CgInputStage.Registration emptyHanded;
    private CgPlacementControls controls;
    private CgPlacementGhost ghost;
    private Screen lifted;
    private float lastWidth = 5;
    private long feelRead;
    private int frames;
    private Camera3D camera;

    private final class Screen implements CgPlaced {
        private final CgQuadComponent quad;
        private CgPlacement at;

        Screen(CgPlacement at) {
            quad = CgScene.client().quad(at.width(), at.height(), null).solid()
                    .paint(CgUiWorldPlacementScene::picture).spawn();
            move(at);
            screens.add(this);
        }

        @Override
        public void move(CgPlacement to) {
            at = to;
            quad.size(to.width(), to.height());
            quad.at(to.x(), to.y(), to.z()).rotation(to.rotation(new Quaternionf()));
        }

        @Override
        public void remove() {
            quad.remove();
            screens.remove(this);
        }
    }

    @Override
    public void init(HarnessContext ctx) {
        camera = ctx.getCamera3D();
        camera.moveCamera(0f, 1.7f, 3f);
        camera.setYaw(0f);
        camera.setPitch(0f);
        CgScene scene = CgScene.client();
        CgMesh cube = CgMeshShapes.cube();
        CgSurfaceMaterial.Builder stone = CgSurfaceMaterial.of("harness:placement_stone").tint(0xFF8A8F98);
        CgSurfaceMaterial.Builder wood = CgSurfaceMaterial.of("harness:placement_wood").tint(0xFF9C7A55);
        var pale = stone.build();
        var brown = wood.build();
        var dark = CgSurfaceMaterial.of("harness:placement_dark").tint(0xFF767B84).build();
        for (int[] box : ROOM) {
            for (int x = box[0]; x < box[3]; x++) {
                for (int y = box[1]; y < box[4]; y++) {
                    for (int z = box[2]; z < box[5]; z++) {
                        var look = box[4] - box[1] == 1 && box[1] == 0 ? brown : (x + y + z & 1) == 0 ? pale : dark;
                        scene.mesh(cube, look).at(x + 0.5, y + 0.5, z + 0.5).scale(0.999f).spawn();
                    }
                }
            }
        }
        readFeel();
        emptyHanded = CgInputStage.WORLD.register(10, this);
        pickUp(null);
    }

    private static void picture(CgCanvas canvas, int width, int height) {
        canvas.box(0, 0, width, height).fill(0xFF14161C).draw();
        canvas.box(width * 0.04f, height * 0.06f, width * 0.92f, height * 0.72f).fill(0xFF2B4C7E).draw();
        canvas.triangle(width * 0.45f, height * 0.3f, width * 0.45f, height * 0.54f, width * 0.57f, height * 0.42f)
                .color(0xFFFFFFFF).draw();
        canvas.box(width * 0.04f, height * 0.84f, width * 0.92f, height * 0.04f).fill(0xFF3A3F4B).draw();
        canvas.box(width * 0.04f, height * 0.84f, width * 0.37f, height * 0.04f).fill(0xFFE8414E).draw();
    }

    private void pickUp(@Nullable Screen existing) {
        if (session != null) return;
        lifted = existing;
        if (existing != null) existing.quad.visible(false);
        session = CgPlacementSession.pick(rules)
                .feel(feel)
                .width(lastWidth)
                .from(existing == null ? null : existing.at)
                .neighbours(() -> screens.stream().filter(s -> s != lifted).map(s -> s.at).toList())
                .target(at -> {
                    if (lifted == null) return CgReply.of(new Screen(at));
                    lifted.move(at);
                    return CgReply.of(lifted);
                })
                .onEnd(this::putDown)
                .start();
        controls = CgPlacementControls.attach(session);
        ghost = new CgPlacementGhost(CgScene.client(), CgUiWorldPlacementScene::picture, font());
    }

    private void putDown(CgPlacementSession ended) {
        if (ended.solution() != null && ended.state() == CgPlacementSession.State.PLACED) {
            lastWidth = ended.solution().placement().width();
        }
        if (lifted != null) lifted.quad.visible(true);
        lifted = null;
        ghost.remove();
        ghost = null;
        session = null;
    }

    @Nullable
    private static CgFont font() {
        CgSystemFonts fonts = CgSystemFonts.get();
        CgSystemFontFace face = fonts.generic(CgGenericFamily.SANS_SERIF, CgFontStyle.REGULAR);
        return face == null ? null : fonts.load(face, CgFontStyle.REGULAR, 48);
    }

    /* The eye and where it looks, from the camera's own vector: no yaw convention to convert */
    private float yaw() {
        Vector3f look = camera.getLookVector();
        return (float) Math.toDegrees(Math.atan2(look.x, look.z));
    }

    private float pitch() {
        return (float) Math.toDegrees(-Math.asin(camera.getLookVector().y));
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        frames++;
        if (frames % 30 == 0) readFeel();
        if (session != null) {
            session.update(frame.getDeltaTime(), world, camera.getPosX(), camera.getPosY(), camera.getPosZ(), yaw(),
                    pitch());
            if (session != null) ghost.show(session, camera.getPosX(), camera.getPosY(), camera.getPosZ());
        }
        if (controls != null) controls.update();
        HarnessWorld.fire(ctx, camera.getViewMatrix(), ctx.getProjection());
        if (SHOTS) shots(ctx);
    }

    // ── Empty-handed ─────────────────────────────────────────────────────────

    @Override
    public boolean key(CgSystemInput.Keyboard.Event event) {
        if (session != null || !event.pressed()) return false;
        if (event.key() == CgKeyCodes.KEY_N) {
            pickUp(null);
            return true;
        }
        if (event.key() == CgKeyCodes.KEY_U && !screens.isEmpty()) {
            screens.get(screens.size() - 1).remove();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseButton(CgSystemInput.Mouse.Event event) {
        if (session != null || !event.state() || event.button() != 0) return false;
        Vector3f look = camera.getLookVector();
        Screen on = null;
        double nearest = Double.MAX_VALUE;
        for (Screen screen : screens) {
            double away = CgPlacements.strikes(screen.at, camera.getPosX(), camera.getPosY(), camera.getPosZ(),
                    look.x, look.y, look.z);
            if (away < nearest) {
                nearest = away;
                on = screen;
            }
        }
        if (on == null) return false;
        pickUp(on);
        return true;
    }

    @Override
    public String hudLine() {
        if (session == null) return "Empty-handed: N new screen, click a screen to lift it, U undo (" + screens.size() + ")";
        String where = session.solution() == null ? "" : " [" + session.solution().support().name().toLowerCase() + "]";
        return "Click place, right-click cancel, scroll size, Alt+scroll distance, Alt no snap, R turn" + where;
    }

    // ── Feel ─────────────────────────────────────────────────────────────────

    private void readFeel() {
        try {
            if (!Files.exists(FEEL)) {
                Files.createDirectories(FEEL.getParent());
                try (Writer out = Files.newBufferedWriter(FEEL)) {
                    out.write("# Read again whenever saved. Blocks and degrees.\n"
                            + "snap=0.2\nrelease=0.2\nturnStep=15\nturnSnap=4\nairDistance=5\nlift=0.03\nease=20\nsizeStep=1.08\n");
                }
                System.out.println("[placement] feel numbers: " + FEEL.toAbsolutePath());
            }
            long changed = Files.getLastModifiedTime(FEEL).toMillis();
            if (changed == feelRead) return;
            feelRead = changed;
            Properties read = new Properties();
            try (Reader in = Files.newBufferedReader(FEEL)) {
                read.load(in);
            }
            feel.snap(number(read, "snap", 0.2f)).release(number(read, "release", 0.2f))
                    .turnStep(number(read, "turnStep", 15)).turnSnap(number(read, "turnSnap", 4))
                    .airDistance(number(read, "airDistance", 5)).lift(number(read, "lift", 0.03f))
                    .ease(number(read, "ease", 20)).sizeStep(number(read, "sizeStep", 1.08f));
        } catch (IOException | NumberFormatException bad) {
            System.err.println("[placement] feel not read: " + bad);
        }
    }

    private static float number(Properties from, String name, float otherwise) {
        String value = from.getProperty(name);
        return value == null ? otherwise : Float.parseFloat(value.trim());
    }

    // ── Shots ────────────────────────────────────────────────────────────────

    private void look(float x, float y, float z, float yawDegrees, float pitchDegrees) {
        camera.moveCamera(x - camera.getPosX(), y - camera.getPosY(), z - camera.getPosZ());
        camera.setYaw(yawDegrees);
        camera.setPitch(pitchDegrees);
    }

    private void shots(HarnessContext ctx) {
        int step = 60;
        if (frames == 1) look(0, 1.7f, 3, 0, 5);
        if (frames == step) ctx.getArtifactService().requestCapture("wall");
        if (frames == step + 5) session.confirm();
        if (frames == step + 10) {
            pickUp(null);
            look(0, 1.7f, 2, 20, -25);
        }
        if (frames == step * 2) ctx.getArtifactService().requestCapture("floor");
        if (frames == step * 2 + 5) look(1, 1.7f, 0, -32, 0);
        if (frames == step * 3) ctx.getArtifactService().requestCapture("pillar");
        if (frames == step * 3 + 5) look(0, 1.7f, 3, -90, 10);
        if (frames == step * 4) ctx.getArtifactService().requestCapture("air");
        if (frames == step * 4 + 5) look(-2.5f, 2, 1, 5, 5);
        if (frames == step * 5) ctx.getArtifactService().requestCapture("beside");
        if (frames == step * 5 + 5) {
            session.cancel();
            look(0, 2.5f, 4, 0, 0);
        }
        if (frames == step * 6) ctx.getArtifactService().requestCapture("placed");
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
        return !SHOTS || frames < 380;
    }

    @Override
    public void dispose() {
        if (controls != null) controls.close();
        if (emptyHanded != null) emptyHanded.close();
    }

    /* The room as a world to trace: its boxes, and the ground under it */
    private static final class Blocks implements CgWorldQuery {
        @Override public int collisionBoxes(int x, int y, int z, float[] out) {
            boolean full = y < 0;
            for (int[] box : ROOM) {
                full |= x >= box[0] && x < box[3] && y >= box[1] && y < box[4] && z >= box[2] && z < box[5];
            }
            if (!full) return 0;
            out[0] = out[1] = out[2] = 0;
            out[3] = out[4] = out[5] = 1;
            return 1;
        }
        @Override public float fluidHeight(int x, int y, int z) { return Float.NaN; }
        @Override public int fluidKind(int x, int y, int z) { return FLUID_NONE; }
        @Override public boolean loaded(int x, int z) { return true; }
        @Override public float collisionTop(int x, int y, int z) { return Float.NaN; }
        @Override public float collisionBottom(int x, int y, int z) { return Float.NaN; }
        @Override public int surface(int x, int y, int z) { return SURFACE_NONE; }
        @Override public float hardness(int x, int y, int z) { return Float.NaN; }
        @Override public int lightEmission(int x, int y, int z) { return 0; }
        @Override public int tint(int x, int y, int z) { return 0; }
        @Override public int biomeColor(int x, int y, int z, int kind) { return 0; }
        @Override public int precipitation(int x, int y, int z) { return PRECIPITATION_NONE; }
        @Override public int surfaceY(int x, int z, int kind) { return Integer.MIN_VALUE; }
        @Override public boolean spriteRect(int x, int y, int z, float[] out) { return false; }
        @Override public int light(int x, int y, int z) { return 0; }
        @Override public int mapColor(int x, int y, int z) { return 0; }
        @Override public int minY() { return -64; }
        @Override public int maxY() { return 320; }
        @Override public int seaLevel() { return 63; }
        @Override public int levelEpoch() { return 1; }
    }
}
