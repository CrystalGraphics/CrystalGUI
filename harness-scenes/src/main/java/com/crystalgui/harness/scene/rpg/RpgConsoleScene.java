package com.crystalgui.harness.scene.rpg;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.joml.Vector2f;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.render.stage.CgDirectionalLights;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.viewport.CgUiViewport;

/**
 * RPG-Core's V menu, designed here before it goes to the mod: its frame and its Status page, on a sample character, with
 * CrystalGraphics' Goku standing in for the player. Written for 1920 x 1080 and scaled to fit any window.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=rpg-console"
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=rpg-console" -Dcrystalgui.rpg.shots=true   // one look's pictures, then exits
 * ... -Dcrystalgui.rpg.shots=true -Dcrystalgui.rpg.look=slash,scouter                              // two looks', in one run
 * ... -Dcrystalgui.rpg.shots=true -Dcrystalgui.rpg.look=all                                        // every look's
 * }</pre>
 *
 * <ul>
 *   <li>1 to 9 and 0 change its look. It opens in the latest, 0, or in {@code -Dcrystalgui.rpg.look=scouter}. Q and E change tab, dragging turns the fighter, and Ctrl+R reads its stylesheets again:
 *       {@code assets/harness/ui/styles/rpg/}.</li>
 *   <li>Its attributes are bought for real, so the points run out.</li>
 *   <li>{@code -Dcrystalgui.rpg.profile=true}, with {@code -Dcrystalgraphics.harness.profile.ring=<frames>} at least its
 *       frames: once the fighter stands there, waits 2 s for letters, shaders and the JIT, profiles 1.5 s into
 *       {@code profile-menu/} and exits. By time, so a slow machine's report covers the same moment as a fast one's.</li>
 *   <li>{@code -Dcrystalgui.rpg.clip=true} beside {@code shots} also saves the menu opening, a picture a frame, to make a
 *       clip from.</li>
 *   <li>{@code -Dcrystalgui.rpg.drag=true} turns the fighter for 3 s with the pointer, says how far, and exits.</li>
 *   <li>{@code -Dcrystalgui.rpg.name=<name>} names the fighter, to see a long one fit.</li>
 * </ul>
 */
public final class RpgConsoleScene extends UiDocumentScene {

    private static final float WIDTH = 1920f, HEIGHT = 1080f;
    private static final String LOOK = System.getProperty("crystalgui.rpg.look", "slash_horizon");
    /** The first is what the menu opens in; the rest are for {@code shots}. */
    private static final List<RpgMenu.Look> LOOKS = LOOK.equals("all") ? List.of(RpgMenu.Look.values())
            : Arrays.stream(LOOK.split(",")).map(name -> RpgMenu.Look.valueOf(name.trim().toUpperCase(Locale.ROOT))).toList();
    private static final boolean SHOTS = Boolean.getBoolean("crystalgui.rpg.shots");
    private static final boolean CLIP = Boolean.getBoolean("crystalgui.rpg.clip");
    private static final boolean PROFILE = Boolean.getBoolean("crystalgui.rpg.profile");
    private static final boolean DRAG = Boolean.getBoolean("crystalgui.rpg.drag");
    /** From the fighter standing there to the profile's first frame and its last. */
    private static final long PROFILE_FROM_NANOS = 2_000_000_000L, PROFILE_TO_NANOS = 3_500_000_000L;
    /**
     * Frames between two pictures: enough for the menu's longest transition, 320 ms, to end. Fewer under a long
     * {@code -Dcrystalgraphics.harness.fixedDelta}, which makes a quicker run of the same pictures.
     */
    private static final int SHOT_FRAMES = shotFrames(Float.parseFloat(System.getProperty("crystalgraphics.harness.fixedDelta", "0")));
    /** Before the first picture: the world's own is still loading. */
    private static final int REST_FRAMES = 44;
    private static final int OPENING_FRAMES = 50;
    private static final int LANDING_FRAMES = 8;

