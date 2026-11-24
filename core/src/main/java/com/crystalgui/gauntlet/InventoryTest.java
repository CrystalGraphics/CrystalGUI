package com.crystalgui.gauntlet;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;

import org.joml.Vector2f;

import com.crystalgraphics.gauntlet.CgGauntletCapture;
import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgInput;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * {@code crystalgui:inventory}: GS3's gate on a client. The player's inventory is filled, vanilla's inventory screen
 * and ours are photographed in turn and compared pixel for pixel over the panel, then vanilla's gestures are played on
 * ours and each is checked against what the server answers.
 *
 * <pre>{@code
 * -Dcrystalgraphics.gauntlet=crystalgui:inventory
 * // inventory.parity: true (0 of 58104 panel pixels differ)
 * // inventory.pickup: true (64 minecraft:cobblestone on the pointer)
 * }</pre>
 *
 * <ul>
 *   <li>It changes the world: the player is put in survival and its inventory replaced.</li>
 *   <li>The comparison leaves out what GS3 does not draw: the player's figure (GS4's {@code EntityView}) and the recipe
 *       book's button; and the texture's transparent corners, where the world shows through.</li>
 *   <li>Each capture is kept as {@code crystalgui-inventory-vanilla.png} and {@code crystalgui-inventory-ours.png},
 *       the differing pixels as {@code inventory-diff.png}.</li>
 * </ul>
 */
public final class InventoryTest extends CgGauntletController {

    public static final String ID = "crystalgui:inventory";

    private static final double SETTLE = 3, FILLED = 2, SHOWN = 1.5, ANSWER = 4, PACE = 0.4;
    /** Vanilla's panel, in GUI units. */
    private static final int PANEL_W = 176, PANEL_H = 166;
    /** Regions left out of the comparison, in GUI units from the panel's corner: x, y, width, height. */
    private static final int[][] MASKS = {
            {26, 8, 49, 70},      // the player's figure: GS4
            {103, 60, 22, 20},    // the recipe book's button, at (104, height / 2 - 22): not built
            {0, 0, 3, 3}, {PANEL_W - 3, 0, 3, 3}, {0, PANEL_H - 3, 3, 3}, {PANEL_W - 3, PANEL_H - 3, 3, 3},
    };
    private static final String[] FILL = new String[36];

    static {
        Arrays.fill(FILL, "");
        FILL[0] = "minecraft:cobblestone 64";
        FILL[1] = "minecraft:ender_pearl 16";
        FILL[2] = "minecraft:diamond_sword 1";
        // Nothing that moves with time (a clock's hand, a glint): two captures seconds apart must match
        FILL[3] = "minecraft:golden_apple 3";
        FILL[9] = "minecraft:oak_planks 10";
        FILL[35] = "minecraft:water_bucket 1";
    }

    private enum Phase { WORLD, FILL, VANILLA, VANILLA_SHOT, OURS, OURS_SHOT, GESTURES, DONE }

    /** One gesture: its steps on the screen's document, a frame each, then what the server must answer. */
    private record Gesture(String name, List<Consumer<UIDocument>> steps, Predicate<CgContainers.Menu> done,
                           String expect) {
    }

    private Phase phase = Phase.WORLD;
    private double clock, since;
    @Nullable
    private CgGauntletCapture.Shot vanilla, ours;
    private final Deque<Gesture> gestures = new ArrayDeque<>();
    private boolean pointerMoved;
    @Nullable
    private Gesture running;
    private String lastGesture = "none";
    /** The running gesture's next step, and the frames shown when the last one was sent. */
    private int step;
    private long stepShown;
    /** What the pointer was over when the running gesture's key went down; null for a gesture with none. */
    @Nullable
    private volatile String keyedOver;

