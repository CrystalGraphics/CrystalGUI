package com.crystalgui.widget.scene;

import com.crystalgraphics.render.CgFrameClock;
import java.util.ArrayDeque;
import com.crystalgui.core.signal.Connection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgPicture;
import com.crystalgraphics.camera.CgCamera;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.mc.level.CgDirection;
import com.crystalgraphics.mc.level.CgStructure;
import com.crystalgraphics.mc.render.world.CgBlockStateComponent;
import com.crystalgraphics.mc.render.world.CgLevelPicture;
import com.crystalgraphics.mc.render.world.CgPocketLevel;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.render.host.CgHostLevel;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.render.scene.component.CgLineBatchComponent;
import com.crystalgraphics.render.scene.component.CgPrimitiveComponent;
import com.crystalgraphics.render.view.CgView;
import com.crystalgraphics.render.view.CgViewPicture;
import com.crystalgraphics.shape.bounds.CgAABB;
import com.crystalgraphics.shape.bounds.CgAABBc;
import java.util.Locale;
import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.render.world.CgChildEntityComponent;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.State;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.core.undo.Edit;
import com.crystalgui.core.undo.UndoStack;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.Input;
import com.crystalgui.widget.scene.tool.ScenePreview;
import com.crystalgui.widget.scene.tool.SceneTool;
import com.crystalgui.widget.scene.tool.SceneToolContext;

/**
 * A 3D view in a UI, from a guidebook's multiblock to a structure editor: a scene of yours and its pocket level, through
 * a camera the pointer moves. Minecraft draws the level's blocks (its section compiler, a mod's models, resource packs);
 * your meshes, lights and entities stand among them. While it holds nothing of yours, Minecraft draws it alone and it
 * draws again only when something changes.
 *
 * <pre>{@code
 * SceneView tower = new SceneView();                                    // a scene, a camera, orbit by dragging
 * tower.level().place(CgStructure.load("mymod:tower"), 0, 0, 0);
 * tower.camera().frame();                                               // all of it in view
 * tower.layers().set(SceneView.Layers.upTo(2));                         // layer by layer, as GuideME does
 * tower.cycle(new CgBlockPos(2, 0, 2),                                  // any of these is accepted here
 *         CgBlockState.parse("minecraft:oak_planks"), CgBlockState.parse("minecraft:spruce_planks"));
 * tower.append(SceneMarker.block(new CgBlockPos(2, 1, 2)).content(new UIText("The controller")));
 * }</pre>
 *
 * <p>An editor:</p>
 *
 * <pre>{@code
 * SceneView editor = new SceneView();
 * editor.navigation().set(SceneNavigation.BLENDER);
 * editor.editedIn(undo);                                                // each tool's edit one undo step
 * editor.tool().set(new BlockPlaceTool(brush));
 * editor.onPick.connect(hit -> inspector.show(hit));                    // a press no tool took
 * CgHostThread.RENDER.run(() -> editor.scene().pointLight().at(1, 3, 1).intensity(4f).spawn());   // lights the blocks
 * }</pre>
 *
 * <ul>
 *   <li>Its level is made on first ask ({@link #level()}); where pocket levels cannot exist it throws with the reason,
 *       and the view shows its scene alone. Detached, a view closes the level it made and keeps its blocks; attached
 *       again, it makes a new one from them: ask {@code level()} each time rather than keeping it.</li>
 *   <li>Its scene is the render thread's, as every scene: spawn and move your components there
 *       ({@code CgHostThread.RENDER.run}). Its tools change the level and scene through {@link SceneToolContext}.</li>
 *   <li>A press is picked on the render thread and reaches the tool a frame later, its drags and release after it, in
 *       order.</li>
 *   <li>The sheet sets its look: {@code sceneview::part(hover)}'s and {@code ::part(selection)}'s outline are the
 *       outlines drawn, {@code ::part(camera)}'s transition the camera's moves, {@code ::part(cycle)}'s
 *       transition-duration the time each cycled block shows.</li>
 *   <li>Several views may show one scene, each with its own camera: {@code new SceneView(editor.scene())}. The view
 *       that made a scene ticks its clock.</li>
 * </ul>
 */
public class SceneView extends UIElement {

    public static final Name NAME = Name.of("sceneview");

    /** {@code .cgui}'s {@code structure}: a structure's id, placed at the origin and framed. */
    public static final State<SceneView, String> STRUCTURE = State.<SceneView, String>of("structure", StateTypes.STRING,
            SceneView::structureId, SceneView::structure, "").describedAs("A structure's id, placed at the origin and framed.");
    /** {@code .cgui}'s {@code layers}: the highest layer shown; none for all. */
    public static final State<SceneView, Integer> LAYERS = State.<SceneView, Integer>of("layers", StateTypes.INT,
            v -> v.layers.get().max(), (v, y) -> v.layers.set(y == Integer.MAX_VALUE ? Layers.ALL : Layers.upTo(y)),
            Integer.MAX_VALUE).describedAs("The highest layer shown, as a guidebook builds up.");
    /** {@code .cgui}'s {@code view}: the camera's view, {@code front} to {@code isometric}. */
    public static final State<SceneView, SceneCamera.View> VIEW = State.<SceneView, SceneCamera.View>of("view",
            StateTypes.keyword(SceneCamera.View.class), v -> v.viewShown, SceneView::view, SceneCamera.View.ISOMETRIC).describedAs("The camera's view: front, back, left, right, top, bottom or isometric.");
    /** {@code .cgui}'s {@code turn}: degrees a second the camera turns about its target, as a guidebook's turntable. */
    public static final State<SceneView, Float> TURN = State.<SceneView, Float>of("turn", StateTypes.FLOAT,
            v -> (float) Math.toDegrees(v.turn.get()), (v, degrees) -> v.turn.set((float) Math.toRadians(degrees)), 0f)
            .describedAs("Degrees a second the camera turns about its target; 0 holds it still.");
    /** {@code .cgui}'s {@code navigation}: {@code orbit}, {@code blender}, {@code blockbench} or {@code fly}. */
    public static final State<SceneView, SceneNavigation.Preset> NAVIGATION = State.<SceneView, SceneNavigation.Preset>of(
            "navigation", StateTypes.keyword(SceneNavigation.Preset.class), v -> v.preset, SceneView::navigation,
            SceneNavigation.Preset.ORBIT).describedAs("How the pointer moves the camera: orbit, blender, blockbench or fly.");

    /** {@code .cgui}'s {@code showsBlocks}: {@link #showsBlocks()}, for a page to show something else by. Only reported. */
    public static final State<SceneView, Boolean> SHOWS_BLOCKS = State.<SceneView, Boolean>of("showsBlocks", StateTypes.BOOL,
            v -> showsBlocks(), (v, ignored) -> { }, true).omittedWhen(true)
            .describedAs("Whether this game can show blocks. Only reported: a page can show something else where it cannot.");

