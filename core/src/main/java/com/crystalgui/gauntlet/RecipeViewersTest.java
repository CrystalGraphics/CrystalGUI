package com.crystalgui.gauntlet;

import java.util.Arrays;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.mc.container.Action;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.ClickType;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.service.CgModLoader;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.platform.world.CgEntityQuery;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgraphics.world.CgEntityQueries;
import com.crystalgui.example.container.ContainerExamples;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.widget.game.ContainerScreenKind;

/**
 * {@code crystalgui:recipe-viewers}: a recipe viewer and Mouse Tweaks on our container screens, on a client that carries
 * them. Our chest over a real chest, then a mod's own menu (the example grinder); the pointer moved over a stack and R,
 * then U, pressed as the player does, through the host's own input: the viewer's recipes must open in our screen's place,
 * and Escape must bring ours back. Last, a wheel notch over the grinder's stack must move one item, as Mouse Tweaks does
 * on vanilla's screens.
 *
 * <pre>{@code
 * // -PcgDevMods puts the node's viewer on its dev run (JEI on Forge 1.20.1, REI on NeoForge 26.2, EMI on Fabric 1.20.1)
 * ./gradlew :runtime:mc:modern:forge:1.20.1:runClient -PcgDevMods \
 *     -Dcrystalgraphics.gauntlet=crystalgui:recipe-viewers
 * // viewers.recipes: true (R over slot 27 opened another screen in ours' place)
 * // viewers.authored-recipes: true, mods.mouse-tweaks: true
 * }</pre>
 *
 * <ul>
 *   <li>It changes the world: the inventory replaced, a chest two blocks away. The player stays in creative, as a
 *       hostile world could kill it mid-run and death closes the screen.</li>
 *   <li>Without a viewer installed every check is skipped by its first: R opens nothing.</li>
 *   <li>Captures {@code viewers-beside.png} (the viewer's panel and ours) and {@code viewers-recipes.png}.</li>
 * </ul>
 */
public final class RecipeViewersTest extends CgGauntletController {

    public static final String ID = "crystalgui:recipe-viewers";

    private static final double SETTLE = 3, FILLED = 2, SHOWN = 1.5, ANSWER = 2;
    private static final String CHEST_MENU = "minecraft:generic_9x3", GRINDER_MENU = "crystalgui:example_grinder";
    /** ChestMenu's first player slot: 27 chest slots, then the player's rows. */
    private static final int PLANKS_SLOT = 27;
    /** The grinder's input, and where the planks sit in its menu: its two slots, then the player's rows. */
    private static final int GRINDER_INPUT = 0, GRINDER_PLANKS = 2, PLANKS = 16;
    private static final String[] FILL = new String[36];

    static {
        Arrays.fill(FILL, "");
        // container.N 9 is the first row above the hotbar: ChestMenu's slot 27. Planks have recipes both ways (from logs,
        // into sticks); cobblestone, made by none, would leave R nothing to show
        FILL[9] = "minecraft:oak_planks 16";
    }

    private enum Phase { WORLD, FILLED, OPEN, POINT, KEY, ANSWER, BACK, GRINDER, MOVE, WHEEL, WHEELED, DONE }

    private final ContainerScreenKind chest = ContainerScreenKind.of("crystalgui:test-chest", CHEST_MENU, "crystalgui:screens/chest");

    private Phase phase = Phase.WORLD;
    private double clock, since;
    private int bx, by, bz;
    /** The key under test: R, then U. */
    private volatile int key = CgKeyCodes.KEY_R;
    /** The slot under test: the chest's planks, then the grinder's input. */
    private int subject = PLANKS_SLOT;
    private boolean authored;
    @Nullable
    private volatile Vector2f slotAt;
    /** Whether our document left the key under test, so it went back to the game; and the listener that heard it. */
    private volatile boolean left;
    @Nullable
    private Runnable leftListener;

