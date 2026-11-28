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
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.platform.world.CgEntityQuery;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.world.CgEntityQueries;
import com.crystalgraphics.world.CgWorldQueries;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.example.container.ContainerExamples;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.LabelView;

/**
 * {@code crystalgui:author-containers}: The single-player gate for author containers. Containers a mod builds with {@code ContainerType}
 * (the examples, {@link ContainerExamples}), opened by the server through the example command: the 54-slot vault from
 * the defaults against vanilla's double chest, pixel for pixel and frame for frame; the grinder played as a vanilla
 * menu, its refused input and its output that takes nothing.
 *
 * <pre>{@code
 * -Dcrystalgraphics.gauntlet=crystalgui:author-containers -Dcrystalgraphics.pictures.check=off
 * // authored.vault-parity: true (0 of ... panel pixels differ at scale 3)
 * // authored.quickmove: true (8 iron ore in the input)
 * // authored.page: true (the next command moved the slots to page 2)
 * }</pre>
 *
 * <ul>
 *   <li>It changes the world: the player in survival, its inventory replaced, a double chest beside it, broken when
 *       the run ends.</li>
 *   <li>The examples register only when this test plays ({@code CgUiCommonLifecycle}).</li>
 * </ul>
 */
public final class AuthorContainersTest extends CgGauntletController {

    public static final String ID = "crystalgui:author-containers";

    private static final double SETTLE = 3, FILLED = 2, SHOWN = 1.5, OPENING = 0.25, OPEN_WAIT = 15;
    /** Frames our screen presents before it is photographed. */
    private static final int PRESENTED = 3;
    private static final float FRAME_SLACK_MS = 0.5f;
    private static final String CHEST_MENU = "minecraft:generic_9x6", GRINDER = "crystalgui:example_grinder",
            ARCHIVE = "crystalgui:example_archive";
    /** ContainerScreen's six-row image: 114 + 6 rows of 18; what generic_54's two parts cover, 125 + 96. */
    private static final int PANEL_W = 176, PANEL_H = 222, DRAWN_H = 221;
    private static final int[][] MASKS = {
            {0, 0, 3, 3}, {PANEL_W - 3, 0, 3, 3}, {0, DRAWN_H - 3, 3, 3}, {PANEL_W - 3, DRAWN_H - 3, 3, 3},
            {0, DRAWN_H, PANEL_W, PANEL_H - DRAWN_H},
    };
    private static final String[] FILL = new String[36];

    static {
        Arrays.fill(FILL, "");
        FILL[0] = "minecraft:iron_ore 8";
        FILL[1] = "minecraft:cobblestone 64";
        FILL[2] = "minecraft:stone 4";
    }

    private enum Phase { WORLD, FILLED, VANILLA, VANILLA_SHOT, OURS, OURS_SHOT, COST, GRINDER, GESTURES, ARCHIVE, PAGES,
        DONE }

    private final FrameCost cost = new FrameCost();
    private final GestureScript gestures = new GestureScript("authored.", m -> GRINDER.equals(m.type()), this::check);
    private final GestureScript pages = new GestureScript("authored.", m -> ARCHIVE.equals(m.type()), this::check);

