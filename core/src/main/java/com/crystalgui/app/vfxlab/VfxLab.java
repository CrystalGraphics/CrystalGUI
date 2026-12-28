package com.crystalgui.app.vfxlab;


import com.crystalgraphics.render.scene.renderer.CgSceneRenderer;
import com.crystalgraphics.render.view.CgView;
import com.crystalgraphics.render.scene.component.CgMeshComponent;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.mesh.CgMesh;
import com.crystalgraphics.api.mesh.CgMeshShapes;
import com.crystalgraphics.api.vertex.CgVertexFormat;
import com.crystalgraphics.demo.CgVfxDemoControls;
import com.crystalgraphics.frame.CgTickFunction;
import com.crystalgraphics.frame.CgTickGroup;
import com.crystalgraphics.frame.CgWorld;
import com.crystalgraphics.render.post.settings.CgPostSettings;
import com.crystalgraphics.render.scene.sort.CgSortLayer;
import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.vfx.CgVfxEffect;
import com.crystalgraphics.vfx.CgVfxRegistry;
import com.crystalgraphics.vfx.CgVfxSystem;
import com.crystalgraphics.vfx.effect.beam.CgEnergyWave;
import com.crystalgraphics.vfx.system.CgVfxSystemInstance;
import com.crystalgraphics.vfx.look.CgVfxLayout;
import com.crystalgraphics.vfx.look.CgVfxParam;
import com.crystalgraphics.vfx.look.CgVfxSchema;
import com.crystalgraphics.vfx.look.CgVfxValues;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.core.collection.tree.TreeDataSource;
import com.crystalgui.core.collection.tree.TreeRow;
import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.core.property.Property;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.collection.tree.TreeRenderer;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.config.ConfigForm;
import com.crystalgui.widget.config.Configurator;
import com.crystalgui.widget.config.ConfiguratorPanel;
import com.crystalgui.widget.config.ToolbarForm;
import com.crystalgui.widget.config.control.NumberControl;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

import javax.annotation.Nullable;

import com.crystalgraphics.api.material.CgMaterialInstance;

/**
 * A workbench for effects: pick one from the {@link CgVfxRegistry}, play it in the lab's 3D viewport, and edit its
 * parameters while it plays. Any host with a world renderer runs it, from a window on its desktop.
 *
 * <pre>{@code
 * // as an application: its world tick and its cleanup are its own; its viewport is a SceneView
 * desktop.applications().install(VfxLab.KIND);
 * desktop.applications().launch(VfxLab.KIND, workspace);
 *
 * // by hand, on a host that drives it itself:
 * VfxLab lab = new VfxLab();
 * VfxLab.openOn(desktop, lab);                                  // again to raise it; closed, the window is gone
 * // on the render thread: the effects play while the world fires this; the viewport draws at the draw point
 * CgTickFunction frames = CgWorld.client().schedule().add(CgTickGroup.SUBMIT, "mymod:lab", dt -> lab.render(seconds));
 * // closing for good, on the render thread:
 * frames.close();
 * lab.delete();
 * }</pre>
 *
 * <ul>
 *   <li>The panels may run on the document's thread: what they do to effects is queued for {@link #render}.</li>
 *   <li>Effects play in lab space, {@link #LAB_Y} below the world on a floor of their own: past every far plane of the
 *       host's camera, and the host's draws past the viewport's camera's.</li>
 *   <li>Edits reach every effect the lab spawned that is still playing, and every one it spawns after.</li>
 *   <li>A colour is edited as a swatch and an intensity, Unity's HDR colour: the swatch is the colour over its
 *       brightest channel, the intensity that channel. Curves, shakes and vectors are listed only.</li>
 *   <li>Copy puts the edited values on the clipboard as {@code .set(...)} lines for a look's builder.</li>
 *   <li>The Rendering tab sets the world's HDR scene and bloom and the blast's flash and impact frame for the whole run, the
 *       harness HUD's switches: {@link CgVfxDemoControls} is shared with its keys.</li>
 * </ul>
 */
public class VfxLab extends UIElement {

    public static final Name NAME = Name.of("vfxlab");

    /** The window's key on a desktop: one lab a desktop. */
    public static final String WINDOW_KEY = "crystalgui:vfx-lab";

    /**
     * The lab as an application, one a desktop: its launch opens the window and plays its effects in the world's frame.
     * Closing the window quits it and releases them; the next launch is a fresh lab. Minimised, or with the desktop
     * closed, it keeps playing.
     */
    public static final ApplicationKind KIND = ApplicationKind.define("crystalgui:vfx-lab").title("VFX Lab")
            .icon("crystalgui:apps/vfx-lab").startFolder("Create")
            .keywords("vfx", "effects", "particles", "lab")
            // Closing it ends it, releasing its effects and meshes; minimised, it is kept and frozen.
            .screen(s -> s.destroyOnClose())
            .launch(Instance::new).build();