    public static final WidgetContract<SceneView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(SceneView.class, "sceneview")
                    .state(STRUCTURE).state(LAYERS).state(VIEW).state(TURN).state(NAVIGATION).state(SHOWS_BLOCKS)
                    .withDescribedChildren()
                    .build());

    /** Which of the level's layers show: blocks with {@code min <= y <= max}. */
    public record Layers(int min, int max) {
        public static final Layers ALL = new Layers(Integer.MIN_VALUE, Integer.MAX_VALUE);

        public Layers {
            if (min > max) throw new IllegalArgumentException("layers " + min + " to " + max + ": min above max");
        }

        /** Every layer up to {@code y}, as a guidebook builds up. */
        public static Layers upTo(int y) {
            return new Layers(Integer.MIN_VALUE, y);
        }

        /** Layer {@code y} alone. */
        public static Layers only(int y) {
            return new Layers(y, y);
        }

        public static Layers between(int min, int max) {
            return new Layers(min, max);
        }
    }

    static final String PART_HOVER = "hover", PART_SELECTION = "selection", PART_CAMERA = "camera", PART_CYCLE = "cycle";
    static final String PART_PREVIEW = "preview", PART_REMOVAL = "removal", PART_MARQUEE = "marquee";
    static final String PART_CONTENT = "content";
    /** Blocks a pick reaches. */
    private static final double REACH = 512.0;
    /** three.js's dolly step a wheel notch: 0.95 to the zoom speed. */
    private static final float WHEEL_SCALE = 0.95f;
    /** Blocks a second a fly camera moves, and Ctrl's multiple. */
    private static final float FLY_SPEED = 8f, SPRINT = 4f;

    /** A press no tool took, its button and modifiers in it; null where it met nothing. */
    public final Signal.Value<SceneHit> onPick = new Signal.Value<>();

    private final CgScene scene;
    private final boolean ownsScene;
    private final CgView view;
    private final CgViewPicture viewPicture;
    @Nullable
    private CgPocketLevel level;
    @Nullable
    private CgLevelPicture levelPicture;
    /** Whether it made its level, so closes it when detached; and what it kept of one closed so: blocks, corner, ticking. */
    private boolean madeLevel;
    @Nullable
    private CgStructure parked;
    private int parkedX, parkedY, parkedZ;
    private boolean parkedTicking;

    private final SceneCamera camera = new SceneCamera();
    private final Property<SceneNavigation> navigation = Property.of(SceneNavigation.ORBIT);
    private final Property<SceneTool> tool = new Property<>(null);
    private final SceneSelection selection = new SceneSelection();
    private final Property<SceneHit> hovered = new Property<>(null);
    private final Property<Layers> layers = Property.of(Layers.ALL);
    private final Property<Float> turn = Property.of(0f);
    @Nullable
    private UndoStack undo;

    private String structureId = "";
    private SceneNavigation.Preset preset = SceneNavigation.Preset.ORBIT;
    private SceneCamera.View viewShown = SceneCamera.View.ISOMETRIC;
    private final Map<CgBlockPos, CgBlockState[]> cycles = new LinkedHashMap<>();
    private float cycleClock;
    private int cycleIndex;

    private final UIElement hoverPart = part(PART_HOVER), selectionPart = part(PART_SELECTION);
    private final UIElement cameraPart = part(PART_CAMERA), cyclePart = part(PART_CYCLE);
    private final UIElement previewPart = part(PART_PREVIEW), removalPart = part(PART_REMOVAL), marqueePart = part(PART_MARQUEE);

    // What the last paint showed: its size in units and device pixels, and the pictures' versions
    private float widthUnits, heightUnits, deviceScale = 1f;
    private int deviceWidth, deviceHeight;
    private int samples = 1;
    private boolean showingView;
    private long paintedVersion = Long.MIN_VALUE;
    /** The picture switched to and not shown yet, and its version at the switch: it shows once that moves. */
    @Nullable
    private CgPicture switchedTo;
    private long switchedFrom;
    private boolean cameraMoved = true;
    private float paintedAspect;

    // The view's own components, made and changed on the render thread; each made unpickable
    private final Set<Object> own = Collections.newSetFromMap(Collections.synchronizedMap(new IdentityHashMap<>()));
    @Nullable
    private volatile CgLineBatchComponent outlines, overlays;
    private final List<CgBlockStateComponent> ghosts = new ArrayList<>();
    private final Preview preview = new Preview();
    private boolean previewShown;
    /** A tool's marquee, two corners in the view's units; null for none. */
    @Nullable
    private float[] marquee;

    // The pointer and the press under way
    private float pointerX, pointerY;
    private boolean pointerInside, pointerMoved, hoverAsked;
    private int pressButton = -1;
    private boolean pressTaken, toolPressing;
    /** A tool press's events, waiting for its pick to come back from the render thread. */
    private final ArrayDeque<Runnable> waiting = new ArrayDeque<>();
    private boolean pickPending;

    private final Context ctx = new Context();
    @Nullable
    private SceneTool begun;
    /** Edits recorded by the edit under way; null outside one. */
    @Nullable
    private List<Edit> recording;

    private final List<SceneMarker> markers = new ArrayList<>();
    private boolean occlusionAsked;
    /** What the last occlusion ask saw: the camera's, the level's and the anchors' stamps; asked again on a change. */
    private long occlusionCamera = Long.MIN_VALUE, occlusionLevel = Long.MIN_VALUE, occlusionAnchors = Long.MIN_VALUE;
    private long paintedCamera;
    private final double[] anchorScratch = new double[3];

    @Override
    public Name webDefaultsFor() {
        return NAME;
    }

    /** A view of a scene of its own. */
    public SceneView() {
        this(null);
    }

    /** A view of {@code shared}, with a camera of its own: another view of an editor's scene (Blender's quad view). */
    public SceneView(@Nullable CgScene shared) {
        super(NAME);
        this.ownsScene = shared == null;
        this.scene = shared != null ? shared : new CgScene();
        this.view = CgView.of(scene);
        this.viewPicture = CgViewPicture.of(view).background(0x00000000);
        // Contracted state: a peer sees a change only once it is announced
        for (Property<?> p : new Property<?>[] {navigation, layers, turn}) p.changed.connect((was, now) -> notifyStateChanged());
        if (ownsScene) {
            // On the frame's time, as the item and fluid views are: a capture holds the scene still
            double[] last = {CgFrameClock.seconds()};
            viewPicture.beforeDraw(() -> {
                double now = CgFrameClock.seconds();
                scene.tick(Math.min(0.25, Math.max(0.0, now - last[0])));
                last[0] = now;
            });
        }
        CgHostLevel shown = scene.hostLevel();
        if (shown instanceof CgPocketLevel pocket) adopt(pocket);
        setFocusPolicy(FocusPolicy.CLICK);

        UISlot slot = new UISlot();
        slot.set(Attribute.PART, PART_CONTENT);
        ShadowRoot shadow = attachShadow();
        shadow.append(hoverPart, selectionPart, cameraPart, cyclePart, previewPart, removalPart, marqueePart, slot);

        camera.everything(this::everything);
        layers.changed.connect((was, now) -> applyLayers());
        tool.changed.connect((was, now) -> switchTool(was, now));
        selection.changed.connect(this::outline);
        hovered.changed.connect((was, now) -> outline());
        camera.owner(this);
        camera.target().changed.connect((was, now) -> cameraMoved = true);
        camera.distance().changed.connect((was, now) -> cameraMoved = true);
        camera.yaw().changed.connect((was, now) -> cameraMoved = true);
        camera.pitch().changed.connect((was, now) -> cameraMoved = true);
        camera.projection().changed.connect((was, now) -> cameraMoved = true);
        camera.fov().changed.connect((was, now) -> cameraMoved = true);

        onMouseMove.connect(event -> {
            Box b = box();
            if (b == null) return;
            pointerInside = true;
            // A tool's press waits for its pick: until it and its drags have run, in order, they own the pointer
            if (toolPressing) return;
            Vector2f local = toLocal(event.getPosition().x(), event.getPosition().y());
            pointerX = local.x;
            pointerY = local.y;
            pointerMoved = true;
        });
        onMouseLeave.connect(event -> {
            pointerInside = false;
            if (pressButton < 0) {
                hovered.set(null);
                SceneTool t = tool.get();
                if (t != null) call(() -> t.hover(ctx, null));
            }
        });
        onMouseDown.connect(event -> {
            if (event.getDetail() == Input.KEYBOARD_DETAIL || pressButton >= 0) return;
            UIDocument document = document();
            if (document != null) document.focus().requestFocus(this);
            Vector2f local = toLocal(event.getPosition().x(), event.getPosition().y());
            press(event.getButtonId(), Input.modifiersNow(), local.x, local.y, event.getPosition().x(), event.getPosition().y());
            event.stopPropagation();
        });
        onMouseScroll.connect(event -> {
            float s = event.getScroll() > 0 ? WHEEL_SCALE : 1f / WHEEL_SCALE;
            camera.dolly(s, pointerX, pointerY, widthUnits, heightUnits);
            event.stopPropagation();
        });
        onKeyDown.connect(event -> {
            if (key(event.getKeyCode(), event.getModifiers())) event.stopPropagation();
        });

        onConnected(() -> {
            UIDocument document = document();
            if (document != null) {
                document.scheduler().every(this, this::frame);
                document.scheduler().afterLayout(this, this::placeMarkers);
            }
            CgHostThread.RENDER.run(this::spawnOwn);
            // Its level again, from what it kept when it was detached
            if (parked != null) level();
            SceneTool t = tool.get();
            if (t != null && begun == null) begin(t);
        });
    }

    @Override
    protected void disconnected() {
        super.disconnected();
        SceneTool t = begun;
        if (t != null) {
            begun = null;
            call(() -> t.end(ctx, SceneTool.End.COMPLETED));
        }
        CgHostThread.RENDER.run(this::removeOwn);
        asked.clear();
        park();
    }

    // The level it made closed, its blocks kept to make it again: Minecraft's copy is not held by a view nobody shows
    private void park() {
        CgPocketLevel l = level;
        if (l == null || !madeLevel) return;
        CgAABBc box = l.bounds();
        if (box != null) {
            parked = l.copy();
            parkedX = (int) box.minX();
            parkedY = (int) box.minY();
            parkedZ = (int) box.minZ();
        }
        parkedTicking = l.ticking();
        level = null;
        levelPicture = null;
        scene.hostLevel(null);
        CgHostThread.RENDER.run(l::close);
    }

    // ── The API ──────────────────────────────────────────────────────────────────────────────

    /** Its scene: your meshes, lights and components. The render thread's, as every scene. */
    public CgScene scene() {
        return scene;
    }

    /**
     * Its pocket level, made on first ask and drawn under its scene. Throws, with the reason, where pocket levels cannot
     * exist (1.7.10, 1.13.2, a dedicated server).
     */
    public CgPocketLevel level() {
        if (level == null) {
            CgPocketLevel made = CgPocketLevel.create();
            madeLevel = true;
            scene.hostLevel(made);
            adopt(made);
            CgStructure kept = parked;
            if (kept != null) {
                parked = null;
                made.place(kept, parkedX, parkedY, parkedZ).ticking(parkedTicking);
            }
            applyLayers();
        }
        return level;
    }

    /** Its level where one was made, else null: never makes one. */
    @Nullable
    public CgPocketLevel levelIfMade() {
        return level;
    }

    /** Its camera. */
    public SceneCamera camera() {
        return camera;
    }

    /** How the pointer moves the camera: {@link SceneNavigation#ORBIT} until set. */
    public Property<SceneNavigation> navigation() {
        return navigation;
    }

    /** What the left button does; null for none, when presses only reach {@link #onPick}. */
    public Property<SceneTool> tool() {
        return tool;
    }

    public SceneSelection selection() {
        return selection;
    }

    /** What the pointer is over, a frame behind it; null over nothing. */
    public Property<SceneHit> hovered() {
        return hovered;
    }

    /** Which layers of the level show. */
    public Property<Layers> layers() {
        return layers;
    }

    /** Radians a second the camera turns about its target while nothing is pressed: a guidebook's turntable. 0 by default. */
    public Property<Float> turn() {
        return turn;
    }

    /**
     * How many times its size on screen the scene is drawn at, 1 or 2, then shrunk to fit: 2 smooths the edges of a
     * character standing over the interface, for four times the pixels ({@link CgViewPicture#samples}).
     *
     * <pre>{@code
     * SceneView fighter = new SceneView().samples(2);   // over a page, with a transparent background
     * }</pre>
     *
     * <ul>
     *   <li>A view with a {@link #level} is drawn at its size on screen, whatever this says.</li>
     *   <li>Temporal anti-aliasing costs less and suits a view with a background of its own: it keeps no
     *       transparency.</li>
     * </ul>
     */
    public SceneView samples(int samples) {
        viewPicture.samples(samples);
        this.samples = samples;
        return this;
    }

    /** Every tool's edit becomes one step of {@code history}; null keeps none. */
    public SceneView editedIn(@Nullable UndoStack history) {
        this.undo = history;
        return this;
    }

    @Nullable
    public UndoStack history() {
        return undo;
    }

    /**
     * {@code structure} placed in its level with its corner at the origin, its entities as components of its scene, and
     * framed.
     */
    public SceneView structure(CgStructure structure) {
        CgPocketLevel l = level();
        l.place(structure, 0, 0, 0);
        CgHostThread.RENDER.run(() -> {
            for (CgStructure.Entity e : structure.entities()) {
                CgChildEntityComponent.of(scene, CgEntityRef.of(e.data())).at(e.x(), e.y(), e.z()).spawn();
            }
        });
        // At once: a guidebook turning from its first frame would end an animated framing before it began
        camera.frame(CgAABB.of(0, 0, 0, structure.sizeX(), structure.sizeY(), structure.sizeZ()), false);
        return this;
    }

    /** The structure {@code id} names ({@link CgStructure#load}), placed and framed; empty places nothing. */
    public SceneView structure(String id) {
        structureId = id;
        notifyStateChanged();
        if (id.isEmpty()) return this;
        // As an <img> with a missing src: the id is kept and the document still loads. So it does where there are no
        // pocket levels, as on a dedicated server checking it
        try {
            CgStructure found = CgStructure.load(id);
            if (showsBlocks()) structure(found);
        } catch (IllegalArgumentException missing) {
            CrystalGuiCore.LOGGER.warn("sceneview: {}", missing.getMessage());
        }
        return this;
    }

    /** Whether blocks can be shown here: false on 1.7.10, 1.13.2 and a dedicated server. */
    public static boolean showsBlocks() {
        return CgPlatform.get(CgPocketLevel.HOST).absent() == null;
    }

    /** The id {@link #structure(String)} was last given; empty for none. */
    public String structureId() {
        return structureId;
    }

    /** Turns the camera to {@code name}'s view at once: {@code front} to {@code isometric}. A document's first view. */
    public SceneView view(String name) {
        return view(SceneCamera.View.valueOf(name.toUpperCase(Locale.ROOT)));
    }

    /** Takes {@code view} at once: {@code SceneCamera.View.ISOMETRIC}. */
    public SceneView view(SceneCamera.View view) {
        viewShown = view;
        camera.view(view, false);
        notifyStateChanged();
        return this;
    }

    /** Takes a preset's navigation: {@code SceneNavigation.Preset.BLENDER}. */
    public SceneView navigation(SceneNavigation.Preset preset) {
        this.preset = preset;
        navigation.set(preset.navigation());
        return this;
    }

    /**
     * {@code pos} shows each of {@code states} in turn, as a recipe's slot cycles its alternatives: a multiblock that
     * accepts several blocks there. No states stops it.
     */
    public SceneView cycle(CgBlockPos pos, CgBlockState... states) {
        if (states.length == 0) cycles.remove(pos);
        else {
            cycles.put(pos, states.clone());
            level().setBlock(pos.x(), pos.y(), pos.z(), states[cycleIndex % states.length]);
        }
        return this;
    }

    /** The view its scene is drawn through: its flags and show settings. Its camera is this view's to set. */
    public CgView view() {
        return view;
    }

    @Override
    public boolean claimsChord(int key, int modifiers) {
        if (navigation.get().flies() && isFlyKey(key)) return true;
        SceneTool t = tool.get();
        if (t != null && t.hasAccept() && (key == CgKeyCodes.KEY_RETURN || key == CgKeyCodes.KEY_ESCAPE)) return true;
        return isViewKey(key);
    }

    // ── Drawing ──────────────────────────────────────────────────────────────────────────────

    @Override
    // Zoned for the performance pass: its cost and its allocation, per frame
    public void paintContent(CgUiPaintContext paint, Box box) {
        long zone = CgTrace.begin(UiTrace.FRAME, "scene:paint");
        long mark = CgTrace.allocationBegin(UiTrace.FRAME);
        try {
            paintContentInside(paint, box);
        } finally {
            CgTrace.allocationEnd(UiTrace.FRAME, "scene:paint", mark);
            CgTrace.end(zone);
        }
    }

    private void paintContentInside(CgUiPaintContext paint, Box box) {
        super.paintContent(paint, box);
        float w = box.width(), h = box.height();
        if (w <= 0f || h <= 0f) return;
        CgCanvas canvas = paint.canvas();
        widthUnits = w;
        heightUnits = h;
        deviceScale = canvas.deviceScale();
        deviceWidth = Math.max(1, Math.round(w * deviceScale));
        deviceHeight = Math.max(1, Math.round(h * deviceScale));

        float aspect = w / h;
        boolean wantView = wantsView();
        CgCamera lens = camera.camera(aspect);
        paintedCamera = stamp(lens);
        viewPicture.camera(lens);
        if (levelPicture != null && (cameraMoved || aspect != paintedAspect)) levelPicture.camera(lens);
        cameraMoved = false;
        paintedAspect = aspect;

        CgPicture want = wantView || levelPicture == null ? viewPicture : levelPicture;
        CgPicture other = want == viewPicture ? levelPicture : viewPicture;
        CgPicture shown = want;
        // A picture switched to holds what it drew when last asked, or nothing: the one showing stands in until it
        // has drawn again since the switch, so a turning camera never shows a frame from its last turn
        boolean switching = (want == viewPicture) != showingView && paintedVersion != Long.MIN_VALUE;
        if (!switching) {
            switchedTo = null;
        } else if (switchedTo != want) {
            switchedTo = want;
            switchedFrom = want.version();
        }
        boolean fresh = want.image(deviceWidth, deviceHeight, deviceScale) != null
                && (!switching || want.version() != switchedFrom);
        if (!fresh && other != null && other.image(deviceWidth, deviceHeight, deviceScale) != null) shown = other;
        if (shown == want) switchedTo = null;
        showingView = shown == viewPicture;
        paintedVersion = shown.version();
        canvas.picture(shown, 0f, 0f, w, h);
        for (SceneMarker marker : markers) marker.paintOutline(canvas);

        float[] m = marquee;
        if (m != null) {
            GeneralGroup g = marqueePart.getStyle().getGeneralGroup();
            float x = Math.min(m[0], m[2]), y = Math.min(m[1], m[3]);
            float mw = Math.abs(m[2] - m[0]), mh = Math.abs(m[3] - m[1]);
            canvas.box(x, y, mw, mh).fill(g.backgroundColor()).border(g.drawnOutlineWidth(), g.outlineColor()).draw();
        }
    }

    /** The version of the picture its last paint showed; {@code Long.MIN_VALUE} before one. */
    public long paintedVersion() {
        return paintedVersion;
    }

    /** Every change to what it paints repaints it; a live view repaints each frame. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    // The scene draws: anything of yours in it, an outline, a preview; or no level to draw alone
    private boolean wantsView() {
        if (level == null) return true;
        int ownCount = own.size();
        if (scene.primitives().size() > ownCount) return true;
        CgLineBatchComponent o = outlines, v = overlays;
        return o != null && o.lines() > 0 || v != null && v.lines() > 0 || previewShown;
    }

    // ── Each frame ──────────────────────────────────────────────────────────────────────────

    // Zoned for the performance pass: its cost and its allocation, per frame
    private void frame(float delta, Connection self) {
        long zone = CgTrace.begin(UiTrace.FRAME, "scene:frame");
        long mark = CgTrace.allocationBegin(UiTrace.FRAME);
        try {
            { if (!(frameInside(delta))) self.disconnect(); return; }
        } finally {
            CgTrace.allocationEnd(UiTrace.FRAME, "scene:frame", mark);
            CgTrace.end(zone);
        }
    }

    private boolean frameInside(float delta) {
        readSheet();
        if (camera.advance(delta)) cameraMoved = true;
        if (navigation.get().flies() && isFocused() && pressButton < 0) fly(delta);
        float spin = turn.get();
        if (spin != 0f && pressButton < 0) camera.yaw().set(camera.yaw().get() + spin * delta);
        advanceCycles(delta);

        // Keep the shown picture asked for while the paint is kept, and repaint when it changes
        CgPicture p = showingView || levelPicture == null ? viewPicture : levelPicture;
        CgPicture next = switchedTo;
        if (deviceWidth > 0) {
            p.image(deviceWidth, deviceHeight, deviceScale);
            if (next != null) next.image(deviceWidth, deviceHeight, deviceScale);
            CgPicture warm = warm();
            if (warm != null && warm != next) warm.image(deviceWidth, deviceHeight, deviceScale);
        }
        if (cameraMoved || p.version() != paintedVersion || wantsView() != showingView
                || next != null && next.version() != switchedFrom) repaint();

        boolean navigating = pressButton >= 0 && !toolPressing;
        if ((pointerInside || toolPressing) && !navigating && !hoverAsked && (pointerMoved || cameraMoved)) hover();
        if (!markers.isEmpty() && !occlusionAsked && occlusionStale()) askOcclusion();
        return true;
    }

    /**
     * The picture not shown, kept drawn while the view may switch to it: a picture left unasked forgets its image and
     * its view of the level within frames, and the first it draws again is empty. Only a level with nothing of yours in
     * the scene switches (an outline or preview of the view's own), and only while the pointer is in it or one shows.
     */
    @Nullable
    private CgPicture warm() {
        CgLevelPicture l = levelPicture;
        if (l == null || scene.primitives().size() > own.size()) return null;
        if (showingView) return l;
        return pointerInside ? viewPicture : null;
    }

    private void readSheet() {
        GeneralGroup c = cameraPart.getStyle().getGeneralGroup();
        List<TransitionSpec> move = c.transition();
        if (move.isEmpty()) camera.transition(0L, CgEasings.LINEAR);
        else camera.transition(move.get(0).durationNanos(), move.get(0).easing());
    }

    private void advanceCycles(float delta) {
        if (cycles.isEmpty() || level == null) return;
        List<TransitionSpec> period = cyclePart.getStyle().getGeneralGroup().transition();
        float seconds = period.isEmpty() ? 1f : Math.max(0.05f, period.get(0).durationNanos() / 1e9f);
        cycleClock += delta;
        if (cycleClock < seconds) return;
        cycleClock = 0f;
        cycleIndex++;
        for (Map.Entry<CgBlockPos, CgBlockState[]> e : cycles.entrySet()) {
            CgBlockPos pos = e.getKey();
            CgBlockState[] states = e.getValue();
            level.setBlock(pos.x(), pos.y(), pos.z(), states[cycleIndex % states.length]);
        }
    }

    private void fly(float delta) {
        int mods = Input.modifiersNow();
        float step = FLY_SPEED * delta * (CgModifiers.hasCtrl(mods) ? SPRINT : 1f);
        float f = axis(CgKeyCodes.KEY_W, CgKeyCodes.KEY_S), r = axis(CgKeyCodes.KEY_D, CgKeyCodes.KEY_A);
        float u = axis(CgKeyCodes.KEY_E, CgKeyCodes.KEY_Q);
        if (f != 0f || r != 0f || u != 0f) camera.fly(f * step, r * step, u * step);
    }

    private static float axis(int positive, int negative) {
        return (Input.isKeyDownNow(positive) ? 1f : 0f) - (Input.isKeyDownNow(negative) ? 1f : 0f);
    }

    // ── Picking ─────────────────────────────────────────────────────────────────────────────

    private void hover() {
        hoverAsked = true;
        pointerMoved = false;
        pick(pointerX, pointerY, hit -> {
            hoverAsked = false;
            if (pressButton >= 0 && !toolPressing) return;
            hovered.set(hit);
            SceneTool t = tool.get();
            // A press under way reaches the tool as drags; the hover only keeps what it is over current
            if (t != null && !toolPressing) call(() -> t.hover(ctx, hit));
        });
    }

    /**
     * What is under {@code (x, y)} of the view, in its units from its top left: the nearer of its level's block and its
     * scene's component, null for nothing, answered on the document's thread a frame later.
     */
    public void pick(float x, float y, Consumer<SceneHit> answer) {
        Vector3f origin = new Vector3f(), direction = new Vector3f();
        camera.ray(x, y, widthUnits, heightUnits, origin, direction);
        CgPocketLevel l = level;
        boolean components = showingView;
        float px = x * deviceScale, py = y * deviceScale;
        CgHostThread.RENDER.call(() -> hitAt(l, components, origin, direction, px, py)).then(answer::accept);
    }

    // Render thread: the level's block by Minecraft's clip, the scene's component by the view's pick; the nearer
    @Nullable
    private SceneHit hitAt(@Nullable CgPocketLevel l, boolean components, Vector3f o, Vector3f d, float px, float py) {
        SceneHit best = null;
        if (l != null && !l.closed()) {
            CgPocketLevel.Hit h = l.pick(o.x, o.y, o.z, d.x, d.y, d.z, REACH);
            if (h != null) {
                double dist = Math.sqrt(sq(h.x() - o.x) + sq(h.y() - o.y) + sq(h.z() - o.z));
                best = new SceneHit.Block(h.block(), h.face(), h.state(), h.outline(), h.x(), h.y(), h.z(), dist, -1, 0);
            }
        }
        if (components) {
            int drawn = l == null ? samples : 1;   // the pixels it is drawn at, not the screen's
            CgPrimitiveComponent<?> c = view.pick(px * drawn, py * drawn);
            if (c != null) {
                CgAABBc b = c.worldBounds();
                CgDirection[] face = new CgDirection[1];
                double t = b == null ? Math.sqrt(sq(c.x() - o.x) + sq(c.y() - o.y) + sq(c.z() - o.z)) : enter(o, d, b, face);
                if (t >= 0 && (best == null || t < best.distance())) {
                    best = new SceneHit.Component(c, face[0], o.x + d.x * t, o.y + d.y * t, o.z + d.z * t, t, -1, 0);
                }
            }
        }
        return best;
    }

    // Where a ray enters a box (slabs), and the face it enters by in face[0]; 0 and no face from inside, -1 for a miss
    private static double enter(Vector3f o, Vector3f d, CgAABBc b, CgDirection[] face) {
        double near = 0, far = Double.POSITIVE_INFINITY;
        face[0] = null;
        double[] origin = {o.x, o.y, o.z}, dir = {d.x, d.y, d.z};
        double[] min = {b.minX(), b.minY(), b.minZ()}, max = {b.maxX(), b.maxY(), b.maxZ()};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(dir[i]) < 1e-12) {
                if (origin[i] < min[i] || origin[i] > max[i]) return -1;
                continue;
            }
            double t0 = (min[i] - origin[i]) / dir[i], t1 = (max[i] - origin[i]) / dir[i];
            double in = Math.min(t0, t1);
            if (in > near) {
                near = in;
                // Moving up an axis enters by its low face
                face[0] = dir[i] > 0 ? LOW_FACES[i] : HIGH_FACES[i];
            }
            far = Math.min(far, Math.max(t0, t1));
            if (near > far) return -1;
        }
        return near;
    }

    private static final CgDirection[] LOW_FACES = {CgDirection.WEST, CgDirection.DOWN, CgDirection.NORTH};
    private static final CgDirection[] HIGH_FACES = {CgDirection.EAST, CgDirection.UP, CgDirection.SOUTH};

    private static double sq(double v) {
        return v * v;
    }

    // ── Pressing ────────────────────────────────────────────────────────────────────────────

    private void press(int button, int mods, float x, float y, float surfaceX, float surfaceY) {
        pointerX = x;
        pointerY = y;
        SceneNavigation.Action action = navigation.get().drag(button, mods, hovered.get() == null);
        pressButton = button;
        if (action != null) {
            float[] last = {x, y};
            Drag.start(this, surfaceX, surfaceY, button, null, 0f, new Drag.Listener() {
                @Override
                public void onDragUpdate(float px, float py, float sx, float sy, float dx, float dy) {
                    float mx = px - last[0], my = py - last[1];
                    last[0] = px;
                    last[1] = py;
                    switch (action) {
                        case ORBIT -> camera.orbit(mx, my, heightUnits);
                        case PAN -> camera.pan(mx, my, heightUnits);
                        case DOLLY -> camera.dolly((float) Math.pow(WHEEL_SCALE, my / 8f), sx, sy, widthUnits, heightUnits);
                        case LOOK -> camera.look(mx, my, heightUnits);
                    }
                }

                @Override
                public void onDragEnd(float px, float py) {
                    pressButton = -1;
                    pointerMoved = true;
                }

                @Override
                public void onDragCancel() {
                    pressButton = -1;
                }
            });
            return;
        }
        // The tool's: its press, drags and release wait for the press's pick, in order
        pressTaken = false;
        toolPressing = true;
        pickPending = true;
        float[] at = {x, y};
        pick(x, y, hit -> {
            pickPending = false;
            pointerX = x;
            pointerY = y;
            SceneHit pressed = hit == null ? null : hit.pressed(button, mods);
            SceneTool t = tool.get();
            if (t != null) pressTaken = callAnswer(() -> t.press(ctx, pressed));
            if (!pressTaken) onPick.emit(pressed);
            for (Runnable r; (r = waiting.poll()) != null; ) r.run();
        });
        Drag.start(this, surfaceX, surfaceY, button, null, 0f, new Drag.Listener() {
            @Override
            public void onDragUpdate(float px, float py, float sx, float sy, float dx, float dy) {
                at[0] = px;
                at[1] = py;
                later(() -> {
                    pointerX = at[0];
                    pointerY = at[1];
                    pointerMoved = true;
                    SceneTool t = tool.get();
                    if (pressTaken && t != null) call(() -> t.drag(ctx, hovered.get()));
                });
            }

            @Override
            public void onDragEnd(float px, float py) {
                pointerX = px;
                pointerY = py;
                later(() -> {
                    SceneTool t = tool.get();
                    if (pressTaken && t != null) call(() -> t.release(ctx, hovered.get()));
                    pressButton = -1;
                    toolPressing = false;
                    pointerMoved = true;
                });
            }

            @Override
            public void onDragCancel() {
                later(() -> {
                    pressButton = -1;
                    toolPressing = false;
                });
            }
        });
    }

    // Runs now, or after the press's pick where it is still on its way
    private void later(Runnable r) {
        if (pickPending) waiting.add(r);
        else r.run();
    }

    private boolean key(int key, int mods) {
        SceneTool t = tool.get();
        if (t != null && t.hasAccept() && (key == CgKeyCodes.KEY_RETURN || key == CgKeyCodes.KEY_ESCAPE)) {
            ctx.end(key == CgKeyCodes.KEY_RETURN ? SceneTool.End.ACCEPTED : SceneTool.End.CANCELLED);
            return true;
        }
        if (t != null && callAnswer(() -> t.key(ctx, key, mods))) return true;
        boolean ctrl = CgModifiers.hasCtrl(mods);
        switch (key) {
            case CgKeyCodes.KEY_NUMPAD1 -> camera.view(ctrl ? SceneCamera.View.BACK : SceneCamera.View.FRONT);
            case CgKeyCodes.KEY_NUMPAD3 -> camera.view(ctrl ? SceneCamera.View.LEFT : SceneCamera.View.RIGHT);
            case CgKeyCodes.KEY_NUMPAD7 -> camera.view(ctrl ? SceneCamera.View.BOTTOM : SceneCamera.View.TOP);
            case CgKeyCodes.KEY_NUMPAD5 -> camera.toggleProjection();
            case CgKeyCodes.KEY_DECIMAL -> camera.frame(selection);
            case CgKeyCodes.KEY_HOME -> camera.frame();
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean isViewKey(int key) {
        return key == CgKeyCodes.KEY_NUMPAD1 || key == CgKeyCodes.KEY_NUMPAD3 || key == CgKeyCodes.KEY_NUMPAD7
                || key == CgKeyCodes.KEY_NUMPAD5 || key == CgKeyCodes.KEY_DECIMAL || key == CgKeyCodes.KEY_HOME;
    }

    private static boolean isFlyKey(int key) {
        return key == CgKeyCodes.KEY_W || key == CgKeyCodes.KEY_A || key == CgKeyCodes.KEY_S || key == CgKeyCodes.KEY_D
                || key == CgKeyCodes.KEY_Q || key == CgKeyCodes.KEY_E;
    }

    // ── Tools ───────────────────────────────────────────────────────────────────────────────

    private void switchTool(@Nullable SceneTool was, @Nullable SceneTool now) {
        if (begun != null && begun == was) {
            SceneTool ending = begun;
            begun = null;
            call(() -> ending.end(ctx, SceneTool.End.COMPLETED));
        }
        if (now != null && document() != null) begin(now);
    }

    private void begin(SceneTool t) {
        begun = t;
        call(() -> t.begin(ctx));
    }

    // A tool's call: its previews cleared first, shown as it leaves them
    private void call(Runnable r) {
        preview.clear();
        try {
            r.run();
        } finally {
            preview.flush();
        }
    }

    private boolean callAnswer(BooleanSupplier r) {
        boolean[] taken = {false};
        call(() -> taken[0] = r.getAsBoolean());
        return taken[0];
    }

    // ── Outlines and previews: the view's own components ────────────────────────────────────

    // Render thread
    private void spawnOwn() {
        if (outlines != null) return;
        CgLineBatchComponent o = CgLineBatchComponent.of(scene).thickness(2f).pickable(false).spawn();
        CgLineBatchComponent v = CgLineBatchComponent.of(scene).thickness(2f).foreground(true).pickable(false).spawn();
        own.add(o);
        own.add(v);
        outlines = o;
        overlays = v;
        outline();
    }

    // Render thread
    private void removeOwn() {
        CgLineBatchComponent o = outlines, v = overlays;
        outlines = overlays = null;
        if (o != null) o.remove();
        if (v != null) v.remove();
        for (CgBlockStateComponent g : ghosts) g.remove();
        ghosts.clear();
        own.clear();
        viewPicture.view().releasePicture();
    }

    // The hovered block's shape and the selection, in the sheet's outline colours and widths
    private void outline() {
        CgLineBatchComponent o = outlines;
        if (o == null) return;
        GeneralGroup h = hoverPart.getStyle().getGeneralGroup(), s = selectionPart.getStyle().getGeneralGroup();
        int hoverColour = h.outlineColor(), selectColour = s.outlineColor();
        float width = Math.max(h.drawnOutlineWidth(), s.drawnOutlineWidth());
        o.thickness(width > 0f ? width : 2f);
        o.clear();
        SceneHit hit = hovered.get();
        if (hit instanceof SceneHit.Block b && (hoverColour >>> 24) != 0) {
            for (CgAABBc box : b.outline()) o.box(grown(box), hoverColour);
        } else if (hit instanceof SceneHit.Component c && (hoverColour >>> 24) != 0) {
            CgAABBc box = c.component().worldBounds();
            if (box != null) o.box(grown(box), hoverColour);
        }
        for (CgBlockPos p : selection.blocks()) o.box(p.x() - 0.002, p.y() - 0.002, p.z() - 0.002, p.x() + 1.002, p.y() + 1.002, p.z() + 1.002, selectColour);
        for (CgPrimitiveComponent<?> c : selection.components()) {
            CgAABBc box = c.worldBounds();
            if (box != null) o.box(grown(box), selectColour);
        }
        repaint();
    }

    // Out past the faces, so the outline is not lost in them (vanilla's 0.002)
    private static CgAABBc grown(CgAABBc b) {
        return CgAABB.of(b.minX() - 0.002, b.minY() - 0.002, b.minZ() - 0.002, b.maxX() + 0.002, b.maxY() + 0.002, b.maxZ() + 0.002);
    }

    /** What a tool shows: kept until its next call. */
    private final class Preview implements ScenePreview {
        private record Ghost(CgBlockPos pos, CgBlockState state) {
        }

        private final List<Ghost> ghostsWanted = new ArrayList<>();
        private final List<double[]> lines = new ArrayList<>(), onTop = new ArrayList<>();
        @Nullable
        private float[] marqueeWanted;

        @Override
        public ScenePreview ghost(CgBlockPos pos, CgBlockState state) {
            ghostsWanted.add(new Ghost(pos, state));
            return box(CgAABB.of(pos.x(), pos.y(), pos.z(), pos.x() + 1, pos.y() + 1, pos.z() + 1));
        }

        @Override
        public ScenePreview box(CgAABBc b) {
            return box(b, previewPart.getStyle().getGeneralGroup().outlineColor());
        }

        @Override
        public ScenePreview removal(CgAABBc b) {
            return box(b, removalPart.getStyle().getGeneralGroup().outlineColor());
        }

        @Override
        public ScenePreview marquee(float x0, float y0, float x1, float y1) {
            marqueeWanted = new float[]{x0, y0, x1, y1};
            return this;
        }

        @Override
        public ScenePreview box(CgAABBc b, int argb) {
            CgAABBc g = grown(b);
            double x0 = g.minX(), y0 = g.minY(), z0 = g.minZ(), x1 = g.maxX(), y1 = g.maxY(), z1 = g.maxZ();
            double[][] corners = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
            int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
            for (int[] e : edges) {
                double[] a = corners[e[0]], c = corners[e[1]];
                line(a[0], a[1], a[2], c[0], c[1], c[2], argb);
            }
            return this;
        }

        @Override
        public ScenePreview line(double x0, double y0, double z0, double x1, double y1, double z1, int argb) {
            lines.add(new double[]{x0, y0, z0, x1, y1, z1, argb});
            return this;
        }

        @Override
        public ScenePreview lineOnTop(double x0, double y0, double z0, double x1, double y1, double z1, int argb) {
            onTop.add(new double[]{x0, y0, z0, x1, y1, z1, argb});
            return this;
        }

        void clear() {
            ghostsWanted.clear();
            lines.clear();
            onTop.clear();
            marqueeWanted = null;
        }

        // What the tool left, into the view's components: the lines now, the ghosts on the render thread
        void flush() {
            CgLineBatchComponent v = overlays;
            if (v != null) {
                v.clear();
                for (double[] l : onTop) v.line(l[0], l[1], l[2], l[3], l[4], l[5], (int) l[6]);
            }
            outline();
            CgLineBatchComponent o = outlines;
            if (o != null) for (double[] l : lines) o.line(l[0], l[1], l[2], l[3], l[4], l[5], (int) l[6]);
            marquee = marqueeWanted;
            List<Ghost> wanted = new ArrayList<>(ghostsWanted);
            previewShown = !wanted.isEmpty() || !lines.isEmpty() || !onTop.isEmpty();
            CgHostThread.RENDER.run(() -> placeGhosts(wanted));
            repaint();
        }

        // Render thread: one pooled component per ghost
        private void placeGhosts(List<Ghost> wanted) {
            while (ghosts.size() > wanted.size()) {
                CgBlockStateComponent g = ghosts.remove(ghosts.size() - 1);
                own.remove(g);
                g.remove();
            }
            for (int i = 0; i < wanted.size(); i++) {
                Ghost w = wanted.get(i);
                if (i < ghosts.size()) {
                    ghosts.get(i).block(w.state()).at(w.pos().x(), w.pos().y(), w.pos().z());
                } else {
                    CgBlockStateComponent g = CgBlockStateComponent.of(scene, w.state())
                            .at(w.pos().x(), w.pos().y(), w.pos().z()).pickable(false).spawn();
                    own.add(g);
                    ghosts.add(g);
                }
            }
        }
    }

    // ── Markers ─────────────────────────────────────────────────────────────────────────────

    void addMarker(SceneMarker marker) {
        if (!markers.contains(marker)) markers.add(marker);
    }

    void removeMarker(SceneMarker marker) {
        markers.remove(marker);
    }

    /**
     * Whether the pointer's pick meets the block at {@code pos}: where a block's marker takes the pointer. Answered from the
     * hover already picked, a frame behind the pointer as it is; cleared as the pointer leaves the view, and a point
     * outside the view is never asked, since the view clips.
     */
    boolean pointsAt(CgBlockPos pos) {
        return hovered.get() instanceof SceneHit.Block hit && hit.pos().equals(pos);
    }

    /** Where a world point falls in the view, in its units from the top left; false behind the eye or unlaid. */
    boolean project(double x, double y, double z, Vector3f out) {
        return widthUnits > 0f && camera.project(x, y, z, widthUnits, heightUnits, out);
    }

    // Zoned for the performance pass: its cost and its allocation, per frame
    private void placeMarkers(float delta, Connection self) {
        long zone = CgTrace.begin(UiTrace.FRAME, "scene:markers");
        long mark = CgTrace.allocationBegin(UiTrace.FRAME);
        try {
            { if (!(placeMarkersInside(delta))) self.disconnect(); return; }
        } finally {
            CgTrace.allocationEnd(UiTrace.FRAME, "scene:markers", mark);
            CgTrace.end(zone);
        }
    }

    private boolean placeMarkersInside(float delta) {
        for (SceneMarker m : markers) m.place(this);
        return true;
    }

    // Whether occlusion may have changed since it was last asked: the camera, the level or an anchor moved
    private boolean occlusionStale() {
        CgPocketLevel l = level;
        return paintedCamera != occlusionCamera || l != null && l.version() != occlusionLevel
                || anchorsStamp() != occlusionAnchors;
    }

    // Every marker's anchor, as one number: equal while none moved
    private long anchorsStamp() {
        long anchors = markers.size();
        double[] a = anchorScratch;
        for (int i = 0; i < markers.size(); i++) {
            markers.get(i).anchor(a, 0);
            anchors = anchors * 31 + Double.hashCode(a[0]);
            anchors = anchors * 31 + Double.hashCode(a[1]);
            anchors = anchors * 31 + Double.hashCode(a[2]);
        }
        return anchors;
    }

    // The camera's place and turn, as one number: equal for an unmoved camera
    private static long stamp(CgCamera c) {
        long h = Double.hashCode(c.x());
        h = h * 31 + Double.hashCode(c.y());
        h = h * 31 + Double.hashCode(c.z());
        Matrix4fc v = c.view(), p = c.projection();
        h = h * 31 + Float.floatToIntBits(v.m02());
        h = h * 31 + Float.floatToIntBits(v.m12());
        h = h * 31 + Float.floatToIntBits(v.m22());
        h = h * 31 + Float.floatToIntBits(v.m01());
        h = h * 31 + Float.floatToIntBits(p.m00());
        h = h * 31 + Float.floatToIntBits(p.m11());
        return h;
    }

    // Each marker's anchor against the level's blocks, from the eye: hidden where a block is nearer
    private void askOcclusion() {
        CgPocketLevel l = level;
        if (l == null || widthUnits <= 0f) return;
        occlusionAsked = true;
        occlusionCamera = paintedCamera;
        occlusionLevel = l.version();
        occlusionAnchors = anchorsStamp();
        List<SceneMarker> asked = new ArrayList<>(markers);
        double[] points = new double[asked.size() * 3];
        for (int i = 0; i < asked.size(); i++) asked.get(i).anchor(points, i * 3);
        Vector3f eye = camera.projection().get() == SceneCamera.Projection.PERSPECTIVE ? camera.eye(new Vector3f()) : null;
        Vector3f origin = new Vector3f(), dir = new Vector3f();
        camera.ray(widthUnits / 2f, heightUnits / 2f, widthUnits, heightUnits, origin, dir);
        Vector3f forward = new Vector3f(dir);
        CgHostThread.RENDER.call(() -> {
            boolean[] hidden = new boolean[asked.size()];
            if (l.closed()) return hidden;
            for (int i = 0; i < hidden.length; i++) {
                double px = points[i * 3], py = points[i * 3 + 1], pz = points[i * 3 + 2];
                double ox, oy, oz;
                if (eye != null) {
                    ox = eye.x;
                    oy = eye.y;
                    oz = eye.z;
                } else {
                    // Orthographic: from far back along the view, through the point
                    ox = px - forward.x * REACH;
                    oy = py - forward.y * REACH;
                    oz = pz - forward.z * REACH;
                }
                double dx = px - ox, dy = py - oy, dz = pz - oz, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len < 1e-6) continue;
                CgPocketLevel.Hit h = l.pick(ox, oy, oz, dx / len, dy / len, dz / len, len);
                if (h == null) continue;
                double hit = Math.sqrt(sq(h.x() - ox) + sq(h.y() - oy) + sq(h.z() - oz));
                // A block marker's own block does not hide it: only what stands in front of its anchor
                hidden[i] = hit < len - 0.05 && !asked.get(i).owns(h.block());
            }
            return hidden;
        }).then(hidden -> {
            occlusionAsked = false;
            for (int i = 0; i < hidden.length; i++) asked.get(i).occluded(hidden[i]);
        });
    }

    // ── Inside ──────────────────────────────────────────────────────────────────────────────

    private void adopt(CgPocketLevel made) {
        level = made;
        levelPicture = CgLevelPicture.of(made);
        cameraMoved = true;
    }

    private void applyLayers() {
        CgPocketLevel l = level;
        if (l == null) return;
        Layers v = layers.get();
        if (v.min() == Integer.MIN_VALUE && v.max() == Integer.MAX_VALUE) l.visibleRange();
        else l.visibleRange(v.min(), v.max());
    }

    @Nullable
    private CgAABBc everything() {
        double[] b = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        CgPocketLevel l = level;
        if (l != null) {
            CgAABBc blocks = l.bounds();
            if (blocks != null) SceneSelection.grow(b, blocks.minX(), blocks.minY(), blocks.minZ(), blocks.maxX(), blocks.maxY(), blocks.maxZ());
        }
        return b[0] > b[3] ? null : CgAABB.of(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    private static UIElement part(String name) {
        UIElement e = new UIElement();
        e.set(Attribute.PART, name);
        e.setHitTest(false);
        return e;
    }

    /** {@link SceneToolContext}, over this view. */
    private final class Context implements SceneToolContext {
        @Override public SceneView view() { return SceneView.this; }
        @Override public CgPocketLevel level() { return SceneView.this.level(); }
        @Override public CgScene scene() { return scene; }
        @Override public SceneSelection selection() { return selection; }
        @Override public SceneCamera camera() { return camera; }
        @Override public ScenePreview preview() { return preview; }
        @Override public float pointerX() { return pointerX; }
        @Override public float pointerY() { return pointerY; }
        @Override public float width() { return widthUnits; }
        @Override public float height() { return heightUnits; }
        @Override public int button() { return toolPressing ? pressButton : -1; }
        @Override public int modifiers() { return Input.modifiersNow(); }

        @Override
        public void ray(Vector3f origin, Vector3f direction) {
            camera.ray(pointerX, pointerY, widthUnits, heightUnits, origin, direction);
        }

        @Override
        public void componentsIn(float x0, float y0, float x1, float y1, Consumer<List<CgPrimitiveComponent<?>>> answer) {
            float minX = Math.min(x0, x1), maxX = Math.max(x0, x1), minY = Math.min(y0, y1), maxY = Math.max(y0, y1);
            float w = widthUnits, h = heightUnits;
            CgCamera lens = camera.camera(w / Math.max(1f, h));
            CgHostThread.RENDER.call(() -> {
                List<CgPrimitiveComponent<?>> inside = new ArrayList<>();
                Matrix4f clip = new Matrix4f(lens.projection()).mul(lens.view());
                Vector4f p = new Vector4f();
                for (CgPrimitiveComponent<?> c : scene.primitives().all()) {
                    if (own.contains(c) || !c.visible()) continue;
                    p.set((float) (c.x() - lens.originX()), (float) (c.y() - lens.originY()), (float) (c.z() - lens.originZ()), 1f);
                    clip.transform(p);
                    if (p.w <= 0f) continue;
                    float sx = (p.x / p.w + 1f) * 0.5f * w, sy = (1f - p.y / p.w) * 0.5f * h;
                    if (sx >= minX && sx <= maxX && sy >= minY && sy <= maxY) inside.add(c);
                }
                return inside;
            }).then(answer::accept);
        }

        @Override
        public void edit(String name, Runnable change) {
            if (recording != null) {
                change.run();
                return;
            }
            List<Edit> made = new ArrayList<>();
            recording = made;
            try {
                change.run();
            } finally {
                recording = null;
            }
            UndoStack history = undo;
            if (history != null && !made.isEmpty()) history.push(new Step(name, made));
        }

        @Override
        public void setBlock(CgBlockPos pos, CgBlockState state) {
            CgBlockState before = SceneView.this.level().block(pos.x(), pos.y(), pos.z());
            if (before.equals(state)) return;
            // The level asked for when applied: a view detached and attached again has made a new one
            Edit e = new Edit() {
                @Override public void apply() { SceneView.this.level().setBlock(pos.x(), pos.y(), pos.z(), state); }
                @Override public void undo() { SceneView.this.level().setBlock(pos.x(), pos.y(), pos.z(), before); }
            };
            e.apply();
            if (recording != null) recording.add(e);
        }

        @Override
        public void transform(CgPrimitiveComponent<?> c, double x, double y, double z, Quaternionfc rotation, float sx,
                              float sy, float sz) {
            // Before is what this view last asked for, not the component's: that move may still wait on the render thread
            Placed before = asked.get(c);
            if (before == null) {
                before = new Placed(c.x(), c.y(), c.z(), new Quaternionf(c.rotation()), c.scaleX(), c.scaleY(), c.scaleZ());
            }
            Placed was = before, now = new Placed(x, y, z, new Quaternionf(rotation), sx, sy, sz);
            Edit e = new Edit() {
                @Override public void apply() { place(c, now); }
                @Override public void undo() { place(c, was); }
            };
            e.apply();
            if (recording != null) recording.add(e);
        }

        @Override
        public void end(SceneTool.End how) {
            SceneTool t = begun;
            if (t == null) return;
            begun = null;
            call(() -> t.end(ctx, how));
            if (tool.get() == t) begin(t);
        }
    }

    /** A transform as asked: where, turned and scaled. */
    private record Placed(double x, double y, double z, Quaternionf rotation, float sx, float sy, float sz) {
    }

    /** The transform each component was last asked for here, on the document's thread. */
    private final Map<CgPrimitiveComponent<?>, Placed> asked = new IdentityHashMap<>();

    // Render thread, as the scene; remembered here, and the selection's outline follows on the document's
    private void place(CgPrimitiveComponent<?> c, Placed p) {
        asked.put(c, p);
        Quaternionf rotation = new Quaternionf(p.rotation());
        CgHostThread.RENDER.run(() -> c.at(p.x(), p.y(), p.z()).rotation(rotation).scale(p.sx(), p.sy(), p.sz()));
        outline();
    }

    /** One undo step: what an edit recorded, undone in reverse. */
    private record Step(String name, List<Edit> edits) implements Edit {
        @Override
        public void apply() {
            for (Edit e : edits) e.apply();
        }

        @Override
        public void undo() {
            for (int i = edits.size() - 1; i >= 0; i--) edits.get(i).undo();
        }

        @Override
        public String label() {
            return name;
        }
    }
}
