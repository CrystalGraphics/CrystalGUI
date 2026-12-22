package com.crystalgui.harness.scene.rpg;

import java.util.Locale;

import org.joml.Vector2f;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.render.stage.CgDirectionalLights;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

/**
 * RPG-Core's V menu, designed here before it goes to the mod: its frame and its Status page, on a sample character, with
 * CrystalGraphics' Goku standing in for the player. Written for 1920 x 1080 and scaled to fit any window.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=rpg-console"
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=rpg-console" -Dcrystalgui.rpg.shots=true   // one look's pictures, then exits
 * }</pre>
 *
 * <ul>
 *   <li>1, 2 and 3 change its look, and {@code -Dcrystalgui.rpg.look=scouter} opens it in one. Q and E change tab, dragging turns the fighter, and Ctrl+R reads its stylesheets again:
 *       {@code assets/harness/ui/styles/rpg/}.</li>
 *   <li>Its attributes are bought for real, so the points run out.</li>
 *   <li>{@code -Dcrystalgui.rpg.profile=true}, with {@code -Dcrystalgraphics.harness.profile.ring=<frames>} at least its
 *       frames: once the fighter stands there, waits 2 s for letters, shaders and the JIT, profiles 1.5 s into
 *       {@code profile-menu/} and exits. By time, so a slow machine's report covers the same moment as a fast one's.</li>
 *   <li>{@code -Dcrystalgui.rpg.drag=true} turns the fighter for 3 s with the pointer, says how far, and exits.</li>
 *   <li>{@code -Dcrystalgui.rpg.name=<name>} names the fighter, to see a long one fit.</li>
 * </ul>
 */
public final class RpgConsoleScene extends UiDocumentScene {

    private static final float WIDTH = 1920f, HEIGHT = 1080f;
    private static final String LOOK = System.getProperty("crystalgui.rpg.look", "room");
    private static final boolean SHOTS = Boolean.getBoolean("crystalgui.rpg.shots");
    private static final boolean PROFILE = Boolean.getBoolean("crystalgui.rpg.profile");
    private static final boolean DRAG = Boolean.getBoolean("crystalgui.rpg.drag");
    /** From the fighter standing there to the profile's first frame and its last. */
    private static final long PROFILE_FROM_NANOS = 2_000_000_000L, PROFILE_TO_NANOS = 3_500_000_000L;
    /** Frames between two pictures: enough for a transition to end. */
    private static final int SHOT_FRAMES = 22;

    private RpgMenu menu;
    private StandInFighter fighter;
    private CgDirectionalLights.Light light;
    private float scale = 1f;
    private int shotFrame;
    private long settledAt;
    private boolean profiling, dragging;
    private float least, most;

    @Override
    protected float scale() {
        return scale;
    }

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheetRegistry.of("harness:rpg/menu"));
        styles.addStylesheet(StyleSheetRegistry.of("harness:rpg/status"));
        for (RpgMenu.Look look : RpgMenu.Look.values()) styles.addStylesheet(StyleSheetRegistry.of("harness:rpg/" + look.id()));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        menu = new RpgMenu(new SampleFighter());
        menu.look(RpgMenu.Look.valueOf(LOOK.toUpperCase(Locale.ROOT)));
        return menu;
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
        fighter.poll();
        float fitted = Math.min(ctx.getScreenWidth() / WIDTH, ctx.getScreenHeight() / HEIGHT);
        if (fitted != scale && fitted > 0f) {
            scale = fitted;
            inDocument(() -> document().styles().setZoom(fitted, 1f));
        }
        if (SHOTS && fighter.settled()) shoot(ctx);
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

    private void shoot(HarnessContext ctx) {
        int step = shotFrame / SHOT_FRAMES, at = shotFrame++ % SHOT_FRAMES;
        // Two rests first: the scouter's picture of the world is still loading
        String[] names = {null, null, "status", "focused", "pointed-at", "bought", "short", "unbuilt"};
        if (step >= names.length) {
            finish();
            return;
        }
        StatusPage status = menu.status();
        if (at == 0) {
            inDocument(() -> {
                switch (step) {
                    // Before any press: a press hides the focus ring
                    case 3 -> document().focus().requestFocus(status.raiseButton(1));
                    case 4 -> {
                        document().focus().requestFocus(null);
                        point(status.raiseButton(4), false);
                    }
                    case 5 -> point(status.raiseButton(4), true);
                    case 6 -> point(status.amountButton(2), true);
                    case 7 -> menu.open(RpgMenu.Tab.SKILLS);
                    default -> { }
                }
            });
        }
        if (at == SHOT_FRAMES - 2 && names[step] != null) ctx.getArtifactService().requestCapture(LOOK + "-" + names[step]);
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