    /** Lab space's floor: effects spawn above the origin of it, aimed along +x. */
    public static final double LAB_Y = -8192.0;

    private static final String FLOOR_SHADER = "crystalgraphics:shaders/materials/grid.shader";
    private static final String SKY_SHADER = "crystalgraphics:shaders/materials/sky.shader";
    private static final Matrix4fc SKY_SCALE = new Matrix4f().scale(600f);
    private static final float MAX_SPEED = 10f;
    /** Metres the floor's grid fades out by, from a quarter of it; the plane spans past it, so its edge never shows. */
    private static final float FLOOR_FADE = 500f;
    /** Seconds a status message stays. */
    private static final double MESSAGE_SECONDS = 3.0;

    /** The lab's scene: its effects, floor and sky, apart from the game's world. */
    private final CgScene scene = new CgScene();
    private final CgVfxSystem vfx = new CgVfxSystem().scene(scene);
    private final Queue<Runnable> pending = new ConcurrentLinkedQueue<>();
    private final List<CgVfxEffect<?>> live = new ArrayList<>();
    private final VfxViewport viewport = new VfxViewport(scene, LAB_Y + 1.5);
    private final CgMesh floor = CgMesh.build(CgVertexFormat.SPATIAL, m -> CgMeshShapes.plane(m, 1, 1, FLOOR_FADE * 2.5f, FLOOR_FADE * 2.5f));
    private final CgMesh sky = CgMeshShapes.sphere(24, 32);
    /** The floor and sky, kept under and round the eye: spawned once the pipelines are built. Render thread. */
    @Nullable
    private CgMeshComponent floorPart, skyPart;
    @Nullable
    private CgMaterialInstance floorMaterial, skyMaterial;
    private CgPipelinePrecache.Request stage;

    private final SearchField search = new SearchField();
    private final TreeView<Object> tree = new TreeView<>(new Effects());
    private final UIElement inspector = new UIElement();
    private final UIText title = new UIText("No effect");
    private final UIText id = new UIText("");
    private final UIElement stateDot = new UIElement();
    private final UIText stateText = new UIText("");
    private final UIText countText = new UIText("");
    private final UIText messageText = new UIText("");
    private final UIText effectText = new UIText("");
    private final UIText speedText = new UIText("");
    /** Puts every value back to the look's; shown while any differs. */
    private final UIElement resetAll = new UIElement();
    /** Each row's reset mark, by the value it edits. */
    private final List<Value> markedValues = new ArrayList<>();
    private final List<UIElement> marks = new ArrayList<>();
    private final Button pause = iconButton("lab-pause", "Pause", this::togglePause);
    private final Button loop = iconButton("lab-loop", "Loop: play the effect again once it ends", this::toggleLoop);
    /** Lab space under a night sky; {@link #nightMix} eases toward it on the render thread. */
    private volatile boolean night;
    private float nightMix;
    /** Bloom's intensity while switched off, given back when it comes on. */
    private volatile float bloomIntensity = CgPostSettings.DEFAULT_BLOOM_INTENSITY;
    /** The Rendering rows' reset marks and when each shows; checked every frame, since a harness key may move one. */
    private final List<UIElement> renderMarks = new ArrayList<>();
    private final List<BooleanSupplier> renderChanged = new ArrayList<>();
    @Nullable
    private ConfiguratorPanel params;
    @Nullable
    private volatile CgVfxRegistry.Entry selected;
    /** What the inspector edits, and the look's own values it resets to. */
    @Nullable
    private volatile CgVfxValues values, defaults;
    private volatile boolean looping, paused;
    private volatile float speed = 1f;
    /** Seconds of its own an effect plays before the lab lets go ({@link CgVfxEffect#stop}); 0 holds until Stop. */
    private volatile float hold = 4f;
    /** Metres along +x to the point on the floor effects aim at: where a beam hits and blasts. */
    private volatile float target = 30f;
    /** The lab's clock: the host's, scaled by the speed and held while paused. */
    private double hostClock = Double.NaN;
    private volatile int playing;
    private String message = "";
    /** Clears {@link #message} once it has been shown for {@link #MESSAGE_SECONDS}. */
    private Connection messageTimer = Connection.DISCONNECTED;

    public VfxLab() {
        super(NAME);
        set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);

