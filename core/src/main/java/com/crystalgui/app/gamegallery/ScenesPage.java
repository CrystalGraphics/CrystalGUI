package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

import javax.annotation.Nullable;

import org.joml.Vector2f;
import org.joml.Vector3f;

import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.mesh.CgMeshShapes;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.mc.item.CgItems;
import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.mc.level.CgStructure;
import com.crystalgraphics.mc.render.world.CgPocketLevel;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.serialization.nbt.CgNbt;
import com.crystalgraphics.render.scene.component.CgMeshComponent;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.undo.UndoStack;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.scene.SceneCamera;
import com.crystalgui.widget.scene.SceneHit;
import com.crystalgui.widget.scene.SceneMarker;
import com.crystalgui.widget.scene.SceneNavigation;
import com.crystalgui.widget.scene.SceneView;
import com.crystalgui.widget.scene.tool.BlockBreakTool;
import com.crystalgui.widget.scene.tool.BlockPickTool;
import com.crystalgui.widget.scene.tool.BlockPlaceTool;
import com.crystalgui.widget.scene.tool.BoxFillTool;
import com.crystalgui.widget.scene.tool.SceneToolButton;
import com.crystalgui.widget.scene.tool.SelectTool;
import com.crystalgui.widget.scene.tool.TransformTool;
import com.crystalgui.widget.text.UIText;

/**
 * NR8's scenes: a guidebook tower (layers, markers, a cycling block, turning) and a structure editor (every tool, undo,
 * save and load, a mesh and a light of ours among the blocks). Its checks drive both through the real input path.
 */
final class ScenesPage extends UIElement {

    private static final int SETTLE = 240;
    /** The block that cycles, and the window each side: the front faces south (+z), as View.FRONT sees it. */
    private static final CgBlockPos CYCLES = new CgBlockPos(2, 0, 2), FRONT = new CgBlockPos(2, 3, 4), BACK = new CgBlockPos(2, 3, 0);

    @Nullable
    private static volatile ScenesPage shown;

    /** The guidebook, from {@code assets/crystalgui/gallery/tower.cgui}; the editor, built here. */
    final SceneView tower, editor = new SceneView();
    final SceneMarker front, back;
    final UndoStack undo = new UndoStack();
    /** Before the Flattening (1.8.9-1.12.2) blocks have other names: the page's are named as the version names them. */
    private static final boolean FLATTENED = CgItems.shape() != CgItems.Shape.LEGACY;
    private static final CgBlockState OAK = block("minecraft:oak_planks", "minecraft:planks[variant=oak]");

    final Property<CgBlockState> brush = Property.of(OAK);
    final SelectTool select = new SelectTool();
    final TransformTool transform = new TransformTool();
    final BlockPlaceTool place = new BlockPlaceTool(brush);
    final BlockBreakTool breaker = new BlockBreakTool();
    final BoxFillTool fill = new BoxFillTool(brush);
    @Nullable
    volatile CgMeshComponent cube;
    @Nullable
    private String refused;

    ScenesPage() {
        addClass("gallery-page");
        append(GalleryKit.header(GalleryPage.SCENES));
        SceneView guidebook = null;
        SceneMarker f = null, b = null;
        refused = CgPlatform.get(CgPocketLevel.HOST).absent();
        if (refused == null) {
            guidebook = (SceneView) UiTemplates.load(FLATTENED ? "crystalgui:gallery/tower" : "crystalgui:gallery/tower_legacy")
                    .inflate();
            for (UIElement child : guidebook.children()) {
                if (child instanceof SceneMarker m && FRONT.equals(m.block())) f = m;
                if (child instanceof SceneMarker m && BACK.equals(m.block())) b = m;
            }
        }
        tower = guidebook == null ? new SceneView() : guidebook;
        front = f == null ? SceneMarker.block(FRONT) : f;
        back = b == null ? SceneMarker.block(BACK) : b;
        try {
            if (refused != null) throw new IllegalStateException(refused);
            build();
        } catch (IllegalStateException e) {
            // No pocket levels here (1.7.10, 1.13.2): the page says why, and its checks skip with it
            refused = e.getMessage();
            UIElement card = GalleryKit.card("No pocket levels on this version", refused);
            append(card);
        }
        onConnected(() -> shown = this);
    }

