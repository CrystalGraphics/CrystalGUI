package com.crystalgui.gauntlet;

import static com.crystalgui.gauntlet.SlotGestures.centre;
import static com.crystalgui.gauntlet.SlotGestures.click;
import static com.crystalgui.gauntlet.SlotGestures.key;
import static com.crystalgui.gauntlet.SlotGestures.move;
import static com.crystalgui.gauntlet.SlotGestures.press;

import java.io.IOException;
import java.util.Arrays;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.gauntlet.CgGauntletCapture;
import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.platform.world.CgEntityQuery;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.world.CgEntityQueries;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.widget.game.ContainerScreenKind;

/**
 * {@code crystalgui:container-screens}: GS8A's gate on a client. A chest and a furnace the server opens, shown by our
 * screens in the host's container screen class: the chest photographed against vanilla's and compared pixel for pixel,
 * its frame cost against vanilla's (ABBA); the furnace built in the UI Builder, played as vanilla's.
 *
 * <pre>{@code
 * -Dcrystalgraphics.gauntlet=crystalgui:container-screens
 * // containers.chest-parity: true (0 of ... panel pixels differ at scale 3)
 * // containers.furnace.quickmove: true (8 iron ore in the input)
 * }</pre>
 *
 * <ul>
 *   <li>It changes the world: the player is put in survival, its inventory replaced, and a chest and a furnace set two
 *       blocks beside it.</li>
 *   <li>Our screens replace the game's for the run only: each is restored when the run ends.</li>
 *   <li>Its cost is what ships: run it with {@code -Dcrystalgraphics.pictures.check=off}, as production runs. A dev
 *       run's leak check reads GL state back at every picture batch, which vanilla never pays.</li>
 * </ul>
 */
public final class ContainerScreensTest extends CgGauntletController {

    public static final String ID = "crystalgui:container-screens";

    private static final double SETTLE = 3, FILLED = 2, SHOWN = 1.5, OPENING = 0.25;
    private static final float FRAME_SLACK_MS = 0.5f;
    private static final String CHEST_MENU = "minecraft:generic_9x3", FURNACE_MENU = "minecraft:furnace";
    /** The chest's panel: ContainerScreen's image, 114 + 3 rows of 18. */
    private static final int PANEL_W = 176, PANEL_H = 168;
    /** What generic_54's two parts cover, 71 + 96: the world shows through the image's last row. */
    private static final int DRAWN_H = 167;
    /** The texture's transparent corners, where the world shows through. */
    private static final int[][] MASKS = {
            {0, 0, 3, 3}, {PANEL_W - 3, 0, 3, 3}, {0, DRAWN_H - 3, 3, 3}, {PANEL_W - 3, DRAWN_H - 3, 3, 3},
            {0, DRAWN_H, PANEL_W, PANEL_H - DRAWN_H},
    };
    private static final String[] FILL = new String[36];

    static {
        Arrays.fill(FILL, "");
        FILL[0] = "minecraft:iron_ore 8";
        FILL[1] = "minecraft:cobblestone 64";
    }

    private enum Phase { WORLD, FILLED, VANILLA, VANILLA_SHOT, OURS, OURS_SHOT, COST, FURNACE, GESTURES, DONE }

    private final ContainerScreenKind chest = ContainerScreenKind.of("crystalgui:test-chest", CHEST_MENU, "crystalgui:screens/chest");
    private final ContainerScreenKind furnace = ContainerScreenKind.of("crystalgui:test-furnace", FURNACE_MENU, "crystalgui:screens/furnace");
    private final FrameCost cost = new FrameCost();
    private final GestureScript gestures = new GestureScript("containers.furnace.",
            m -> FURNACE_MENU.equals(m.type()), this::check);