        UIElement toolbar = new UIElement();
        toolbar.addClass("lab-toolbar");
        toolbar.append(iconButton("lab-play", "Play", this::play), pause,
                iconButton("lab-stop", "Stop: let every effect end", () -> pending.add(this::stopAll)),
                iconButton("lab-restart", "Restart", () -> pending.add(this::restart)), separator(), loop, separator());
        UIElement speedCell = new UIElement();
        speedCell.addClass("lab-speed");
        ToolbarForm.into(speedCell).prop(ConfigDescriptor.number("speed", "Speed").unit("×").decimals(2).scrubRate(0.01),
                Property.derived(() -> (double) speed, v -> speed = (float) Math.max(0.0, Math.min(MAX_SPEED, v))));
        UIElement holdCell = new UIElement();
        holdCell.addClass("lab-speed");
        ToolbarForm.into(holdCell).prop(ConfigDescriptor.number("hold", "Hold").unit("s").decimals(1).scrubRate(0.05)
                        .tooltip("Seconds an effect plays before it is let go: a beam's blast. 0 holds until Stop"),
                Property.derived(() -> (double) hold, v -> hold = (float) Math.max(0.0, v)));
        UIElement targetCell = new UIElement();
        targetCell.addClass("lab-speed");
        ToolbarForm.into(targetCell).prop(ConfigDescriptor.number("target", "Target").unit("m").decimals(0).scrubRate(0.2)
                        .tooltip("How far along the floor effects aim: where a beam hits and blasts"),
                Property.derived(() -> (double) target, v -> target = (float) Math.max(1.0, v)));
        toolbar.append(speedCell, holdCell, targetCell, slack(),
                iconButton("lab-copy", "Copy the edited values as .set(...) lines", this::copy),
                iconButton("lab-clear", "Clear every effect", () -> pending.add(this::clearAll)), separator(),
                iconButton("lab-camera", "Reset camera", viewport::resetCamera));

        UIElement effects = new UIElement();
        effects.addClass("lab-effects");
        search.setPlaceholder("Search effects");
        // Shown blurred too: an empty box with no hint reads as nothing at all.
        search.field().setPlaceholderShownUnfocused(true);
        search.onQueryChanged.connect(this::refreshTree);
        tree.addClass("lab-tree");
        tree.setItemHeight(40f);
        tree.setRenderer(new EffectRows());
        tree.onSelectionChanged.connect(this::picked);
        // Double-click or Enter on an effect plays it from the start.
        tree.onRowActivated.connect(this::activated);
        effects.append(search, tree);

        inspector.addClass("lab-inspector");
        UIElement head = new UIElement();
        head.addClass("lab-head");
        title.addClass("lab-title");
        id.addClass("lab-id");
        UIElement names = new UIElement();
        names.addClass("lab-names");
        names.append(title, id);
        resetAll.addClass("lab-reset");
        resetAll.addClass("lab-reset-all");
        Tooltip.attach(resetAll, "Reset every value to the effect's own");
        resetAll.onMouseDown.connect(event -> {
            resetEverything();
            event.stopPropagation();
        });
        resetAll.setDisplayed(false);
        head.append(names, resetAll);
        inspector.append(head);

        TabView side = new TabView();
        side.addClass("lab-side");
        side.addTab("Effect").content().append(inspector);
        side.addTab("Rendering").content().append(renderingPanel());
        side.selectIndex(0);

        SplitView panes = new SplitView();
        panes.addClass("lab-panes");
        panes.addPane();
        panes.paneContent(0, effects).paneContent(1, viewport).paneContent(2, side);
        panes.setWeights(0.2f, 0.55f, 0.25f);

        UIElement status = new UIElement();
        status.addClass("lab-status");
        stateDot.addClass("lab-state-dot");
        messageText.addClass("lab-message");
        effectText.addClass("lab-status-effect");
        status.append(stateDot, stateText, statusSeparator(), countText, slack(), messageText, effectText,
                statusSeparator(), speedText);
        append(toolbar, rule(), panes, rule(), status);