    private void build() {
        // The guidebook: the document's tower, turning, its windows and roof marked; a block that cycles, from Java
        tower.cycle(CYCLES, OAK, block("minecraft:spruce_planks", "minecraft:planks[variant=spruce]"),
                block("minecraft:birch_planks", "minecraft:planks[variant=birch]"));
        Slider layers = new Slider().setRange(0f, 6f).setStep(1f).setValue(6f);
        layers.attachListener(v -> tower.layers().set(v >= 6f ? SceneView.Layers.ALL : SceneView.Layers.upTo(Math.round(v))));
        layers.addClass("gallery-layers");
        Switch turn = new Switch();
        float spin = tower.turn().get();
        turn.setChecked(spin != 0f);
        turn.attachListener(on -> tower.turn().set(on ? spin : 0f));
        tower.addClass("gallery-guidebook");
        UIElement stage = GalleryKit.element("gallery-scene-stage");
        stage.append(tower);
        UIElement guide = GalleryKit.card("A guidebook's tower", "From a .cgui document: drag to orbit; Minecraft draws it "
                + "alone and again only as it turns, and the markers fade behind blocks");
        guide.addClass("gallery-scene-card");
        guide.append(stage, GalleryKit.row("gallery-controls", GalleryKit.text("Layers", "gallery-label"), layers,
                GalleryKit.element("gallery-spacer"), GalleryKit.row("gallery-labelled", turn, GalleryKit.text("Turn", "gallery-label"))));

        // The editor: Blender's navigation, the tool shelf, undo, save and load, a cube and a light of ours
        editor.addClass("gallery-editor");
        editor.navigation().set(SceneNavigation.BLENDER);
        editor.editedIn(undo);
        editor.structure(platform());
        editor.tool().set(select);
        CgHostThread.RENDER.run(() -> {
            cube = editor.scene().mesh(CgMeshShapes.cube(), CgMaterial.load("crystalgraphics:shaders/demo/copper.shader"))
                    .at(1.5, 1.5, 1.5).spawn();
            editor.scene().pointLight().at(3.5, 3.0, 1.5).color(0xFFFFC080).intensity(6f).spawn();
        });
        UIElement shelf = new UIElement();
        shelf.addClass("gallery-shelf");
        Button undoButton = new Button("Undo"), redoButton = new Button("Redo"), save = new Button("Save"), load = new Button("Load");
        undoButton.onPressed.connect(undo::undo);
        redoButton.onPressed.connect(undo::redo);
        CgStructure[] saved = {null};
        save.onPressed.connect(() -> saved[0] = CgStructure.fromNbt(editor.level().copy().toNbt()));
        load.onPressed.connect(() -> {
            if (saved[0] != null) editor.level().place(saved[0], 0, 0, 0);
        });
        shelf.append(SceneToolButton.of(editor, select, "select"), SceneToolButton.of(editor, transform, "move"),
                SceneToolButton.of(editor, place, "place"), SceneToolButton.of(editor, breaker, "break"),
                SceneToolButton.of(editor, new BlockPickTool(brush), "pick"), SceneToolButton.of(editor, fill, "fill"),
                undoButton, redoButton, save, load);
        UIText status = GalleryKit.text("Point at a block", "gallery-status-line");
        editor.hovered().changed.connect((was, hit) -> status.setText(hit == null ? "Point at a block" : hit.describe()));
        UIElement editStage = GalleryKit.element("gallery-scene-stage");
        editStage.append(editor);
        UIElement edit = GalleryKit.card("A structure editor", "Blender's navigation (middle drag), real tools with undo, "
                + "save and load, and a mesh and a light of ours among Minecraft's blocks");
        edit.addClass("gallery-scene-card");
        edit.append(shelf, editStage, status);
        append(GalleryKit.row("gallery-scene-row", guide, edit));
    }

    // A 6 x 1 x 6 floor to build on
    static CgStructure platform() {
        return CgStructure.builder(6, 1, 6).fill(0, 0, 0, 5, 0, 5, block("minecraft:smooth_stone", "minecraft:stone")).build();
    }

    // ── Checks ───────────────────────────────────────────────────────────────────────────────