    @Override
    protected int timeoutSeconds() {
        return 180;
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onEnd() {
        CgUiScreen.holdHostPointer(false);
        CgUiScreen.closeScreen(InventoryScreen.SCREEN);
    }

    // Render thread, which is the client's
    @Override
    protected void onTick(float seconds) {
        clock += seconds;
        if (!state().equals(CgGauntletState.IN_WORLD)) return;
        CgWorldStimulus stimulus = CgPlatform.get(CgWorldStimulus.SERVICE);
        switch (phase) {
            case WORLD -> {
                if (since == 0) {
                    stimulus.keepRunning();
                    since = clock;
                } else if (clock - since > SETTLE) {
                    if (!stimulus.survival() || !stimulus.inventory(FILL)) {
                        skip("inventory", "no single-player server to fill the inventory on");
                        next(Phase.DONE);
                        endTest();
                        return;
                    }
                    next(Phase.FILL);
                }
            }
            case FILL -> {
                if (clock - since < FILLED) return;
                CgScreens.openInventory();
                next(Phase.VANILLA);
            }
            case VANILLA -> {
                // Opening a screen frees the mouse, which centres it over a slot: moved off once the screen is up
                if (!pointerMoved) {
                    CgInput.movePointer(1, 1);
                    pointerMoved = true;
                }
                if (clock - since < SHOWN) return;
                vanilla = capture("vanilla");
                next(Phase.VANILLA_SHOT);
            }
            case VANILLA_SHOT -> {
                if (!vanilla.done()) return;
                CgScreens.closeFront();
                CgUiScreen.holdHostPointer(true);
                CgUiScreen.show(InventoryScreen.SCREEN);
                next(Phase.OURS);
            }
            case OURS -> {
                if (clock - since < SHOWN) return;
                CgUiScreen.runOnScreen(d -> move(d, 1, 1));
                ours = capture("ours");
                next(Phase.OURS_SHOT);
            }
            case OURS_SHOT -> {
                if (!ours.done()) return;
                compare("inventory.parity", ours, "inventory-diff.png");
                script();
                next(Phase.GESTURES);
            }
            case GESTURES -> gestures();
            case DONE -> { }
        }
    }

    private void next(Phase p) {
        phase = p;
        since = clock;
    }

    // ── Parity ─────────────────────────────────────────────────────────────────────────────────────

    /** {@code shot} against vanilla's over the panel, the differing pixels written to {@code diffName}. */
    private void compare(String check, CgGauntletCapture.Shot shot, String diffName) {
        if (!vanilla.written() || !shot.written()) {
            fail(check, "a capture was not written: " + vanilla.failure() + " " + shot.failure());
            return;
        }
        try {
            BufferedImage a = ImageIO.read(vanilla.file().toFile());
            BufferedImage b = ImageIO.read(shot.file().toFile());
            if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
                fail(check, "the captures differ in size");
                return;
            }
            int scale = Math.round(CgStageHost.frame(CgRenderStage.HUD).guiScale());
            // Minecraft's GUI size rounds up, and its panel's corner is an integer division of it
            int gw = (a.getWidth() + scale - 1) / scale, gh = (a.getHeight() + scale - 1) / scale;
            int left = (gw - PANEL_W) / 2 * scale, top = (gh - PANEL_H) / 2 * scale;
            BufferedImage diff = new BufferedImage(PANEL_W * scale, PANEL_H * scale, BufferedImage.TYPE_INT_ARGB);
            int compared = 0, differ = 0, minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = -1, maxY = -1;
            for (int y = 0; y < PANEL_H * scale; y++) {
                for (int x = 0; x < PANEL_W * scale; x++) {
                    if (masked(x / scale, y / scale)) continue;
                    compared++;
                    int pa = a.getRGB(left + x, top + y), pb = b.getRGB(left + x, top + y);
                    if ((pa & 0xFFFFFF) == (pb & 0xFFFFFF)) continue;
                    differ++;
                    diff.setRGB(x, y, 0xFFFF00FF);
                    minX = Math.min(minX, x / scale);
                    minY = Math.min(minY, y / scale);
                    maxX = Math.max(maxX, x / scale);
                    maxY = Math.max(maxY, y / scale);
                }
            }
            Path out = vanilla.file().resolveSibling(diffName);
            ImageIO.write(diff, "png", out.toFile());
            String where = differ == 0 ? "" : ", units " + minX + "," + minY + " to " + maxX + "," + maxY + " (" + out + ")";
            check(check, differ == 0, differ + " of " + compared + " panel pixels differ at scale " + scale + where);
        } catch (IOException e) {
            fail(check, "the captures could not be read: " + e);
        }
    }

    private static boolean masked(int ux, int uy) {
        for (int[] m : MASKS) if (ux >= m[0] && ux < m[0] + m[2] && uy >= m[1] && uy < m[1] + m[3]) return true;
        return false;
    }

    // ── Gestures ───────────────────────────────────────────────────────────────────────────────────

    /** GS6D's gestures, as a player plays them on vanilla's screen, menu indices: 36 the hotbar's first, 9 the main rows'. */
    private void script() {
        gestures.add(gesture("pickup", m -> m.carried().count() == 64 && m.slot(36).stack().isEmpty(),
                "64 cobblestone on the pointer", d -> click(d, 36, 0)));
        gestures.add(gesture("place", m -> m.carried().isEmpty() && m.slot(20).stack().count() == 64,
                "64 in slot 20", d -> click(d, 20, 0)));
        gestures.add(gesture("half", m -> m.carried().count() == 32 && m.slot(20).stack().count() == 32,
                "32 on the pointer, 32 left", d -> click(d, 20, 1)));
        // A slot joins a drag on motion over it, as vanilla's mouseDragged, the press's slot too: one step a frame,
        // since a frame's moves reach the document as one
        gestures.add(gesture("drag-split",
                m -> m.carried().isEmpty() && m.slot(21).stack().count() == 16 && m.slot(22).stack().count() == 16,
                "16 in each of slots 21 and 22",
                d -> move(d, 21),
                d -> press(d, 21, 0, true),
                d -> {
                    Vector2f from = centre(d, 21);
                    move(d, (int) from.x + 1, (int) from.y);
                },
                d -> move(d, 22),
                d -> press(d, 22, 0, false)));
        gestures.add(gesture("quickmove", m -> m.slot(21).stack().isEmpty() && m.slot(36).stack().count() == 16,
                "16 back in the hotbar's first", d -> {
                    key(d, CgKeyCodes.KEY_LSHIFT, true);
                    click(d, 21, 0);
                    key(d, CgKeyCodes.KEY_LSHIFT, false);
                }));
        gestures.add(gesture("number-key",
                m -> "minecraft:diamond_sword".equals(m.slot(22).stack().item()) && m.slot(38).stack().count() == 16,
                "slot 22 swapped with the hotbar's third", d -> move(d, 22), d -> keyOver(d, 22, CgKeyCodes.KEY_3)));
        gestures.add(gesture("drop", m -> m.slot(37).stack().count() == 15, "15 ender pearls left",
                d -> move(d, 37), d -> keyOver(d, 37, CgKeyCodes.KEY_Q)));
    }