        refreshTree();
        List<CgVfxRegistry.Entry> entries = CgVfxRegistry.entries();
        if (!entries.isEmpty()) select(entries.get(0));
        onConnected(() -> document().scheduler().every(this, delta -> {
            showStatus();
            for (int i = 0; i < renderMarks.size(); i++) renderMarks.get(i).setDisplayed(renderChanged.get(i).getAsBoolean());
            return;
        }));
    }

    /**
     * Runs what the panels asked, spawns again with Loop on once the last effect has died, then updates and submits
     * the effects and lab space's floor and sky. Once a frame on the render thread, from a
     * tick function in the world schedule.
     */
    public void render(double seconds) {
        for (Runnable action; (action = pending.poll()) != null; ) action.run();
        live.removeIf(effect -> effect.state() == CgVfxEffect.State.DEAD);
        float letGo = hold;
        if (letGo > 0f) {
            for (CgVfxEffect<?> effect : live) {
                if (effect.state() == CgVfxEffect.State.PLAYING && effect.age() >= letGo) effect.stop();
            }
        }
        if (live.isEmpty() && looping && !paused) spawn();
        double elapsed = Double.isNaN(hostClock) ? 0.0 : seconds - hostClock;
        hostClock = seconds;
        scene.environment().set(CgView.main().environment());   // the game's settings and sky light
        scene.clock().paused(paused).timeScale(speed);
        scene.tick(elapsed);
        vfx.update(scene.clock().seconds());
        vfx.submit();
        viewport.particles(CgVfxSystem.particlesDrawn(viewport.view()));
        playing = live.size();
        if (floorMaterial == null) {
            floorMaterial = CgMaterial.load(FLOOR_SHADER).instance().set1f("_Fade", FLOOR_FADE);
            skyMaterial = CgMaterial.load(SKY_SHADER).instance();
            stage = CgPipelinePrecache.request(pipelines -> {
                pipelines.add(floorMaterial, false);
                pipelines.add(skyMaterial, false);
            });
        }
        easeNight((float) elapsed);
        if (!stage.ready()) return;
        if (floorPart == null) {
            floorPart = scene.mesh(floor, floorMaterial).layer(CgSortLayer.BACKGROUND).spawn();
            skyPart = scene.mesh(sky, skyMaterial).transform(SKY_SCALE).layer(CgSortLayer.BACKGROUND).spawn();
        }
        Vector3f eye = viewport.eye();
        // Under the eye, so flying never reaches its edge; the grid's lines are absolute and hold still. The sky round it
        floorPart.at(eye.x, LAB_Y, eye.z);
        skyPart.at(eye.x, eye.y, eye.z);
    }

    /** Moves the sky and floor a step toward day or night: the whole change in about 0.4 s. */
    private void easeNight(float elapsed) {
        float to = night ? 1f : 0f;
        if (nightMix == to || floorMaterial == null || skyMaterial == null) return;
        float step = elapsed * 2.5f;
        nightMix = Math.abs(to - nightMix) <= step ? to : nightMix + Math.signum(to - nightMix) * step;
        float mix = nightMix;
        floorMaterial.set1f("_Night", mix);
        skyMaterial.set1f("_Night", mix);
    }

    /** Releases the effects' meshes and the viewport's target. On the render thread, when the lab closes for good. */
    public void delete() {
        vfx.delete();
        if (floorPart != null) floorPart.remove();
        if (skyPart != null) skyPart.remove();
        viewport.release();
    }

    /** One running lab: its window, its effects' tick and its viewport's draw. */
    static final class Instance implements Application {

        @Nullable
        private final VfxLab lab;
        private final CgWorld world;
        /** The lab's frame at its own clock's seconds, and its release: the lab's own, a recorder in a test. */
        private final DoubleConsumer render;
        private final Runnable delete;
        /** Runs the release where the lab's GPU state lives: the render thread. */
        private final Consumer<Runnable> onRender;
        private boolean quit;
        /** Its world tick while it shows. Hidden, it is closed: the lab freezes, its GPU state kept. */
        @Nullable
        private CgTickFunction frames;
        /** The lab's own clock: only the ticks it was given, so a show resumes where the hide stopped. */
        private double seconds;

        Instance(AppContext app) {
            this(new VfxLab(), CgWorld.client());
        }

        private Instance(VfxLab lab, CgWorld world) {
            this(lab, world, lab::render, lab::delete, CgHostThread.RENDER::run);
        }

        /** Over {@code world}, with the lab's two calls given: a headless test's seam, no device and no viewport. */
        Instance(@Nullable VfxLab lab, CgWorld world, DoubleConsumer render, Runnable delete, Consumer<Runnable> onRender) {
            this.lab = lab;
            this.world = world;
            this.render = render;
            this.delete = delete;
            this.onRender = onRender;
            frames = schedule();
        }

        // On the world's clock: an effect plays as fast as the world it is in. It runs while the game is paused, which
        // is the game's state, not this instance's.
        private CgTickFunction schedule() {
            return world.schedule().add(CgTickGroup.SUBMIT, "crystalgui:vfx-lab", dt -> {
                seconds += dt;
                render.accept(seconds);
            }).whilePaused(true);
        }

        @Override
        public void hidden() {
            if (frames != null) frames.close();
            frames = null;
        }

        /** Added again, its first tick given 0: never the time it spent hidden, which would burst every effect. */
        @Override
        public void shown() {
            if (quit || frames != null) return;
            frames = schedule();
        }

        @Override
        public UIElement content() {
            return lab;
        }

        /** Stops playing and releases the lab: its window closed, or the host shutting down. */
        @Override
        public void dispose() {
            if (quit) return;
            quit = true;
            if (frames != null) frames.close();
            frames = null;
            // The document's thread; what the lab holds is the render thread's
            onRender.accept(delete);
        }
    }

    // ── Playback, on the render thread ──────────────────────────────────────

    private void spawn() {
        CgVfxRegistry.Entry entry = selected;
        CgVfxValues edited = values;
        if (entry == null || edited == null) return;
        CgVfxEffect<?> effect = entry.spawn(entry.look(), 0.0, LAB_Y + 1.5, 0.0, target, LAB_Y, 0.0);
        effect.ground(LAB_Y);
        for (Value value : Value.all(edited.layout())) value.apply(effect, edited);
        if (effect instanceof CgVfxSystemInstance<?> beam && beam.behaviour() instanceof CgEnergyWave) {
            CgVfxDemoControls.get().apply(beam);
        }
        live.add(vfx.play(effect));
    }

    private void restart() {
        clearAll();
        spawn();
    }

    private void stopAll() {
        for (CgVfxEffect<?> effect : live) effect.stop();
    }

    private void clearAll() {
        for (CgVfxEffect<?> effect : live) effect.kill();
        live.clear();
    }

    // ── Toolbar and status ──────────────────────────────────────────────────

    /** Resumes when paused, spawning only if nothing is left to resume; otherwise spawns another. */
    private void play() {
        boolean resumed = paused;
        if (resumed) togglePause();
        pending.add(() -> {
            if (!resumed || live.isEmpty()) spawn();
        });
    }

    private void togglePause() {
        paused = !paused;
        pause.setState("on", paused);
    }

    private void toggleLoop() {
        looping = !looping;
        loop.setState("on", looping);
    }

    private void showStatus() {
        int count = playing;
        boolean live = count > 0 && !paused;
        stateDot.setState("playing", live);
        stateDot.setState("paused", paused);
        stateText.setText(paused ? "Paused" : count > 0 ? "Playing" : "Idle");
        countText.setText(count == 1 ? "1 effect" : count + " effects");
        boolean telling = !message.isEmpty();
        messageText.setDisplayed(telling);
        if (telling) messageText.setText(message);
        CgVfxRegistry.Entry entry = selected;
        effectText.setText(entry == null ? "" : entry.name());
        speedText.setText(String.format(Locale.ROOT, "%.2f×", speed));
    }

    private void tell(String text) {
        message = text;
        messageTimer.disconnect();
        UIDocument document = document();
        if (document != null) messageTimer = document.scheduler().after(this, MESSAGE_SECONDS, () -> message = "");
    }

    private void copy() {
        CgVfxValues edited = values;
        if (edited == null) return;
        StringBuilder out = new StringBuilder();
        int count = 0;
        CgVfxLayout layout = edited.layout();
        for (Value value : Value.all(layout)) {
            out.append(".set(").append(layout.qualifiedName(value.param));
            if (value.entry >= 0) out.append(", ").append(value.entry);
            if (value.size() == 1) {
                out.append(", ").append(format(value.get(edited, 0))).append('f');
            } else {
                // A colour as a look takes it: 0xAARRGGBB, and the intensity past white.
                float k = intensity(edited, value);
                out.append(", ").append(String.format(Locale.ROOT, "0x%08X", swatch(edited, value)));
                if (k != 1f) out.append(", ").append(format(k)).append('f');
            }
            out.append(")\n");
            count++;
        }
        String copied = out.toString();
        CgHostThread.CLIENT.run(() -> CgClipboard.set(copied));
        tell("Copied " + count + " values");
    }

    // ── Rendering ───────────────────────────────────────────────────────────

    /** The run's render switches; its rows poll while shown, so a harness key's change shows too. */
    private ConfiguratorPanel renderingPanel() {
        ConfiguratorPanel panel = new ConfiguratorPanel();
        panel.addClass("lab-params");
        CgView lab = viewport.view();
        CgPostSettings bloom = lab.post().settings();   // the lab's own chain: the game's glow is left alone
        CgVfxDemoControls controls = CgVfxDemoControls.get();

        ConfigForm environment = panel.form().group("Environment");
        environment.prop(ConfigDescriptor.select("sky", "Sky", List.of("Day", "Night"))
                        .tooltip("Lab space's sky and floor: a bright day, or a starry night that lets glows read"),
                Property.derived(() -> night ? "Night" : "Day", v -> night = "Night".equals(v)));

        ConfigForm post = panel.form().group("Post processing");
        Configurator glow = post.prop(ConfigDescriptor.number("glow", "Glow").range(0f, 20f).decimals(2)
                        .tooltip("How much a glowing layer adds into the HDR scene"),
                Property.derived(() -> (double) lab.flag(CgSceneRenderer.SCENE_EMISSION),
                        v -> pending.add(() -> lab.override(CgSceneRenderer.SCENE_EMISSION, (float) (double) v))));
        resetTo(glow, () -> lab.flag(CgSceneRenderer.SCENE_EMISSION) != CgSceneRenderer.SCENE_EMISSION.get(),
                () -> lab.clearOverride(CgSceneRenderer.SCENE_EMISSION));
        post.prop(ConfigDescriptor.bool("bloom", "Bloom"), Property.derived(() -> bloom.bloomIntensity() > 0f, on -> pending.add(() -> {
            if (!on && bloom.bloomIntensity() > 0f) bloomIntensity = bloom.bloomIntensity();
            bloom.bloomIntensity(on ? bloomIntensity : 0f);
        })));
        Configurator intensity = post.prop(ConfigDescriptor.number("bloomIntensity", "Intensity").range(0f, 20f).decimals(2),
                Property.derived(() -> (double) (bloom.bloomIntensity() > 0f ? bloom.bloomIntensity() : bloomIntensity), v -> pending.add(() -> {
                    // Never 0: off is the switch above's.
                    bloomIntensity = (float) Math.max(0.01, v);
                    if (bloom.bloomIntensity() > 0f) bloom.bloomIntensity(bloomIntensity);
                })));
        resetTo(intensity, () -> (bloom.bloomIntensity() > 0f ? bloom.bloomIntensity() : bloomIntensity) != CgPostSettings.DEFAULT_BLOOM_INTENSITY, () -> {
            bloomIntensity = CgPostSettings.DEFAULT_BLOOM_INTENSITY;
            if (bloom.bloomIntensity() > 0f) bloom.bloomIntensity(CgPostSettings.DEFAULT_BLOOM_INTENSITY);
        });

        ConfigForm impact = panel.form().group("Impact");
        impact.prop(ConfigDescriptor.select("flash", "Flash", List.of("Double", "Single", "Off"))
                        .tooltip("The blast's flash: the wave's own double pulse, one pulse, or none"),
                Property.derived(() -> label(controls.flash().name().toLowerCase(Locale.ROOT)), v -> pending.add(
                        () -> controls.flash(CgVfxDemoControls.Flash.valueOf(v.toUpperCase(Locale.ROOT))))));
        impact.prop(ConfigDescriptor.bool("impactFrame", "Impact frame")
                        .tooltip("The inked beats and hitstop before the blast bursts"),
                Property.derived(() -> controls.impact(), on -> pending.add(() -> controls.impact(on))));
        impact.prop(ConfigDescriptor.bool("billows", "Smoke clouds")
                        .tooltip("Off keeps them simulated but undrawn, so the dome shows whole"),
                Property.derived(() -> controls.billows(), on -> pending.add(() -> controls.billows(on))));

        return panel;
    }

    /** A reset arrow on a Rendering row, shown while {@code changed}; {@code reset} runs on the render thread. */
    private void resetTo(Configurator row, BooleanSupplier changed, Runnable reset) {
        UIElement mark = new UIElement();
        mark.addClass("lab-reset");
        Tooltip.attach(mark, "Reset to the engine's default");
        mark.onMouseDown.connect(event -> {
            pending.add(reset);
            event.stopPropagation();
        });
        row.inline().append(mark);
        mark.setDisplayed(changed.getAsBoolean());
        renderMarks.add(mark);
        renderChanged.add(changed);
    }

    // ── The effect tree ─────────────────────────────────────────────────────

    /** Categories, then their effects, in registration order; filtered by the search. */
    private final class Effects implements TreeDataSource<Object> {
        @Override
        public List<Object> roots() {
            List<Object> categories = new ArrayList<>();
            for (CgVfxRegistry.Entry entry : CgVfxRegistry.entries()) {
                if (matches(entry) && !categories.contains(entry.category())) categories.add(entry.category());
            }
            return categories;
        }

        @Override
        public List<Object> children(Object parent) {
            List<Object> entries = new ArrayList<>();
            for (CgVfxRegistry.Entry entry : CgVfxRegistry.entries()) {
                if (entry.category().equals(parent) && matches(entry)) entries.add(entry);
            }
            return entries;
        }

        @Override
        public boolean hasChildren(Object item) {
            return item instanceof String;
        }

        private boolean matches(CgVfxRegistry.Entry entry) {
            String query = search.getText().toLowerCase(Locale.ROOT);
            return query.isEmpty() || entry.name().toLowerCase(Locale.ROOT).contains(query) || entry.id().contains(query)
                    || entry.category().toLowerCase(Locale.ROOT).contains(query);
        }
    }

    private static final class EffectRow extends UIElement {
        final UIElement twisty = new UIElement();
        final UIText label = new UIText("");

        EffectRow() {
            addClass("lab-tree-row");
            twisty.addClass(TreeView.TWISTY_CLASS);
            label.addClass("lab-tree-label");
            append(twisty, label);
        }
    }

    private static final class EffectRows implements TreeRenderer<Object> {
        @Override
        public UIElement createTemplate() {
            return new EffectRow();
        }

        @Override
        public void bind(Object item, TreeRow<Object> row, int index, UIElement template) {
            EffectRow view = (EffectRow) template;
            boolean category = item instanceof String;
            view.label.setText(category ? (String) item : ((CgVfxRegistry.Entry) item).name());
            view.setState("category", category);
        }
    }

    private void refreshTree() {
        tree.refresh();
        // Every category open: the list is short, and a search should show what it found.
        tree.setExpandedItems(new ArrayList<>(tree.roots()));
    }

    private void picked(Set<Integer> indices) {
        if (indices.isEmpty()) return;
        Object item = tree.rowAt(indices.iterator().next()).item();
        if (item instanceof CgVfxRegistry.Entry entry && entry != selected) select(entry);
    }

    private void activated(@Nullable Integer index) {
        if (index == null) return;
        TreeRow<Object> row = tree.rowAt(index);
        if (row == null || !(row.item() instanceof CgVfxRegistry.Entry entry)) return;
        if (entry != selected) select(entry);
        if (paused) togglePause();
        pending.add(this::restart);
    }

    // ── The inspector ───────────────────────────────────────────────────────

    private void select(CgVfxRegistry.Entry entry) {
        CgVfxValues edited = entry.look().copyValues();
        selected = entry;
        values = edited;
        defaults = entry.look().copyValues();
        pending.add(this::clearAll);
        title.setText(entry.name());
        id.setText(entry.id());

        // A new panel per effect: its rows carry reset marks no refill would take off.
        if (params != null) inspector.remove(params);
        markedValues.clear();
        marks.clear();
        resetAll.setDisplayed(false);
        ConfiguratorPanel panel = new ConfiguratorPanel();
        panel.addClass("lab-params");
        params = panel;
        inspector.append(panel);

        ConfigForm form = panel.form();
        CgVfxLayout layout = edited.layout();
        // A group a schema: the effect's own first, then each element's and kit's.
        for (CgVfxSchema schema : layout.schemas()) {
            ConfigForm group = form.group(title(schema), schema != layout.primary());
            for (CgVfxParam param : schema.params()) {
                if (param instanceof CgVfxParam.Scalar scalar) {
                    number(group, edited, new Value(scalar, -1));
                } else if (param instanceof CgVfxParam.Color) {
                    colour(group, edited, new Value(param, -1));
                } else if (param instanceof CgVfxParam.Palette palette) {
                    for (int e = 0; e < palette.count(); e++) colour(group, edited, new Value(palette, e));
                } else {
                    String kind = param instanceof CgVfxParam.Curve ? "Curve"
                            : param instanceof CgVfxParam.Vector ? "Vector" : "Shake";
                    group.prop(ConfigDescriptor.info(param.name(), label(param.name())), Property.of(kind));
                }
            }
        }
    }

    /** {@code crystalgraphics:wave/body} as {@code Wave body}. */
    private static String title(CgVfxSchema schema) {
        String path = schema.name().substring(schema.name().indexOf(':') + 1).replace('/', ' ');
        return label(path);
    }

    private void number(ConfigForm form, CgVfxValues edited, Value value) {
        float start = value.get(edited, 0);
        UIElement reset = new UIElement();
        Configurator row = form.prop(ConfigDescriptor.number(value.key(), value.label()).decimals(3)
                        .scrubRate(Math.max(0.001, Math.abs(start) * 0.005)),
                Property.derived(() -> (double) value.get(edited, 0), v -> {
                    value.set(edited, (float) (double) v, 0f, 0f, 0f);
                    edited(value, reset);
                }));
        withReset(row, reset, value);
    }

    /** One row: the swatch, its intensity beside it, and the reset mark. */
    private void colour(ConfigForm form, CgVfxValues edited, Value value) {
        UIElement reset = new UIElement();
        Configurator row = form.prop(ConfigDescriptor.color(value.key(), value.label()),
                Property.derived(() -> swatch(edited, value), argb -> {
                    float k = intensity(edited, value);
                    value.set(edited, CgVfxParam.Color.red(argb) * k, CgVfxParam.Color.green(argb) * k,
                            CgVfxParam.Color.blue(argb) * k, CgVfxParam.Color.alpha(argb));
                    edited(value, reset);
                }));
        NumberControl intensity = new NumberControl(ConfigDescriptor.number(value.key() + ".intensity", "Intensity")
                .tooltip("Intensity: the swatch's brightest channel").decimals(2).scrubRate(0.01), 1.0);
        intensity.addClass("lab-intensity");
        intensity.bind(Property.derived(() -> (double) intensity(edited, value), v -> {
            float from = intensity(edited, value), to = (float) Math.max(0.0, v);
            value.set(edited, value.get(edited, 0) / from * to, value.get(edited, 1) / from * to,
                    value.get(edited, 2) / from * to, value.get(edited, 3));
            edited(value, reset);
        }));
        row.inline().append(intensity);
        withReset(row, reset, value);
    }

    private void withReset(Configurator row, UIElement reset, Value value) {
        reset.addClass("lab-reset");
        reset.onMouseDown.connect(event -> {
            CgVfxValues edited = values, original = defaults;
            if (edited == null || original == null) return;
            value.copy(original, edited);
            edited(value, reset);
            event.stopPropagation();
        });
        row.inline().append(reset);
        reset.setDisplayed(false);
        markedValues.add(value);
        marks.add(reset);
    }

    private void resetEverything() {
        CgVfxValues edited = values, original = defaults;
        if (edited == null || original == null) return;
        for (int i = 0; i < markedValues.size(); i++) {
            markedValues.get(i).copy(original, edited);
            edited(markedValues.get(i), marks.get(i));
        }
    }

    /** After an edit: the mark shows while the value differs from the look's, and playing effects take it. */
    private void edited(Value value, UIElement reset) {
        CgVfxValues edited = values, original = defaults;
        if (edited == null || original == null) return;
        boolean changed = false;
        for (int c = 0; c < value.size(); c++) changed |= value.get(edited, c) != value.get(original, c);
        reset.setDisplayed(changed);
        boolean any = false;
        for (UIElement mark : marks) any |= mark.isDisplayed();
        resetAll.setDisplayed(any);
        pending.add(() -> {
            for (CgVfxEffect<?> effect : live) value.apply(effect, edited);
        });
    }

    private static float intensity(CgVfxValues values, Value value) {
        return Math.max(1f, Math.max(value.get(values, 0), Math.max(value.get(values, 1), value.get(values, 2))));
    }

    private static int swatch(CgVfxValues values, Value value) {
        float k = intensity(values, value);
        return channel(value.get(values, 3)) << 24 | channel(value.get(values, 0) / k) << 16
                | channel(value.get(values, 1) / k) << 8 | channel(value.get(values, 2) / k);
    }

    /** One value a row edits: a number, a colour, or one colour of a palette ({@code entry} 0 up, else -1). */
    private record Value(CgVfxParam param, int entry) {

        /** Every number and colour of {@code layout}, a palette's colours one each; a vector is listed, not edited. */
        static List<Value> all(CgVfxLayout layout) {
            List<Value> out = new ArrayList<>();
            for (CgVfxParam param : layout.params()) {
                if (param instanceof CgVfxParam.Palette palette) {
                    for (int e = 0; e < palette.count(); e++) out.add(new Value(palette, e));
                } else if (param instanceof CgVfxParam.Scalar || param instanceof CgVfxParam.Color) {
                    out.add(new Value(param, -1));
                }
            }
            return out;
        }

        int size() {
            return param instanceof CgVfxParam.Scalar ? 1 : 4;
        }

        /** Unique across the look's schemas: two of them may each have a {@code radius}. */
        String key() {
            return entry < 0 ? param.toString() : param + "." + entry;
        }

        String label() {
            return entry < 0 ? VfxLab.label(param.name()) : VfxLab.label(param.name()) + " " + (entry + 1);
        }

        float get(CgVfxValues values, int c) {
            if (param instanceof CgVfxParam.Scalar scalar) return values.get(scalar);
            if (param instanceof CgVfxParam.Color colour) return values.get(colour, c);
            return values.get((CgVfxParam.Palette) param, entry, c);
        }

        void set(CgVfxValues values, float r, float g, float b, float a) {
            if (param instanceof CgVfxParam.Scalar scalar) values.set(scalar, r);
            else if (param instanceof CgVfxParam.Color colour) values.set(colour, r, g, b, a);
            else values.set((CgVfxParam.Palette) param, entry, r, g, b, a);
        }

        /** Its value in {@code from} set on {@code to}. */
        void copy(CgVfxValues from, CgVfxValues to) {
            set(to, get(from, 0), size() > 1 ? get(from, 1) : 0f, size() > 1 ? get(from, 2) : 0f,
                    size() > 1 ? get(from, 3) : 0f);
        }

        /** Its value in {@code values} set on a playing {@code effect}. */
        void apply(CgVfxEffect<?> effect, CgVfxValues values) {
            if (param instanceof CgVfxParam.Scalar scalar) {
                effect.set(scalar, values.get(scalar));
            } else if (param instanceof CgVfxParam.Color colour) {
                effect.set(colour, values.get(colour, 0), values.get(colour, 1), values.get(colour, 2),
                        values.get(colour, 3));
            } else {
                CgVfxParam.Palette palette = (CgVfxParam.Palette) param;
                effect.set(palette, entry, values.get(palette, entry, 0), values.get(palette, entry, 1),
                        values.get(palette, entry, 2), values.get(palette, entry, 3));
            }
        }
    }

    private static int channel(float value) {
        return Math.round(Math.max(0f, Math.min(1f, value)) * 255f);
    }

    /** {@code blastSparkCore} as {@code Blast spark core}. */
    private static String label(String name) {
        StringBuilder out = new StringBuilder(name.length() + 4);
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i == 0) {
                out.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                out.append(' ').append(Character.toLowerCase(c));
            } else {
                out.append(c == '_' ? ' ' : c);
            }
        }
        return out.toString();
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    private static UIElement separator() {
        UIElement line = new UIElement();
        line.addClass("lab-separator");
        return line;
    }

    /** A toolbar button drawn as its icon alone, {@code kind} naming the icon in the sheet. */
    private static Button iconButton(String kind, String tooltip, Runnable action) {
        Button button = new Button();
        button.addClass("lab-icon");
        button.addClass(kind);
        Tooltip.attach(button, tooltip);
        button.attachListener(action);
        return button;
    }

    private static UIElement slack() {
        UIElement slack = new UIElement();
        slack.addClass("lab-slack");
        return slack;
    }

    /** A hairline across the lab: an element, since a one-edge border draws nothing here. */
    private static UIElement rule() {
        UIElement rule = new UIElement();
        rule.addClass("lab-rule");
        return rule;
    }

    private static UIElement statusSeparator() {
        UIElement line = new UIElement();
        line.addClass("lab-status-separator");
        return line;
    }
}