    private final SampleFighter character = new SampleFighter();
    private RpgMenu menu;
    private StandInFighter fighter;
    private CgDirectionalLights.Light light;
    private float scale = 1f;
    private int rested, shotLook, shotFrame;
    private long settledAt;
    private boolean profiling, dragging;
    private float least, most;

    @Override
    protected float scale() {
        return scale;
    }

    /** A picture is of its own frame: on a busy machine the document's own thread would be several behind. */
    @Override
    protected CgUiViewport.Threading threading() {
        return SHOTS ? CgUiViewport.Threading.INLINE : super.threading();
    }

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheetRegistry.of("harness:rpg/world"));
        styles.addStylesheet(StyleSheetRegistry.of("harness:rpg/menu"));
        styles.addStylesheet(StyleSheetRegistry.of("harness:rpg/status"));
        for (String look : List.of("room", "scouter", "hexagon", "slash")) styles.addStylesheet(StyleSheetRegistry.of("harness:rpg/" + look));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        menu = new RpgMenu(character);
        menu.look(LOOKS.get(0));
        UIElement root = new UIElement().addClass("minecraft").append(menu);
        root.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        return root;
    }

    @Override
    protected boolean key(CgSystemInput.Keyboard.Event event) {
        if (!event.pressed()) return false;
        int by = event.key() == CgKeyCodes.KEY_Q ? -1 : event.key() == CgKeyCodes.KEY_E ? 1 : 0;
        if (by != 0) menu.step(by);
        int look = event.key() - CgKeyCodes.KEY_1;
        boolean looks = look >= 0 && look < RpgMenu.Look.values().length;
        if (looks) menu.look(RpgMenu.Look.values()[look]);
        return by != 0 || looks;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        if (fighter == null) {
            fighter = new StandInFighter(menu.status().stage.view.scene());
            // Kakarot's cel shading is lit by this: from above, in front and to the side
            light = CgDirectionalLights.get().add(0).colour(1f, 0.95f, 0.88f, 6.8f).travel(-0.5f, -0.55f, -0.65f);
        }
        fighter.poll(frame.getDeltaTime());
        float fitted = Math.min(ctx.getScreenWidth() / WIDTH, ctx.getScreenHeight() / HEIGHT);
        if (fitted != scale && fitted > 0f) {
            scale = fitted;
            inDocument(() -> document().styles().setZoom(fitted, 1f));
        }
        if (SHOTS && fighter.settled() && rested++ >= REST_FRAMES) shoot(ctx);
        if (PROFILE && fighter.settled()) profile(ctx);
        if (DRAG && fighter.settled()) drag(ctx);
    }

    /** Presses the fighter, swings it one way and back three times over three seconds, and lets go. */
    private void drag(HarnessContext ctx) {
        long now = System.nanoTime();
        if (settledAt == 0L) settledAt = now;
        float t = (now - settledAt) / 3e9f;
        boolean first = !dragging, last = t >= 1f;
        dragging = true;
        inDocument(() -> {
            Box box = menu.status().stage.box();
            if (box == null) return;
            float swing = (float) Math.sin(Math.min(t, 1f) * Math.PI * 6.0) * 0.45f;
            Vector2f at = Transform2D.apply(box.localToWorld(), box.width() * (0.5f + swing), box.height() / 2f);
            pointer(at, CgMouseCodes.NONE, false);
            if (first) pointer(at, CgMouseCodes.LEFT_BUTTON, true);
            float yaw = (float) Math.toDegrees(menu.status().stage.view.camera().yaw().get());
            least = first ? yaw : Math.min(least, yaw);
            most = first ? yaw : Math.max(most, yaw);
            if (!last) return;
            pointer(at, CgMouseCodes.LEFT_BUTTON, false);
            System.out.println("[rpg-console] dragged from " + least + " to " + most + " degrees");
        });
        if (last) finish();
    }

    private void profile(HarnessContext ctx) {
        long now = System.nanoTime();
        if (settledAt == 0L) settledAt = now;
        if (!profiling && now - settledAt >= PROFILE_FROM_NANOS) {
            profiling = true;
            ctx.getRuntimeServices().profileBegin("menu");
        } else if (profiling && now - settledAt >= PROFILE_TO_NANOS) {
            ctx.getRuntimeServices().profileEnd();
            finish();
        }
    }

    private static int shotFrames(float delta) {
        return delta <= 0f ? 22 : 2 + (int) Math.ceil(0.36f / delta);
    }

    /** One look's pictures, a step of {@link #SHOT_FRAMES} each, then the next look's. */
    private void shoot(HarnessContext ctx) {
        int step = shotFrame / SHOT_FRAMES, at = shotFrame++ % SHOT_FRAMES;
        // Two rests first: he is left out until his shaders are built
        String[] names = {null, null, "status", "focused", "pointed-at", "bought", "short", "page", "unbuilt", null};
        String look = LOOKS.get(Math.min(shotLook, LOOKS.size() - 1)).name().toLowerCase(Locale.ROOT);
        if (shotLook == LOOKS.size()) {
            // The last picture is still on its way back from the GPU
            if (at == LANDING_FRAMES) finish();
            return;
        }
        if (step == names.length - 1 && !CLIP) {
            next();
            return;
        }
        if (step >= names.length) {
            open(ctx, look, shotFrame - names.length * SHOT_FRAMES);
            return;
        }
        StatusPage status = menu.status();
        if (at == 0) {
            inDocument(() -> {
                switch (step) {
                    // A later look's first: the page is back on the screen, so its button can be pressed
                    case 0 -> {
                        if (shotLook == 0) return;
                        point(status.amountButton(1), true);
                        pointer(new Vector2f(5f, 5f), CgMouseCodes.NONE, false);
                        document().focus().clear();
                    }
                    case 3 -> {
                        document().focus().requestFocus(status.raiseButton(1));
                        // As a key would leave it: the last look's presses hid the ring
                        status.raiseButton(1).setFocusVisible(true);
                    }
                    case 4 -> {
                        document().focus().clear();
                        point(status.raiseButton(4), false);
                    }
                    case 5 -> point(status.raiseButton(4), true);
                    case 6 -> point(status.amountButton(2), true);
                    case 7 -> point(menu.tab(RpgMenu.Tab.SKILLS), false);
                    case 8 -> menu.open(RpgMenu.Tab.SKILLS);
                    case 9 -> {
                        menu.open(RpgMenu.Tab.STATUS);
                        pointer(new Vector2f(5f, 5f), CgMouseCodes.NONE, false);
                        menu.addClass("closed");
                    }
                    default -> { }
                }
            });
        }
        if (at == SHOT_FRAMES - 2 && names[step] != null) ctx.getArtifactService().requestClipFrame(look + "-" + names[step]);
    }

    /** On to the next look, as the menu began. */
    private void next() {
        shotLook++;
        shotFrame = 0;
        if (shotLook == LOOKS.size()) return;
        inDocument(() -> {
            menu.open(RpgMenu.Tab.STATUS);
            character.reset();
            menu.look(LOOKS.get(shotLook));
        });
    }

    /** The menu opened, every frame of it. */
    private void open(HarnessContext ctx, String look, int frame) {
        if (frame == 1) inDocument(() -> menu.removeClass("closed"));
        if (frame <= OPENING_FRAMES) ctx.getArtifactService().requestClipFrame(String.format(Locale.ROOT, "%s-opening-%02d", look, frame));
        else next();
    }

    /** Moves the pointer to the middle of {@code element}, and presses it. On the document. */
    private void point(UIElement element, boolean press) {
        Box box = element.box();
        if (box == null) return;
        Vector2f at = Transform2D.apply(box.localToWorld(), box.width() / 2f, box.height() / 2f);
        pointer(at, CgMouseCodes.NONE, false);
        if (!press) return;
        pointer(at, CgMouseCodes.LEFT_BUTTON, true);
        pointer(at, CgMouseCodes.LEFT_BUTTON, false);
    }

    private void pointer(Vector2f at, int button, boolean down) {
        document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) at.x, (int) at.y, 0, 0, button, down, 0f, -1L));
    }

    @Override
    protected void disposed() {
        if (light != null) light.close();
        light = null;
    }
}