    /** NR8's claims on this page. */
    static void checks() {
        String page = GalleryPage.SCENES.id();
        GalleryChecks.add("scenes.drawn", page, "A guidebook and an editor draw: the level, and the scene beside it", frame -> {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            boolean t = p.tower.paintedVersion() > 0, e = p.editor.paintedVersion() > 0;
            if (t && e) return Result.pass("both drawn by frame " + frame);
            // A small window shows one at a time: each in turn
            reveal(t ? p.editor : p.tower);
            return frame < SETTLE ? null : Result.fail("tower " + t + ", editor " + e);
        });
        GalleryChecks.add("scenes.pick", page, "A pointer over the tower meets its block", new Picked());
        GalleryChecks.add("scenes.pick-window", page, "A pointer anywhere over a glass window meets it", new PickedWindow());
        GalleryChecks.add("scenes.marker-area", page, "A pointer anywhere over a marked block hovers its marker, as an "
                + "image map's area", new MarkerArea());
        GalleryChecks.add("scenes.layers", page, "Layers hide what lies above: a ray down the wall stops at the top layer shown",
                new Layered());
        GalleryChecks.add("scenes.markers", page, "A marker behind a block is :occluded, one in front is not", new Markers());
        GalleryChecks.add("scenes.cycle", page, "A cycling block shows its alternatives in turn", new Cycling());
        GalleryChecks.add("scenes.place", page, "A click with the place tool sets the brush's block, one undo step", new Placing());
        GalleryChecks.add("scenes.place-on-component", page, "A click with the place tool on a component of ours places "
                + "against its face, not in it", new PlacingOnComponent());
        GalleryChecks.add("scenes.break", page, "A click with the break tool removes the block, one undo step", new Breaking());
        GalleryChecks.add("scenes.select", page, "A click on a component of ours selects it", new Selecting());
        GalleryChecks.add("scenes.transform", page, "Dragging the gizmo's x handle moves the selection along x; undo puts it back",
                new Transforming());
        GalleryChecks.add("scenes.fill", page, "A dragged box and Enter fill it as one undo step", new Filling());
        GalleryChecks.add("scenes.save", page, "The level saves as a structure file and loads back the same", frame -> {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            CgStructure copy = p.editor.level().copy();
            // Through the file's own bytes: gzipped NBT, as a structure block writes it
            ByteArrayOutputStream file = new ByteArrayOutputStream();
            CgStructure back;
            try {
                CgNbt.writeBinary(file, copy.toNbt(), true);
                back = CgStructure.read(new ByteArrayInputStream(file.toByteArray()));
            } catch (IOException e) {
                return Result.fail("the file did not round trip: " + e);
            }
            return back.equals(copy) ? Result.pass(copy.blockCount() + " blocks through a " + file.size() + "-byte file")
                    : Result.fail(copy.blockCount() + " saved, " + back.blockCount() + " loaded");
        });
    }

    @Nullable
    private static ScenesPage ready(int frame) {
        ScenesPage p = shown;
        return p == null || p.document() == null || frame < 30 ? null : p;
    }

    @Nullable
    private static Result waiting(int frame) {
        return frame < SETTLE ? null : Result.fail("the page never showed");
    }