    @Override
    protected int timeoutSeconds() {
        return 200;
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onEnd() {
        if (leftListener != null) leftListener.run();
        chest.restoreGameScreen();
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
                chest.replaceGameScreen();
                stimulus.use(bx + 2, by, bz);
                next(Phase.OPEN);
            }
            case OPEN -> {
                if (clock - since < SHOWN) return;
                slotAt = null;
                int slot = subject;
                if (!CgUiScreen.runOnScreen(d -> slotAt = SlotGestures.centre(d, slot))) {
                    CgContainers.Menu menu = CgContainers.menu();
                    fail("viewers.open", "our chest screen is not up: the menu " + (menu == null ? "none" : menu.type())
                            + ", " + (CgScreens.anyOpen() ? "a screen" : "no screen") + " open");
                    finish();
                    return;
                }
                next(Phase.POINT);
            }
            case POINT -> {
                Vector2f at = slotAt;
                if (at == null) return;
                if (!stimulus.hostPointer(at.x, at.y)) {
                    skip("viewers", "this version has no host pointer to move");
                    finish();
                    return;
                }
                // Written a frame later: before the key, so it shows the viewer beside our screen
                if (key == CgKeyCodes.KEY_R) capture(authored ? "viewers-authored-beside" : "viewers-beside");
                next(Phase.KEY);
            }
            case KEY -> {
                if (clock - since < 0.3) return;
                // What a viewer reads as under the pointer: tells a key that reached no viewer from one over nothing
                CgScreens.Owner front = CgPlatform.get(CgScreens.HOST).front();
                info("viewers.hovered", "the host screen's hovered slot is "
                        + (front == null ? "none (no engine screen in front)" : front.hoveredSlot()));
                // Where the host's pointer landed in our document against where it was sent: a miss is a coordinate space
                Vector2f aimed = slotAt;
                CgUiScreen.runOnScreen(d -> info("viewers.pointer", "the document's pointer is "
                        + d.input().pointer().x() + "," + d.input().pointer().y() + ", sent to " + aimed));
                left = false;
                if (leftListener == null) leftListener = CgUiScreen.onKeyLeft(k -> {
                    if (k.pressed() && k.key() == key) left = true;
                    return false;
                });
                stimulus.hostKey(key);
                next(Phase.ANSWER);
            }
            case ANSWER -> {
                if (clock - since < ANSWER) return;
                String name = (authored ? "viewers.authored-" : "viewers.") + (key == CgKeyCodes.KEY_R ? "recipes" : "uses");
                boolean ours = CgUiScreen.runOnScreen(d -> { });
                boolean replaced = !ours && CgScreens.anyOpen();
                check(name, replaced, replaced
                        ? (key == CgKeyCodes.KEY_R ? "R" : "U") + " over slot " + subject + " of " + (authored ? GRINDER_MENU : CHEST_MENU)
                        + " opened another screen in ours' place"
                        : "our screen is " + (ours ? "still up: the key reached no viewer" : "gone and no screen is up")
                        + "; our document " + (left ? "left the key, given back to the game" : "took the key itself"));
                if (!replaced) {
                    finish();
                    return;
                }
                if (key == CgKeyCodes.KEY_R) capture(authored ? "viewers-authored-recipes" : "viewers-recipes");
                stimulus.hostKey(CgKeyCodes.KEY_ESCAPE);
                next(Phase.BACK);
            }
            case BACK -> {
                if (clock - since < SHOWN) return;
                boolean ours = CgUiScreen.runOnScreen(d -> { });
                check((authored ? "viewers.authored-" : "viewers.") + (key == CgKeyCodes.KEY_R ? "back" : "back-from-uses"), ours,
                        ours ? "Escape brought our screen back over the same menu" : "our screen did not come back");
                if (!ours) {
                    finish();
                    return;
                }
                if (key == CgKeyCodes.KEY_R) {
                    key = CgKeyCodes.KEY_U;
                    next(Phase.OPEN);
                } else if (!authored) {
                    // A mod's own menu next: the chest closed as the player closes it, telling the server
                    CgContainers.Menu menu = CgContainers.menu();
                    if (menu != null) CgContainers.act(menu.id(), new Action.Close());
                    stimulus.command(ContainerExamples.COMMAND + " grinder");
                    next(Phase.GRINDER);
                } else {
                    next(Phase.WHEEL);
                }
            }
            case GRINDER -> {
                CgContainers.Menu menu = CgContainers.menu();
                boolean up = menu != null && GRINDER_MENU.equals(menu.type()) && CgUiScreen.runOnScreen(d -> { });
                if (!up) {
                    if (clock - since > ANSWER * 5) {
                        fail("viewers.authored-open", "the grinder did not open under our screen: the menu " + (menu == null ? "none" : menu.type()));
                        finish();
                    }
                    return;
                }
                // The planks into its input, as the player carries them there
                click(menu, GRINDER_PLANKS);
                click(menu, GRINDER_INPUT);
                authored = true;
                subject = GRINDER_INPUT;
                key = CgKeyCodes.KEY_R;
                next(Phase.MOVE);
            }
            case MOVE -> {
                if (clock - since < SHOWN) return;
                CgContainers.Menu menu = CgContainers.menu();
                if (count(menu, GRINDER_INPUT) != PLANKS) {
                    fail("viewers.authored-open", "the planks did not reach the grinder's input: " + SlotGestures.describe(menu));
                    finish();
                    return;
                }
                next(Phase.OPEN);
            }
            case WHEEL -> {
                if (!CgModLoader.isLoaded("mousetweaks")) {
                    skip("mods.mouse-tweaks", "Mouse Tweaks is not on this client");
                    finish();
                    return;
                }
                if (clock - since < SHOWN) return;
                slotAt = null;
                CgUiScreen.runOnScreen(d -> slotAt = SlotGestures.centre(d, GRINDER_INPUT));
                Vector2f at = slotAt;
                if (at == null) return;
                stimulus.hostPointer(at.x, at.y);
                // A notch toward the player: Mouse Tweaks moves one item of the stack under the pointer to the other inventory
                stimulus.hostScroll(-1);
                next(Phase.WHEELED);
            }
            case WHEELED -> {
                if (clock - since < ANSWER) return;
                CgContainers.Menu menu = CgContainers.menu();
                int now = count(menu, GRINDER_INPUT);
                boolean one = Math.abs(now - PLANKS) == 1;
                check("mods.mouse-tweaks", one, one ? "a wheel notch over the grinder's " + PLANKS + " planks moved one item: " + now + " left"
                        : "after a wheel notch the grinder's input holds " + now + " of " + PLANKS + ": " + SlotGestures.describe(menu));
                finish();
            }
            case DONE -> { }
        }
    }

    private static void click(CgContainers.Menu menu, int slot) {
        if (menu != null) CgContainers.act(menu.id(), new Action.Click(slot, 0, ClickType.PICKUP));
    }

    private static int count(@Nullable CgContainers.Menu menu, int slot) {
        if (menu == null || slot >= menu.slots().size()) return -1;
        CgItemStack stack = menu.slot(slot).stack();
        return stack.isEmpty() ? 0 : stack.count();
    }

    private void next(Phase p) {
        phase = p;
        since = clock;
    }

    private void finish() {
        next(Phase.DONE);
        endTest();
    }

    private boolean place(CgWorldStimulus stimulus) {
        CgEntityQuery entities = CgEntityQueries.client();
        int me = entities.localPlayer();
        double[] pose = new double[CgEntityQuery.POSE_LENGTH];
        if (me < 0 || !entities.pose(me, 1f, pose)) return false;
        bx = (int) Math.floor(pose[CgEntityQuery.X]);
        by = (int) Math.floor(pose[CgEntityQuery.Y]);
        bz = (int) Math.floor(pose[CgEntityQuery.Z]);
        if (!stimulus.inventory(FILL) || !stimulus.container(bx + 2, by, bz, "chest")) {
            skip("viewers", "no single-player server to set the chest on");
            finish();
            return false;
        }
        return true;
    }
}