    @SafeVarargs
    private static Gesture gesture(String name, Predicate<CgContainers.Menu> done, String expect,
                                   Consumer<UIDocument>... steps) {
        return new Gesture(name, List.of(steps), done, expect);
    }

    private void gestures() {
        if (running == null) {
            // A player's pace: past vanilla's 250 ms, two presses on one slot are a double click
            if (clock - since < PACE) return;
            running = gestures.poll();
            step = 0;
            keyedOver = null;
            if (running == null) {
                next(Phase.DONE);
                endTest();
                return;
            }
        }
        if (step < running.steps().size()) {
            // Each step a frame of its own: dispatched in one, shown by the next
            long shown = CgUiScreen.presentedFrames();
            if (step > 0 && shown < stepShown + 2) return;
            Gesture g = running;
            if (!CgUiScreen.runOnScreen(g.steps().get(step))) {
                // Closed, or another screen took its place: a host screen still up tells them apart
                fail("inventory." + g.name(), "our inventory screen is not up after " + lastGesture + "; "
                        + (CgScreens.anyOpen() ? "a host screen is up in its place" : "no host screen is up")
                        + ", the menu " + (CgContainers.menu() == null ? "none" : CgContainers.menu().type()));
                gestures.clear();
                running = null;
                return;
            }
            stepShown = shown;
            step++;
            since = clock;
            return;
        }
        CgContainers.Menu menu = CgContainers.menu();
        if (menu != null && menu.isPlayerInventory() && running.done().test(menu)) {
            check("inventory." + running.name(), true, running.expect());
            lastGesture = running.name();
            running = null;
            since = clock;
        } else if (clock - since > ANSWER) {
            check("inventory." + running.name(), false, "expected " + running.expect() + "; the menu shows "
                    + (menu == null ? "none" : describe(menu)) + (keyedOver == null ? "" : "; the key came " + keyedOver));
            gestures.clear();
            running = null;
        }
    }

    private static String describe(CgContainers.Menu m) {
        StringBuilder s = new StringBuilder("carried ").append(m.carried());
        for (CgContainers.Slot slot : m.slots()) {
            if (!slot.stack().isEmpty()) s.append("; ").append(slot.index()).append(": ").append(slot.stack());
        }
        return s.toString();
    }

    // ── Input, as the host would send it, on the screen's document ────────────────────────────────

    private static void click(UIDocument d, int slot, int button) {
        press(d, slot, button, true);
        press(d, slot, button, false);
    }

    private static void press(UIDocument d, int slot, int button, boolean down) {
        Vector2f at = centre(d, slot);
        d.input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) at.x, (int) at.y, 0, 0, button, down, 0f,
                System.currentTimeMillis()));
    }

    private static void move(UIDocument d, int slot) {
        Vector2f at = centre(d, slot);
        move(d, (int) at.x, (int) at.y);
    }

    private static void move(UIDocument d, int x, int y) {
        d.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, -1));
    }

    // A key over a slot, noting what the pointer was over: a key that did nothing tells a missed hover from a missed key
    private void keyOver(UIDocument d, int slot, int key) {
        UIElement e = d.getElementById(InventoryScreen.slotId(slot));
        keyedOver = "hovering " + d.input().hoverTarget() + ", slot " + slot + (e != null && e.isHovered() ? "" : " not") + " hovered";
        tap(d, key);
    }

    private static void tap(UIDocument d, int key) {
        key(d, key, true);
        key(d, key, false);
    }

    private static void key(UIDocument d, int key, boolean down) {
        d.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, key, down, false, System.currentTimeMillis()));
    }

    // A slot's centre in the surface's pixels
    private static Vector2f centre(UIDocument d, int slot) {
        UIElement e = d.getElementById(InventoryScreen.slotId(slot));
        Box box = e == null ? null : e.box();
        if (box == null) return new Vector2f();
        return Transform2D.apply(box.localToWorld(), box.width() / 2f, box.height() / 2f);
    }
}