    private Phase phase = Phase.WORLD;
    private double clock, since;
    private int bx, by, bz, round = -1;
    /** Our document's presented frames over our rounds, and the client frames they spanned. */
    private long oursPresented, oursFrames, roundPresented;
    @Nullable
    private CgGauntletCapture.Shot vanilla, ours;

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
        chest.restoreGameScreen();
        furnace.restoreGameScreen();
        CgUiScreen.holdHostPointer(false);
        CgScreens.closeFront();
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
                    return;
                }
                if (clock - since < SETTLE || !placeContainers(stimulus)) return;
                next(Phase.FILLED);
            }
            case FILLED -> {
                if (clock - since < FILLED) return;
                open(chestAt());
                next(Phase.VANILLA);
            }
            case VANILLA -> {
                if (clock - since < SHOWN) return;
                vanilla = capture("chest-vanilla");
                next(Phase.VANILLA_SHOT);
            }
            case VANILLA_SHOT -> {
                if (!vanilla.done()) return;
                CgScreens.closeFront();
                chest.replaceGameScreen();
                open(chestAt());
                next(Phase.OURS);
            }
            case OURS -> {
                if (clock - since < SHOWN) return;
                ours = capture("chest-ours");
                next(Phase.OURS_SHOT);
            }
            case OURS_SHOT -> {
                if (!ours.done()) return;
                parity();
                CgScreens.closeFront();
                nextRound();
            }
            case COST -> {
                // The open's frames are the first frame's question, not this one's
                if (clock - since > OPENING) {
                    cost.add(FrameCost.ROUNDS[round], seconds * 1000f);
                    if (!FrameCost.ROUNDS[round]) {
                        if (roundPresented < 0) roundPresented = CgUiScreen.presentedFrames();
                        oursFrames++;
                    }
                }
                if (clock - since >= FrameCost.ROUND_SECONDS) nextRound();
            }
            case FURNACE -> {
                if (clock - since < SHOWN) return;
                CgContainers.Menu menu = CgContainers.menu();
                if (menu == null || !FURNACE_MENU.equals(menu.type())) {
                    fail("containers.furnace", "our furnace screen did not open over the furnace: the menu "
                            + (menu == null ? "none" : menu.type()));
                    finish();
                    return;
                }
                CgUiScreen.holdHostPointer(true);
                script();
                next(Phase.GESTURES);
            }
            case GESTURES -> {
                if (gestures.tick(clock)) finish();
            }
            case DONE -> { }
        }
    }

    private void next(Phase p) {
        phase = p;
        since = clock;
    }

    private void finish() {
        next(Phase.DONE);
        endTest();
    }

    // The player in survival with its inventory filled, an empty chest and furnace two blocks beside it
    private boolean placeContainers(CgWorldStimulus stimulus) {
        CgEntityQuery entities = CgEntityQueries.client();
        int me = entities.localPlayer();
        double[] pose = new double[CgEntityQuery.POSE_LENGTH];
        if (me < 0 || !entities.pose(me, 1f, pose)) return false;
        bx = (int) Math.floor(pose[CgEntityQuery.X]);
        by = (int) Math.floor(pose[CgEntityQuery.Y]);
        bz = (int) Math.floor(pose[CgEntityQuery.Z]);
        if (!stimulus.survival() || !stimulus.inventory(FILL) || !stimulus.container(bx + 2, by, bz, "chest")
                || !stimulus.container(bx + 2, by, bz + 2, "furnace")) {
            skip("containers", "no single-player server to set the containers on");
            finish();
            return false;
        }
        return true;
    }

    private int[] chestAt() {
        return new int[] {bx + 2, by, bz};
    }

    private void open(int[] at) {
        CgPlatform.get(CgWorldStimulus.SERVICE).use(at[0], at[1], at[2]);
    }

    // ── The chest: parity and cost ─────────────────────────────────────────────────────────────────

    private void parity() {
        if (!vanilla.written() || !ours.written()) {
            fail("containers.chest-parity", "a capture was not written: " + vanilla.failure() + " " + ours.failure());
            return;
        }
        try {
            int scale = Math.round(CgStageHost.frame(CgRenderStage.HUD).guiScale());
            PanelParity.Result r = PanelParity.compare(vanilla.file(), ours.file(), PANEL_W, PANEL_H, scale, MASKS,
                    vanilla.file().resolveSibling("chest-diff.png"));
            check("containers.chest-parity", r.same(), r.detail());
        } catch (IOException e) {
            fail("containers.chest-parity", "the captures could not be read: " + e);
        }
    }

    // The next ABBA round's chest, ours or vanilla's, closing the last; after the last, the verdict and the furnace
    private void nextRound() {
        if (round >= 0 && !FrameCost.ROUNDS[round] && roundPresented >= 0) {
            oursPresented += CgUiScreen.presentedFrames() - roundPresented;
        }
        roundPresented = -1;
        if (round >= 0) CgScreens.closeFront();
        if (++round == FrameCost.ROUNDS.length) {
            if (cost.measured()) check("containers.chest-frames", cost.within(FRAME_SLACK_MS), cost.describe("the chest"));
            else skip("containers.chest-frames", "too few frames measured");
            info("containers.chest-presented", oursPresented + " document frames presented over " + oursFrames
                    + " client frames of our chest");
            chest.restoreGameScreen();
            furnace.replaceGameScreen();
            open(new int[] {bx + 2, by, bz + 2});
            next(Phase.FURNACE);
            return;
        }
        // A trace splits at the first of ours (-Dcrystalgraphics.trace.splitAt=containers:ours): vanilla's round against it
        CgTrace.marker(UiTrace.FLOW, FrameCost.ROUNDS[round] ? "containers:vanilla" : "containers:ours");
        if (FrameCost.ROUNDS[round]) chest.restoreGameScreen();
        else chest.replaceGameScreen();
        open(chestAt());
        next(Phase.COST);
    }

    // ── The furnace: vanilla's gestures on our screen ──────────────────────────────────────────────

    // FurnaceMenu's slots: 0 input, 1 fuel, 2 result, 3-29 the player's, 30-38 the hotbar. The furnace holds the
    // stimulus's 8 cobblestone in its input, which is no fuel and no smeltable a shift-click can join.
    private void script() {
        gestures.add("take-out", m -> m.slot(0).stack().isEmpty() && m.slot(3).stack().count() == 8,
                "the input's 8 cobblestone in the player's first slot", d -> {
                    key(d, CgKeyCodes.KEY_LSHIFT, true);
                    click(d, 0, 0);
                    key(d, CgKeyCodes.KEY_LSHIFT, false);
                });
        gestures.add("quickmove", m -> "minecraft:iron_ore".equals(m.slot(0).stack().item()) && m.slot(0).stack().count() == 8,
                "8 iron ore in the input", d -> {
                    key(d, CgKeyCodes.KEY_LSHIFT, true);
                    click(d, 30, 0);
                    key(d, CgKeyCodes.KEY_LSHIFT, false);
                });
        gestures.add("pickup", m -> m.carried().count() == 8 && m.slot(3).stack().isEmpty(),
                "8 cobblestone on the pointer", d -> click(d, 3, 0));
        // A slot joins a drag on motion over it, as vanilla's mouseDragged: one step a frame
        gestures.add("drag-split",
                m -> m.carried().isEmpty() && m.slot(4).stack().count() == 4 && m.slot(5).stack().count() == 4,
                "4 in each of slots 4 and 5",
                d -> move(d, 4),
                d -> press(d, 4, 0, true),
                d -> {
                    Vector2f from = centre(d, 4);
                    move(d, (int) from.x + 1, (int) from.y);
                },
                d -> move(d, 5),
                d -> press(d, 5, 0, false));
        gestures.add("number-key", m -> m.slot(4).stack().isEmpty() && m.slot(32).stack().count() == 4,
                "slot 4 swapped with the hotbar's third", d -> move(d, 4), d -> gestures.keyOver(d, 4, CgKeyCodes.KEY_3));
    }
}
