package com.crystalgui.gauntlet;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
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
 * {@code crystalgui:inventory}: GS3-GS5's gate on a client. The player's inventory is filled, vanilla's inventory
 * screen and ours are photographed in turn and compared pixel for pixel over the panel, ours on its first frame too;
 * vanilla's gestures are played on ours and each checked against what the server answers; then each screen's frame
 * cost is compared, filled and with every slot glinting.
 *
 * <pre>{@code
 * -Dcrystalgraphics.gauntlet=crystalgui:inventory
 * // inventory.parity: true (0 of 227790 panel pixels differ at scale 3)
 * // inventory.first-frame: true (0 of 227790 panel pixels differ at scale 3)
 * // inventory.pickup: true (64 cobblestone on the pointer)
 * // inventory.glint-frames: true (36 glinting slots: vanilla median 4.12 ms, ours 4.09 (...))
 * }</pre>
 *
 * <ul>
 *   <li>It changes the world: the player is put in survival and its inventory replaced.</li>
 *   <li>Neither screen moves the pointer (that would move the player's own): both read the same one, where opening a
 *       screen centres it, so the pointer's wash is compared and both figures look the same way.</li>
 *   <li>The comparison leaves out the recipe book's button, not built, and the texture's transparent corners, where the
 *       world shows through. The player's figure sways with time: {@code inventory.player} compares its silhouette.</li>
 *   <li>Costs are medians of steady frames over four rounds, vanilla's, ours, ours, vanilla's: one round each drifts
 *       with the client more than the screens differ.</li>
 *   <li>Each capture is kept as {@code crystalgui-inventory-vanilla.png} and {@code crystalgui-inventory-ours.png},
 *       the differing pixels as {@code inventory-diff.png}.</li>
 * </ul>
 */
public final class InventoryTest extends CgGauntletController {

    public static final String ID = "crystalgui:inventory";

    private static final double SETTLE = 3, FILLED = 2, SHOWN = 1.5, ANSWER = 4, PACE = 0.4, OPENING = 0.25;
    /** The median frame time ours may exceed vanilla's by. */
    private static final float FRAME_SLACK_MS = 0.5f;
    /** Vanilla's panel, in GUI units. */
    private static final int PANEL_W = 176, PANEL_H = 166;
    /** Regions left out of the comparison, in GUI units from the panel's corner: x, y, width, height. */
    /** The player's box: its figure sways with time, so it is checked by its silhouette ({@link #player}). */
    private static final int[] PLAYER = {26, 8, 49, 70};
    /**
     * Units a hand moves with the idle sway between two photographs: vanilla's bobModelPart swings each arm out by
     * 0.05 + 0.05 cos(age 0.09) radians, up to 0.1 over 3.5 seconds, about 1.2 units at the hand.
     */
    private static final int ARM_SWAY = 2;
    private static final int[][] MASKS = {
            PLAYER,
            {103, 60, 22, 20},    // the recipe book's button, at (104, height / 2 - 22): not built
            {0, 0, 3, 3}, {PANEL_W - 3, 0, 3, 3}, {0, PANEL_H - 3, 3, 3}, {PANEL_W - 3, PANEL_H - 3, 3, 3},
    };
    private static final String[] FILL = new String[36];
    /** Every slot glinting: items that always shine, on every version. */
    private static final String[] GLINT = new String[36];
    /** A cost's rounds, true for vanilla's screen: ABBA, so a client's drift falls on both sides alike. */
    private static final boolean[] ROUNDS = {true, false, false, true};

    static {
        Arrays.fill(FILL, "");
        FILL[0] = "minecraft:cobblestone 64";
        FILL[1] = "minecraft:ender_pearl 16";
        FILL[2] = "minecraft:diamond_sword 1";
        // Nothing that moves with time (a clock's hand, a glint): two captures seconds apart must match
        FILL[3] = "minecraft:golden_apple 3";
        FILL[9] = "minecraft:oak_planks 10";
        FILL[35] = "minecraft:water_bucket 1";
        for (int i = 0; i < GLINT.length; i++) {
            GLINT[i] = i % 2 == 0 ? "minecraft:enchanted_golden_apple 1" : "minecraft:experience_bottle 1";
        }
    }

    private enum Phase { WORLD, FILL, VANILLA, VANILLA_SHOT, OURS, OURS_SHOT, GESTURES, COST, REFILL, DONE }

    /** One gesture: its steps on the screen's document, a frame each, then what the server must answer. */
    private record Gesture(String name, List<Consumer<UIDocument>> steps, Predicate<CgContainers.Menu> done,
                           String expect) {
    }

    private Phase phase = Phase.WORLD;
    private double clock, since;
    @Nullable
    private CgGauntletCapture.Shot vanilla, ours, first;
    private final Deque<Gesture> gestures = new ArrayDeque<>();
    /** Each screen's frames while it shows, in milliseconds: the first is the frame it opened in. */
    private final List<Float> vanillaFrames = new ArrayList<>(), oursFrames = new ArrayList<>();
    /** A cost's steady frames, pooled per screen; the round showing; whether the inventory glints. */
    private final List<Float> vanillaCost = new ArrayList<>(), oursCost = new ArrayList<>();
    private int round = -1;
    private boolean glinting;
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
                vanillaFrames.add(seconds * 1000f);
                if (clock - since < SHOWN) return;
                vanilla = capture("vanilla");
                pointer("vanilla");
                next(Phase.VANILLA_SHOT);
            }
            case VANILLA_SHOT -> {
                if (!vanilla.done()) return;
                CgScreens.closeFront();
                CgUiScreen.show(InventoryScreen.SCREEN);
                next(Phase.OURS);
            }
            case OURS -> {
                oursFrames.add(seconds * 1000f);
                // Its first frame on screen, photographed: a slot blank there is a blank first frame
                if (first == null && CgUiScreen.presentedFrames() > 0) first = capture("ours-first");
                if (clock - since < SHOWN) return;
                ours = capture("ours");
                pointer("ours");
                next(Phase.OURS_SHOT);
            }
            case OURS_SHOT -> {
                if (!ours.done() || (first != null && !first.done())) return;
                compare("inventory.parity", ours, "inventory-diff.png");
                player();
                if (first == null) fail("inventory.first-frame", "our screen never showed a frame");
                else compare("inventory.first-frame", first, "inventory-first-diff.png");
                // The gestures drive the pointer: the real one held back from here
                CgUiScreen.holdHostPointer(true);
                script();
                next(Phase.GESTURES);
            }
            case GESTURES -> gestures();
            case REFILL -> {
                if (clock - since >= FILLED) nextRound();
            }
            case COST -> {
                // The open's frames are the first frame's question, not this one's
                if (clock - since > OPENING) (ROUNDS[round] ? vanillaCost : oursCost).add(seconds * 1000f);
                if (clock - since >= SHOWN) nextRound();
            }
            case DONE -> { }
        }
    }

    private void next(Phase p) {
        phase = p;
        since = clock;
    }

    // ── Cost (GS5) ─────────────────────────────────────────────────────────────────────────────────

    // The next round's screen, closing the last's; after a cost's last round its verdict, then the glinting cost
    private void nextRound() {
        if (round >= 0 && phase == Phase.COST) {
            if (ROUNDS[round]) CgScreens.closeFront();
            else CgUiScreen.closeScreen(InventoryScreen.SCREEN);
        }
        if (++round == ROUNDS.length) {
            cost(glinting ? "inventory.glint-frames" : "inventory.frames");
            vanillaCost.clear();
            oursCost.clear();
            round = -1;
            if (glinting || !CgPlatform.get(CgWorldStimulus.SERVICE).inventory(GLINT)) {
                if (!glinting) skip("inventory.glint-frames", "the inventory could not be filled again");
                next(Phase.DONE);
                endTest();
                return;
            }
            glinting = true;
            next(Phase.REFILL);
            return;
        }
        if (ROUNDS[round]) CgScreens.openInventory();
        else CgUiScreen.show(InventoryScreen.SCREEN);
        next(Phase.COST);
    }

    /**
     * Ours costs no more than vanilla's: the steady frames' medians of two rounds each, ABBA, within
     * {@link #FRAME_SLACK_MS}; for {@code inventory.frames} with each screen's first frame from the photographed round.
     */
    private void cost(String name) {
        if (vanillaCost.size() < 10 || oursCost.size() < 10) {
            skip(name, "too few frames measured");
            return;
        }
        float v = middle(vanillaCost), o = middle(oursCost);
        String opened = glinting || vanillaFrames.size() < 2 || oursFrames.size() < 2 ? ""
                : String.format(Locale.ROOT, "; each first frame, vanilla %.2f ms, ours %.2f", vanillaFrames.get(1),
                oursFrames.get(1));
        check(name, o <= v + FRAME_SLACK_MS, String.format(Locale.ROOT,
                "%s: vanilla median %.2f ms, ours %.2f (%d and %d frames, two rounds each, ABBA)%s",
                glinting ? "36 glinting slots" : "the filled inventory", v, o, vanillaCost.size(), oursCost.size(),
                opened));
    }

    private static float middle(List<Float> frames) {
        List<Float> sorted = new ArrayList<>(frames);
        Collections.sort(sorted);
        return sorted.get(sorted.size() / 2);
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

    /**
     * The player stands and looks as vanilla's does: both read the same pointer, so their silhouettes agree, top and
     * bottom to a device pixel (its size and place), left and right to {@link #ARM_SWAY} (its arms sway with time), and
     * over 97 % of the box. Colour is not compared: a swaying arm turns its faces to the light.
     */
    private void player() {
        try {
            BufferedImage a = ImageIO.read(vanilla.file().toFile()), b = ImageIO.read(ours.file().toFile());
            int scale = Math.round(CgStageHost.frame(CgRenderStage.HUD).guiScale());
            int gw = (a.getWidth() + scale - 1) / scale, gh = (a.getHeight() + scale - 1) / scale;
            int x0 = ((gw - PANEL_W) / 2 + PLAYER[0]) * scale, y0 = ((gh - PANEL_H) / 2 + PLAYER[1]) * scale;
            int w = PLAYER[2] * scale, h = PLAYER[3] * scale;
            int[] ea = extent(a, x0, y0, w, h), eb = extent(b, x0, y0, w, h);
            int disagree = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (((a.getRGB(x0 + x, y0 + y) & 0xFFFFFF) != 0) != ((b.getRGB(x0 + x, y0 + y) & 0xFFFFFF) != 0)) disagree++;
                }
            }
            boolean ok = ea[1] >= 0 && Math.abs(ea[1] - eb[1]) <= 1 && Math.abs(ea[3] - eb[3]) <= 1
                    && Math.abs(ea[0] - eb[0]) <= ARM_SWAY * scale && Math.abs(ea[2] - eb[2]) <= ARM_SWAY * scale
                    && disagree * 100 < w * h * 3;
            check("inventory.player", ok, String.format(Locale.ROOT,
                    "vanilla's figure %d,%d to %d,%d, ours %d,%d to %d,%d (device pixels in the box); silhouettes disagree on %.1f %%",
                    ea[0], ea[1], ea[2], ea[3], eb[0], eb[1], eb[2], eb[3], 100f * disagree / (w * h)));
        } catch (IOException e) {
            fail("inventory.player", "the captures could not be read: " + e);
        }
    }

    // The figure's extent in the box, left, top, right, bottom: what is not the box's black; -1s for none
    private static int[] extent(BufferedImage im, int x0, int y0, int w, int h) {
        int[] e = {-1, -1, -1, -1};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((im.getRGB(x0 + x, y0 + y) & 0xFFFFFF) == 0) continue;
                e[0] = e[0] < 0 ? x : Math.min(e[0], x);
                e[1] = e[1] < 0 ? y : e[1];
                e[2] = Math.max(e[2], x);
                e[3] = y;
            }
        }
        return e;
    }

    // Where the game's pointer was at a photograph, in window pixels: two screens' hovers differ only if it moved
    private void pointer(String who) {
        float[] at = new float[2];
        if (CgInput.pointerPosition(at)) info("inventory.pointer-" + who, String.format(Locale.ROOT, "%.2f, %.2f", at[0], at[1]));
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
                CgUiScreen.holdHostPointer(false);
                CgUiScreen.closeScreen(InventoryScreen.SCREEN);
                nextRound();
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