    /** A pick over the tower's middle, answered a frame later. */
    private static final class Picked implements GalleryChecks.Run {
        private SceneHit hit;
        private boolean asked, answered;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            Box b = p.tower.box();
            if (!asked && b != null) {
                b.scrollIntoView();
                asked = true;
                p.tower.pick(b.width() / 2f, b.height() / 2f, h -> {
                    hit = h;
                    answered = true;
                });
            }
            if (!answered) return frame < SETTLE ? null : Result.fail("no answer");
            return hit instanceof SceneHit.Block block ? Result.pass(block.describe())
                    : Result.fail("met " + (hit == null ? "nothing" : hit.describe()));
        }
    }

    /** From the front, still: a 5 x 5 grid over the front window's face, its edges too, each meets the window. */
    private static final class PickedWindow implements GalleryChecks.Run {
        private int from = -1, answered;
        private final String[] missed = new String[25];
        private float spin;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            Box b = p.tower.box();
            if (from < 0) {
                from = frame;
                reveal(p.tower);
                spin = p.tower.turn().get();
                p.tower.turn().set(0f);
                p.tower.camera().view(SceneCamera.View.FRONT);
            }
            if (frame < from + 60 || p.tower.camera().moving() || b == null) return null;
            if (frame == from + 60) {
                Vector3f at = new Vector3f();
                for (int i = 0; i < 25; i++) {
                    int n = i;
                    double x = FRONT.x() + 0.05 + 0.225 * (i % 5), y = FRONT.y() + 0.05 + 0.225 * (i / 5);
                    if (!p.tower.camera().project(x, y, FRONT.z() + 1.0, b.width(), b.height(), at)) {
                        missed[n] = "behind the eye";
                        answered++;
                        continue;
                    }
                    p.tower.pick(at.x, at.y, h -> {
                        boolean met = h instanceof SceneHit.Block block && block.pos().equals(FRONT);
                        if (!met) missed[n] = String.format(Locale.ROOT, "(%.2f, %.2f) met %s", x, y,
                                h == null ? "nothing" : h.describe());
                        answered++;
                    });
                }
            }
            if (answered < 25) return frame < from + 400 ? null : Result.fail(answered + " of 25 answered");
            p.tower.turn().set(spin);
            StringBuilder out = new StringBuilder();
            for (String m : missed) if (m != null) out.append(out.length() == 0 ? "" : "; ").append(m);
            return out.length() == 0 ? Result.pass("25 points, edges too, meet the window") : Result.fail(out.toString());
        }
    }

    /**
     * From the front, still: with the pointer near the front window's corner, far from its hotspot, and the view's pick
     * meeting the window, a hit test there lands on the window's marker. Asked of the hit test, not the hover, which
     * a live cursor elsewhere on the screen moves between frames.
     */
    private static final class MarkerArea implements GalleryChecks.Run {
        private int from = -1;
        private float spin;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            Box b = p.tower.box();
            if (from < 0) {
                from = frame;
                reveal(p.tower);
                spin = p.tower.turn().get();
                p.tower.turn().set(0f);
                p.tower.camera().view(SceneCamera.View.FRONT);
            }
            if (frame < from + 60 || p.tower.camera().moving() || b == null) return null;
            int t = frame - from - 60;
            Vector3f at = new Vector3f();
            // A tenth in from the face's corner
            if (!p.tower.camera().project(FRONT.x() + 0.1, FRONT.y() + 0.1, FRONT.z() + 1.0, b.width(), b.height(), at)) {
                return Result.fail("the window is behind the eye");
            }
            float fx = at.x / b.width(), fy = at.y / b.height();
            if (t % 10 == 0) move(p.tower, fx, fy);
            if (t < 10) return null;
            boolean meets = p.tower.hovered().get() instanceof SceneHit.Block hit && hit.pos().equals(FRONT);
            if (!meets) return t < 120 ? null : Result.fail("the view never pointed at the window: " + p.tower.hovered().get());
            float[] s = surface(p.tower, fx, fy);
            Box under = p.tower.document().boxes().hitTest(s[0], s[1]);
            UIElement hit = under == null ? null : under.node();
            p.tower.turn().set(spin);
            return hit == p.front ? Result.pass("a hit test at the front window's corner lands on its marker")
                    : Result.fail("a hit test at the corner lands on " + (hit == null ? "nothing" : hit.getClass().getSimpleName()));
        }
    }

    /** Layers up to 2: a ray down the front wall meets layer 2; all layers again: layer 6. */
    private static final class Layered implements GalleryChecks.Run {
        private Integer sliced, whole;
        private int stage, at;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            CgPocketLevel level = p.tower.level();
            if (stage == 0) {
                p.tower.layers().set(SceneView.Layers.upTo(2));
                stage = 1;
                at = frame;
            } else if (stage == 1 && frame > at + 5) {
                stage = 2;
                CgHostThread.RENDER.call(() -> topAt(level)).then(y -> {
                    sliced = y;
                    p.tower.layers().set(SceneView.Layers.ALL);
                    CgHostThread.RENDER.call(() -> topAt(level)).then(all -> whole = all);
                });
            }
            if (sliced == null || whole == null) return frame < SETTLE * 2 ? null : Result.fail("no answer");
            return sliced == 2 && whole == 6 ? Result.pass("top 2 sliced, 6 whole")
                    : Result.fail("top " + sliced + " sliced, " + whole + " whole");
        }

        // Render thread: the top block of the front wall's left column, by a ray straight down
        private static int topAt(CgPocketLevel level) {
            CgPocketLevel.Hit h = level.pick(0.5, 30, 0.5, 0, -1, 0, 64);
            return h == null ? -1 : h.block().y();
        }
    }

    /** From the front, still: the front window's marker is in view, the back's behind the tower. */
    private static final class Markers implements GalleryChecks.Run {
        private int from = -1;
        private float spin;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            if (from < 0) {
                from = frame;
                reveal(p.tower);
                spin = p.tower.turn().get();
                p.tower.turn().set(0f);
                p.tower.camera().view(SceneCamera.View.FRONT);
            }
            if (frame < from + 60 || p.tower.camera().moving()) return null;
            boolean frontHidden = p.front.isOccluded(), backHidden = p.back.isOccluded();
            p.tower.turn().set(spin);
            return !frontHidden && backHidden ? Result.pass("front shown, back occluded")
                    : Result.fail("front occluded " + frontHidden + ", back occluded " + backHidden);
        }
    }

    /** The cycling block changes within a period and a half. */
    private static final class Cycling implements GalleryChecks.Run {
        private CgBlockState first;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            CgBlockState now = p.tower.level().block(CYCLES.x(), CYCLES.y(), CYCLES.z());
            if (first == null) first = now;
            if (!now.equals(first)) return Result.pass(first.block() + " then " + now.block());
            return frame < 30 + 150 ? null : Result.fail("still " + now.block());
        }
    }

    /** Points at the platform's middle and clicks: one more block; undo, one fewer; redo, back. */
    private static final class Placing implements GalleryChecks.Run {
        private int stage, at, before;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            int count = p.editor.level().copy().blockCount();
            switch (stage) {
                case 0 -> {
                    reveal(p.editor);
                    p.editor.tool().set(p.place);
                    p.editor.camera().view(SceneCamera.View.TOP);
                    before = count;
                    move(p.editor, 0.5f, 0.5f);
                    stage = 1;
                    at = frame;
                }
                case 1 -> {
                    if (frame < at + 40 || p.editor.camera().moving()) return null;
                    click(p.editor, 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
                    stage = 2;
                    at = frame;
                }
                case 2 -> {
                    if (count == before + 1) {
                        p.undo.undo();
                        stage = 3;
                        at = frame;
                    } else if (frame > at + 60) return Result.fail(count + " blocks after the click, " + before + " before");
                }
                case 3 -> {
                    if (count == before) {
                        p.undo.redo();
                        stage = 4;
                    } else if (frame > at + 30) return Result.fail("undo left " + count);
                }
                default -> {
                    if (count == before + 1) {
                        String label = p.undo.undoLabel();
                        // The level as the check found it: the checks after it click blocks this one would hide
                        p.undo.undo();
                        return Result.pass("placed, undone, redone: " + label);
                    }
                    return frame < at + 60 ? null : Result.fail("redo left " + count);
                }
            }
            return null;
        }
    }

    /** Clicks the block just placed: one fewer; undo puts it back. */
    private static final class Breaking implements GalleryChecks.Run {
        private int stage, at, before;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            int count = p.editor.level().copy().blockCount();
            switch (stage) {
                case 0 -> {
                    reveal(p.editor);
                    p.editor.tool().set(p.breaker);
                    p.editor.camera().view(SceneCamera.View.TOP);
                    before = count;
                    move(p.editor, 0.5f, 0.5f);
                    stage = 1;
                    at = frame;
                }
                case 1 -> {
                    if (frame < at + 40 || p.editor.camera().moving()) return null;
                    click(p.editor, 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
                    stage = 2;
                    at = frame;
                }
                case 2 -> {
                    if (count == before - 1) {
                        p.undo.undo();
                        stage = 3;
                        at = frame;
                    } else if (frame > at + 60) return Result.fail(count + " blocks after the click, " + before + " before");
                }
                default -> {
                    if (count == before) return Result.pass("broken and put back");
                    return frame < at + 30 ? null : Result.fail("undo left " + count);
                }
            }
            return null;
        }
    }

    /** From above, the place tool clicks the copper cube's top: the brush's block lands on it, the cell above. */
    private static final class PlacingOnComponent implements GalleryChecks.Run {
        private int stage, at;
        private CgBlockPos above;
        private String picked = "unasked";

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            CgMeshComponent c = p.cube;
            if (c == null) return frame < SETTLE ? null : Result.fail("the cube never spawned");
            Box b = p.editor.box();
            if (b == null) return null;
            switch (stage) {
                case 0 -> {
                    reveal(p.editor);
                    p.editor.tool().set(p.place);
                    p.editor.camera().view(SceneCamera.View.TOP);
                    above = new CgBlockPos((int) Math.floor(c.x()), (int) Math.floor(c.y()) + 1, (int) Math.floor(c.z()));
                    stage = 1;
                    at = frame;
                }
                case 1 -> {
                    if (frame < at + 40 || p.editor.camera().moving()) return null;
                    Vector3f s = new Vector3f();
                    if (!p.editor.camera().project(c.x(), c.y() + 0.5, c.z(), b.width(), b.height(), s)) return Result.fail("the cube is behind the eye");
                    move(p.editor, s.x / b.width(), s.y / b.height());
                    stage = 2;
                    at = frame;
                }
                case 2 -> {
                    if (frame < at + 10) return null;
                    Vector3f s = new Vector3f();
                    p.editor.camera().project(c.x(), c.y() + 0.5, c.z(), b.width(), b.height(), s);
                    float x = s.x, y = s.y;
                    p.editor.pick(x, y, hit -> picked = (hit == null ? "nothing" : hit.toString()) + " at " + Math.round(x)
                            + ", " + Math.round(y) + " of " + Math.round(b.width()) + " x " + Math.round(b.height()));
                    click(p.editor, s.x / b.width(), s.y / b.height(), CgMouseCodes.LEFT_BUTTON);
                    stage = 3;
                    at = frame;
                }
                default -> {
                    CgBlockState there = p.editor.level().block(above.x(), above.y(), above.z());
                    if (there != null && there.equals(p.brush.get())) {
                        p.undo.undo();
                        return Result.pass(there.block() + " placed on the cube, at " + above.x() + ", " + above.y() + ", " + above.z());
                    }
                    return frame < at + 60 ? null : Result.fail("nothing at " + above.x() + ", " + above.y() + ", " + above.z()
                            + "; the point picks " + picked);
                }
            }
            return null;
        }
    }

    /** Clicks the copper cube where the camera shows it: the selection holds it. */
    private static final class Selecting implements GalleryChecks.Run {
        private int stage, at;
        // What the clicked point picks: a miss tells a click that found nothing from one that found a block
        private volatile String picked = "not picked";

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            CgMeshComponent c = p.cube;
            if (c == null) return frame < SETTLE ? null : Result.fail("the cube never spawned");
            Box b = p.editor.box();
            if (b == null) return null;
            switch (stage) {
                case 0 -> {
                    reveal(p.editor);
                    p.editor.tool().set(p.select);
                    p.editor.selection().clear();
                    p.editor.camera().view(SceneCamera.View.ISOMETRIC);
                    stage = 1;
                    at = frame;
                }
                case 1 -> {
                    if (frame < at + 40 || p.editor.camera().moving()) return null;
                    Vector3f s = new Vector3f();
                    if (!p.editor.camera().project(c.x(), c.y(), c.z(), b.width(), b.height(), s)) return Result.fail("the cube is behind the eye");
                    move(p.editor, s.x / b.width(), s.y / b.height());
                    stage = 2;
                    at = frame;
                }
                case 2 -> {
                    if (frame < at + 10) return null;
                    Vector3f s = new Vector3f();
                    p.editor.camera().project(c.x(), c.y(), c.z(), b.width(), b.height(), s);
                    click(p.editor, s.x / b.width(), s.y / b.height(), CgMouseCodes.LEFT_BUTTON);
                    float x = s.x, y = s.y;
                    p.editor.pick(x, y, hit -> picked = (hit == null ? "nothing" : hit.toString()) + " at " + Math.round(x)
                            + ", " + Math.round(y) + " of " + Math.round(b.width()) + " x " + Math.round(b.height()));
                    stage = 3;
                    at = frame;
                }
                default -> {
                    if (p.editor.selection().contains(c)) return Result.pass("the cube selected");
                    return frame < at + 60 ? null : Result.fail("selected " + p.editor.selection().components() + "; the point picks "
                            + picked);
                }
            }
            return null;
        }
    }

    /** With the cube selected, drags the gizmo's x handle right 60 units: x grows; undo puts it back. */
    private static final class Transforming implements GalleryChecks.Run {
        private int stage, at;
        private double startX;
        private final float[] grab = new float[4];
        /** How far along the handle's screen direction the drag goes, in its lengths: inside the view, as a user's. */
        private float reach;
        private final StringBuilder trail = new StringBuilder();

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            CgMeshComponent c = p.cube;
            Box b = p.editor.box();
            if (c == null || b == null) return frame < SETTLE ? null : Result.fail("no cube");
            switch (stage) {
                case 0 -> {
                    reveal(p.editor);
                    p.editor.selection().set(c);
                    p.editor.tool().set(p.transform);
                    p.editor.camera().view(SceneCamera.View.FRONT);
                    startX = c.x();
                    stage = 1;
                    at = frame;
                }
                case 1 -> {
                    if (frame < at + 40 || p.editor.camera().moving()) return null;
                    // The x handle's middle: 40 of its 80 units out from the pivot
                    SceneCamera cam = p.editor.camera();
                    float len = 40f * cam.worldPerPixel(c.x(), c.y(), c.z(), b.height());
                    Vector3f a = new Vector3f(), e = new Vector3f();
                    cam.project(c.x(), c.y(), c.z(), b.width(), b.height(), a);
                    cam.project(c.x() + len, c.y(), c.z(), b.width(), b.height(), e);
                    grab[0] = e.x;
                    grab[1] = e.y;
                    grab[2] = e.x - a.x;
                    grab[3] = e.y - a.y;
                    reach = 4.5f;
                    // A small view (854 x 480 at scale 3) holds less than four and a half handles: stop inside it
                    for (float x = grab[0] + grab[2] * reach, y = grab[1] + grab[3] * reach;
                         reach > 0.5f && (x < 0.05f * b.width() || x > 0.95f * b.width() || y < 0.05f * b.height()
                                 || y > 0.95f * b.height()); x = grab[0] + grab[2] * reach, y = grab[1] + grab[3] * reach) {
                        reach -= 0.25f;
                    }
                    trail.setLength(0);
                    trail.append(String.format(Locale.ROOT, "view %.0f x %.0f, grab %.0f,%.0f, handle %.0f,%.0f, reach %.2f; x",
                            b.width(), b.height(), grab[0], grab[1], grab[2], grab[3], reach));
                    trail.append(String.format(Locale.ROOT, " %.2f (hover)", c.x()));
                    move(p.editor, grab[0] / b.width(), grab[1] / b.height());
                    stage = 2;
                    at = frame;
                }
                case 2 -> {
                    if (frame < at + 10) return null;
                    trail.append(String.format(Locale.ROOT, " %.2f (press)", c.x()));
                    button(p.editor, grab[0] / b.width(), grab[1] / b.height(), CgMouseCodes.LEFT_BUTTON, true);
                    stage = 3;
                    at = frame;
                }
                case 3, 4, 5 -> {
                    if (frame < at + 4) return null;
                    // Out along the handle's own direction on screen, in three steps
                    trail.append(String.format(Locale.ROOT, " %.2f", c.x()));
                    float k = reach * (stage - 2) / 3f;
                    move(p.editor, (grab[0] + grab[2] * k) / b.width(), (grab[1] + grab[3] * k) / b.height());
                    stage++;
                    at = frame;
                }
                case 6 -> {
                    if (frame < at + 4) return null;
                    trail.append(String.format(Locale.ROOT, " %.2f", c.x()));
                    button(p.editor, (grab[0] + grab[2] * reach) / b.width(), (grab[1] + grab[3] * reach) / b.height(),
                            CgMouseCodes.LEFT_BUTTON, false);
                    stage = 7;
                    at = frame;
                }
                case 7 -> {
                    // The move's own step landed (a drag moves it live before the release records it)
                    if (c.x() > startX + 0.25 && "Move".equals(p.undo.undoLabel())) {
                        p.undo.undo();
                        stage = 8;
                        at = frame;
                    } else if (frame > at + 60) {
                        return Result.fail(String.format(Locale.ROOT, "x %.2f from %.2f (%s)", c.x(), startX, trail));
                    }
                }
                default -> {
                    if (Math.abs(c.x() - startX) < 1e-3) return Result.pass("moved along x and put back");
                    return frame < at + 30 ? null : Result.fail("undo left x " + c.x() + ", from " + startX);
                }
            }
            return null;
        }
    }

    /** From the top, drags a box over the platform's corner, Enter: four more blocks, then undo. */
    private static final class Filling implements GalleryChecks.Run {
        private int stage, at, before;

        @Override
        public Result step(int frame) {
            ScenesPage p = ready(frame);
            if (p == null) return waiting(frame);
            if (p.refused != null) return Result.skip(p.refused);
            int count = p.editor.level().copy().blockCount();
            switch (stage) {
                case 0 -> {
                    reveal(p.editor);
                    p.editor.selection().clear();
                    p.editor.tool().set(p.fill);
                    p.editor.camera().view(SceneCamera.View.TOP);
                    before = count;
                    move(p.editor, 0.42f, 0.42f);
                    stage = 1;
                    at = frame;
                }
                case 1 -> {
                    if (frame < at + 40 || p.editor.camera().moving()) return null;
                    button(p.editor, 0.42f, 0.42f, CgMouseCodes.LEFT_BUTTON, true);
                    stage = 2;
                    at = frame;
                }
                case 2 -> {
                    if (frame < at + 6) return null;
                    move(p.editor, 0.58f, 0.58f);
                    stage = 3;
                    at = frame;
                }
                case 3 -> {
                    if (frame < at + 6) return null;
                    button(p.editor, 0.58f, 0.58f, CgMouseCodes.LEFT_BUTTON, false);
                    stage = 4;
                    at = frame;
                }
                case 4 -> {
                    if (frame < at + 6) return null;
                    key(p.editor, CgKeyCodes.KEY_RETURN);
                    stage = 5;
                    at = frame;
                }
                case 5 -> {
                    if (count > before) {
                        int added = count - before;
                        p.undo.undo();
                        stage = 6;
                        at = frame;
                        filled = added;
                    } else if (frame > at + 60) return Result.fail("nothing filled");
                }
                default -> {
                    if (count == before) return Result.pass(filled + " filled in one step, undone");
                    return frame < at + 30 ? null : Result.fail("undo left " + (count - before) + " of " + filled);
                }
            }
            return null;
        }

        private int filled;
    }

    // ── Input, through the document's own path ────────────────────────────────────────────────

    private static void move(UIElement e, float fx, float fy) {
        float[] s = surface(e, fx, fy);
        UIDocument d = e.document();
        if (d != null) d.input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) s[0], (int) s[1], 0, 0,
                CgMouseCodes.NONE, false, 0f, -1L));
    }

    private static void button(UIElement e, float fx, float fy, int button, boolean down) {
        float[] s = surface(e, fx, fy);
        UIDocument d = e.document();
        if (d != null) d.input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) s[0], (int) s[1], 0, 0, button,
                down, 0f, System.currentTimeMillis()));
    }

    private static void click(UIElement e, float fx, float fy, int button) {
        button(e, fx, fy, button, true);
        button(e, fx, fy, button, false);
    }

    private static void key(UIElement e, int code) {
        UIDocument d = e.document();
        if (d == null) return;
        d.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, code, true, false, System.currentTimeMillis()));
        d.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, code, false, false, System.currentTimeMillis()));
    }

    // Scrolled into view: a check points at what it can see
    private static void reveal(UIElement e) {
        Box b = e.box();
        if (b != null) b.scrollIntoView();
    }

    // A fraction of an element's box in the surface's pixels
    private static float[] surface(UIElement e, float fx, float fy) {
        Box box = e.box();
        if (box == null) return new float[2];
        Vector2f s = Transform2D.apply(box.localToWorld(), fx * box.width(), fy * box.height());
        return new float[]{s.x, s.y};
    }

    private static CgBlockState block(String flattened, String legacy) {
        return CgBlockState.parse(FLATTENED ? flattened : legacy);
    }
}