    private Phase phase = Phase.WORLD;
    private double clock, since, upSince = -1;
    /** Our screens' presented frames when the one waited for came up. */
    private long presentedAtUp;
    private int bx, by, bz, round = -1;
    private boolean placed;
    @Nullable
    private CgGauntletCapture.Shot vanilla, ours;
    /** The archive window's page text, read on its document. */
    @Nullable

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
        if (placed) {
            CgWorldStimulus stimulus = CgPlatform.get(CgWorldStimulus.SERVICE);
            stimulus.breakBlock(bx - 3, by, bz);
            stimulus.breakBlock(bx - 2, by, bz);
        }
        CgUiScreen.holdHostPointer(false);
        CgScreens.closeFront();
        CgScreens.closeFront();
    }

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
                if (clock - since < SETTLE || !place(stimulus)) return;
                next(Phase.FILLED);
            }
            case FILLED -> {
                if (clock - since < FILLED) return;
                stimulus.use(bx - 3, by, bz);
                next(Phase.VANILLA);
            }
            case VANILLA -> {
                // The pointer off the panel and no toast over it, for both pictures: the real cursor over the window lights
                // a slot in one only, and the recipes the filled hotbar unlocked announce themselves over the panel's corner
                stimulus.hostPointer(0, 0);
                stimulus.clearToasts();
                if (!settled(CHEST_MENU, false)) return;
                CgContainers.Menu menu = CgContainers.menu();
                if (menu == null || !CHEST_MENU.equals(menu.type())) {
                    // Tells a chest the client never saw (the server never set it) from one the use did not open
                    float top = CgWorldQueries.client().collisionTop(bx - 3, by, bz);
                    check("authored.vault-parity", false, "no vanilla double chest opened to compare with: the menu "
                            + (menu == null ? "none" : menu.type()) + ", the block's top at " + top
                            + (CgEntityQueries.client().localPlayer() < 0 ? ", no player" : ""));
                    CgScreens.closeFront();
                    next(Phase.GRINDER);
                    command("grinder");
                    return;
                }
                vanilla = capture("vault-vanilla");
                next(Phase.VANILLA_SHOT);
            }
            case VANILLA_SHOT -> {
                if (!vanilla.done()) return;
                CgScreens.closeFront();
                command("vault");
                next(Phase.OURS);
            }
            case OURS -> {
                stimulus.hostPointer(0, 0);
                stimulus.clearToasts();
                if (!settled("crystalgui:example_vault", true)) return;
                if (upSince < 0) {
                    // Tells a menu that never opened from one the game's own screen shows
                    CgContainers.Menu menu = CgContainers.menu();
                    check("authored.vault-parity", false, "our vault screen did not open within " + OPEN_WAIT + " s: the menu "
                            + (menu == null ? "none" : menu.type()) + ", " + (CgScreens.anyOpen() ? "a screen" : "no screen") + " open");
                    CgScreens.closeFront();
                    command("grinder");
                    next(Phase.GRINDER);
                    return;
                }
                // Tells a screen that never presented from one presenting nothing
                info("authored.vault-presented", (CgUiScreen.presentedFrames() - presentedAtUp) + " frames of our screens presented since the vault came up, "
                        + (CgPlatform.get(CgScreens.HOST).front() != null ? "an engine screen" : "no engine screen") + " in front");
                ours = capture("vault-ours");
                next(Phase.OURS_SHOT);
            }
            case OURS_SHOT -> {
                if (!ours.done()) return;
                parity();
                CgScreens.closeFront();
                nextRound();
            }
            case COST -> {
                if (clock - since > OPENING) cost.add(FrameCost.ROUNDS[round], seconds * 1000f);
                if (clock - since >= FrameCost.ROUND_SECONDS) nextRound();
            }
            case GRINDER -> {
                if (!settled(GRINDER, true)) return;
                CgContainers.Menu menu = CgContainers.menu();
                boolean own = menu != null && GRINDER.equals(menu.type());
                check("authored.own-type", own, own ? "the grinder opened under its own menu type, " + GRINDER
                        : "the menu is " + (menu == null ? "none" : menu.type()));
                if (!own || !CgUiScreen.runOnScreen(d -> { })) {
                    if (own) fail("authored.screen", "the grinder's menu opened without our screen over it");
                    finish();
                    return;
                }
                CgUiScreen.holdHostPointer(true);
                script();
                next(Phase.GESTURES);
            }
            case GESTURES -> {
                if (!gestures.tick(clock)) return;
                CgScreens.closeFront();
                command("archive");
                next(Phase.ARCHIVE);
            }
            case ARCHIVE -> {
                if (!settled(ARCHIVE, true)) return;
                CgContainers.Menu menu = CgContainers.menu();
                if (menu == null || !ARCHIVE.equals(menu.type()) || !CgUiScreen.runOnScreen(d -> { })) {
                    fail("authored.page", "the archive did not open under our screen: the menu " + (menu == null ? "none" : menu.type()));
                    finish();
                    return;
                }
                archiveScript();
                next(Phase.PAGES);
            }
            case PAGES -> {
                if (pages.tick(clock)) finish();
            }
            case DONE -> { }
        }
    }

    private void next(Phase p) {
        phase = p;
        since = clock;
        upSince = -1;
    }

    // A menu of {@code type} open (under our screen, for ours) and steady for SHOWN; or OPEN_WAIT gone by, for the
    // phase to report what is there. A loaded client answers a server's open late: a fixed wait photographed nothing
    private boolean settled(String type, boolean ours) {
        CgContainers.Menu menu = CgContainers.menu();
        boolean up = menu != null && type.equals(menu.type()) && (!ours || CgUiScreen.runOnScreen(d -> { }));
        if (!up) {
            upSince = -1;
            return clock - since > OPEN_WAIT;
        }
        if (upSince < 0) {
            upSince = clock;
            presentedAtUp = CgUiScreen.presentedFrames();
        }
        // Ours: shown once it has presented, its first contentful frames, not merely opened
        return clock - upSince >= SHOWN && (!ours || CgUiScreen.presentedFrames() - presentedAtUp >= PRESENTED);
    }

    private void finish() {
        next(Phase.DONE);
        endTest();
    }


    private void command(String example) {
        CgPlatform.get(CgWorldStimulus.SERVICE).command(ContainerExamples.command(example));
    }

    // The player in survival with its inventory filled, a double chest two blocks beside it, the vault holding the same
    private boolean place(CgWorldStimulus stimulus) {
        CgEntityQuery entities = CgEntityQueries.client();
        int me = entities.localPlayer();
        double[] pose = new double[CgEntityQuery.POSE_LENGTH];
        if (me < 0 || !entities.pose(me, 1f, pose)) return false;
        bx = (int) Math.floor(pose[CgEntityQuery.X]);
        by = (int) Math.floor(pose[CgEntityQuery.Y]);
        bz = (int) Math.floor(pose[CgEntityQuery.Z]);
        // A left half facing north joins the right half east of it. West of the player, and broken at the end: the
        // tests sharing this world set their single chests east, and a half left there would join one
        // Peaceful: the survival player must outlive the run, and a death closes the open menu
        if (!stimulus.survival() || !stimulus.peaceful() || !stimulus.inventory(FILL)
                || !stimulus.container(bx - 3, by, bz, "chest[type=left,facing=north]")
                || !stimulus.container(bx - 2, by, bz, "chest[type=right,facing=north]")
                || !stimulus.command(ContainerExamples.command("reset"))
                || !stimulus.command(ContainerExamples.command("vault-sample"))) {
            skip("authored", "no single-player server to open the containers on");
            finish();
            return false;
        }
        placed = true;
        return true;
    }

    private void parity() {
        if (!vanilla.written() || !ours.written()) {
            fail("authored.vault-parity", "a capture was not written: " + vanilla.failure() + " " + ours.failure());
            return;
        }
        try {
            int scale = Math.round(CgStageHost.frame(CgRenderStage.HUD).guiScale());
            PanelParity.Result r = PanelParity.compare(vanilla.file(), ours.file(), PANEL_W, PANEL_H, scale, MASKS,
                    vanilla.file().resolveSibling("vault-diff.png"));
            check("authored.vault-parity", r.same(), r.detail());
        } catch (IOException e) {
            fail("authored.vault-parity", "the captures could not be read: " + e);
        }
    }

    // ABBA: vanilla's double chest against our vault; after the last round, the verdict and the grinder
    private void nextRound() {
        if (round >= 0) CgScreens.closeFront();
        if (++round == FrameCost.ROUNDS.length) {
            if (cost.measured()) check("authored.vault-frames", cost.within(FRAME_SLACK_MS), cost.describe("the vault"));
            else skip("authored.vault-frames", "too few frames measured");
            command("grinder");
            next(Phase.GRINDER);
            return;
        }
        if (FrameCost.ROUNDS[round]) CgPlatform.get(CgWorldStimulus.SERVICE).use(bx - 3, by, bz);
        else command("vault");
        next(Phase.COST);
    }

    // The archive: page n's first slot holds n of its mark; the menu's buttons move the window, its data names the page
    private void archiveScript() {
        pages.add("page-state", m -> page(m, 1), "page 1: its slots and the state's page number", d -> { });
        pages.add("page", m -> page(m, 2), "the next command moved the slots to page 2", d -> pressElement(d, ContainerExamples.NEXT_ID));
        pages.add("page-back", m -> page(m, 1), "the previous command moved them back", d -> pressElement(d, ContainerExamples.PREVIOUS_ID));
        pages.add("page-first", m -> page(m, 1), "next, then first, back to page 1",
                d -> pressElement(d, ContainerExamples.NEXT_ID), d -> pressElement(d, ContainerExamples.FIRST_ID));
    }

    // Page n: the slots' window on it, and the page the application's state shows
    private static boolean page(CgContainers.Menu m, int n) {
        CgItemStack first = m.slot(0).stack();
        if (!ContainerExamples.PAGE_MARKS[n - 1].equals(first.item()) || first.count() != n) return false;
        String[] shown = new String[1];
        CgUiScreen.runOnScreen(d -> {
            UIElement number = d.getElementById(ContainerExamples.PAGE_ID);
            shown[0] = number instanceof LabelView label ? label.text().get() : null;
        });
        return String.valueOf(n).equals(shown[0]);
    }

    // A press on the element with id {@code id}, at its centre
    private static void pressElement(UIDocument d, String id) {
        UIElement e = d.getElementById(id);
        Box box = e == null ? null : e.box();
        if (box == null) return;
        Vector2f at = Transform2D.apply(box.localToWorld(), box.width() / 2f, box.height() / 2f);
        CgUiScreen.hostPointer(d, at.x, at.y, -1, false);
        CgUiScreen.hostPointer(d, at.x, at.y, 0, true);
        CgUiScreen.hostPointer(d, at.x, at.y, 0, false);
    }

    // The grinder's slots: 0 input (refuses stone), 1 output (takes nothing), 2-28 the player's rows, 29-37 the
    // hotbar: iron ore 8 in 29, cobblestone 64 in 30, stone 4 in 31
    private void script() {
        gestures.add("quickmove", m -> "minecraft:iron_ore".equals(m.slot(0).stack().item()) && m.slot(0).stack().count() == 8,
                "8 iron ore in the input", d -> {
                    key(d, CgKeyCodes.KEY_LSHIFT, true);
                    click(d, 29, 0);
                    key(d, CgKeyCodes.KEY_LSHIFT, false);
                });
        gestures.add("refused", m -> "minecraft:stone".equals(m.carried().item()) && m.slot(0).stack().count() == 8,
                "the input refused the carried stone", d -> click(d, 31, 0), d -> click(d, 0, 0));
        gestures.add("output", m -> "minecraft:stone".equals(m.carried().item()) && m.slot(1).stack().isEmpty(),
                "the output took nothing in", d -> click(d, 1, 0));
        gestures.add("put-back", m -> m.carried().isEmpty() && m.slot(31).stack().count() == 4,
                "the stone back in its slot", d -> click(d, 31, 0));
        gestures.add("take-out", m -> m.slot(0).stack().isEmpty() && "minecraft:iron_ore".equals(m.slot(37).stack().item()),
                "the input's iron ore at the hotbar's end, as vanilla fills the player's from there", d -> {
                    key(d, CgKeyCodes.KEY_LSHIFT, true);
                    click(d, 0, 0);
                    key(d, CgKeyCodes.KEY_LSHIFT, false);
                });
        gestures.add("pickup", m -> m.carried().count() == 64 && m.slot(30).stack().isEmpty(),
                "64 cobblestone on the pointer", d -> click(d, 30, 0));
        gestures.add("drag-split",
                m -> m.carried().isEmpty() && m.slot(2).stack().count() == 32 && m.slot(3).stack().count() == 32,
                "32 in each of slots 2 and 3",
                d -> move(d, 2),
                d -> press(d, 2, 0, true),
                d -> {
                    Vector2f from = centre(d, 2);
                    move(d, (int) from.x + 1, (int) from.y);
                },
                d -> move(d, 3),
                d -> press(d, 3, 0, false));
        gestures.add("number-key", m -> "minecraft:stone".equals(m.slot(2).stack().item()) && m.slot(31).stack().count() == 32,
                "slot 2 swapped with the hotbar's third", d -> move(d, 2), d -> gestures.keyOver(d, 2, CgKeyCodes.KEY_3));
        gestures.add("drop", m -> m.slot(3).stack().count() == 31, "one cobblestone dropped from slot 3",
                d -> move(d, 3), d -> gestures.keyOver(d, 3, CgKeyCodes.KEY_Q));
    }
}
