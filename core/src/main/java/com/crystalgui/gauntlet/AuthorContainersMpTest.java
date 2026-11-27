package com.crystalgui.gauntlet;

import javax.annotation.Nullable;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.mc.container.Action;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.ClickType;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgui.example.container.ContainerExamples;
import com.crystalgui.screen.CgUiScreen;

/**
 * {@code crystalgui:author-containers-mp}: a mod's container on a dedicated server, two clients at once, each playing
 * one role. Proves what single player cannot: packets encoded and decoded, the open's spec in order with vanilla's, a
 * second viewer, and the server's word over a client's prediction.
 *
 * <pre>{@code
 * ./gradlew :runtime:mc:modern:forge:1.20.1:runServer -PcgLiveServer -PcgAcceptEula -Dcrystalgui.container.examples=true
 * ./gradlew :runtime:mc:modern:forge:1.20.1:runClient -PcgJoin=localhost:25599 -PcgUser=Owner -PcgClientDir=runs/client-owner \
 *     -Dcrystalgraphics.gauntlet=crystalgui:author-containers-mp -Dcrystalgui.container.role=owner
 * ./gradlew :runtime:mc:modern:forge:1.20.1:runClient -PcgJoin=localhost:25599 -PcgUser=Second -PcgClientDir=runs/client-second \
 *     -Dcrystalgraphics.gauntlet=crystalgui:author-containers-mp -Dcrystalgui.container.role=second
 * // mp.second-viewer: true (the owner's 64 cobblestone in slot 0)
 * }</pre>
 *
 * <ul>
 *   <li>{@code owner}: the shared vault opened twenty times in one server tick (each open's spec arrives with it), then 64
 *       cobblestone placed in its first slot; at the end, its refused slot still empty from this side too.</li>
 *   <li>{@code second}: sees the owner's placement; carries stone onto the slot the server alone refuses (this client
 *       predicts it fits) and is corrected; closes carrying a stack and finds it back in its inventory; opens it
 *       again.</li>
 *   <li>Last, the second ends the vault ({@code shared-seal}, its validity rule failing as a broken block's does): both
 *       screens close. The second does it, being the later of the two to start.</li>
 *   <li>The items come from {@code /cgui-example fill}: a player on a dedicated server is no operator.</li>
 *   <li>Each client in its own game directory: two sharing {@code runs/client} stall the second login.</li>
 * </ul>
 */
public final class AuthorContainersMpTest extends CgGauntletController {

    public static final String ID = "crystalgui:author-containers-mp";
    public static final String ROLE = "crystalgui.container.role";

    private static final String VAULT = "crystalgui:example_vault";
    private static final int SIZE = 54 + 36, COBBLE = 81, STONE = 82;
    private static final double SETTLE = 5, STEP = 2, WAIT = 60, WATCH = 30, SEALING = 150;

    private enum Phase { WORLD, FILLED, OPEN, ORDER, PLACE, PLACED, WATCH, SEAL, VIEW, CRAFT, CRAFTED, RETURN, REOPEN, SEALED, DONE }

    private final boolean owner = !"second".equals(System.getProperty(ROLE, "owner"));
    /** The shared vault's menu as last seen open while watching. */
    @Nullable
    private CgContainers.Menu watched;
        private Phase phase = Phase.WORLD;
    private double clock, since;

    @Override
    protected int timeoutSeconds() {
        return 300;
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onEnd() {
        CgScreens.closeFront();
    }

    @Override
    protected void onTick(float seconds) {
        clock += seconds;
        if (!state().equals(CgGauntletState.IN_WORLD)) return;
        CgContainers.Menu menu = CgContainers.menu();
        switch (phase) {
            case WORLD -> {
                if (since == 0) {
                    CgPlatform.get(CgWorldStimulus.SERVICE).keepRunning();
                    since = clock;
                    return;
                }
                if (clock - since < SETTLE) return;
                if (!command("fill")) {
                    skip("mp", "this version cannot send a command to a server");
                    finish();
                    return;
                }
                next(Phase.FILLED);
            }
            case FILLED -> {
                if (clock - since < STEP) return;
                command("shared");
                next(Phase.OPEN);
            }
            case OPEN -> {
                boolean up = vault(menu) && CgUiScreen.runOnScreen(d -> { });
                if (!up) {
                    if (clock - since > WAIT) {
                        fail("mp.open", "the shared vault did not open under our screen: the menu " + type(menu));
                        finish();
                    }
                    return;
                }
                if (owner) {
                    command("shared-burst");
                    next(Phase.ORDER);
                } else {
                    next(Phase.VIEW);
                }
            }
            // ── owner ──
            case ORDER -> {
                if (clock - since < STEP * 2) return;
                boolean whole = vault(menu) && menu.slots().size() == SIZE;
                check("mp.open-order", whole, whole ? ContainerExamples.BURST + " opens in one server tick, each menu built whole from its spec"
                        : "after " + ContainerExamples.BURST + " opens the menu is " + type(menu) + " of " + (menu == null ? 0 : menu.slots().size()));
                next(Phase.PLACE);
            }
            case PLACE -> {
                click(menu, COBBLE);
                click(menu, 0);
                next(Phase.PLACED);
            }
            case PLACED -> {
                if (clock - since < STEP) return;
                boolean placed = holds(menu, 0, "minecraft:cobblestone", 64);
                check("mp.place", placed, placed ? "64 cobblestone in the shared vault's first slot" : SlotGestures.describe(menu));
                next(Phase.WATCH);
            }
            case WATCH -> {
                // The vault as last seen open: the second may seal it for both before the watch ends
                if (menu != null && menu.slots().size() == SIZE) watched = menu;
                if (clock - since < WATCH && !closed(menu)) return;
                CgContainers.Menu seen = watched;
                boolean empty = seen != null && seen.slot(ContainerExamples.SHARED_REFUSED).stack().isEmpty();
                check("mp.refused-seen", empty, empty ? "the slot the server refuses is empty from here too"
                        : "the refused slot holds " + (seen == null ? "? (the vault never seen open)" : seen.slot(ContainerExamples.SHARED_REFUSED).stack()));
                // Open until the second, which starts later, ends it for both
                next(Phase.SEAL);
            }
            case SEAL -> {
                if (!closed(menu) && clock - since <= SEALING) return;
                checkClosed(menu);
                finish();
            }
            // ── second ──
            case VIEW -> {
                if (holds(menu, 0, "minecraft:cobblestone", 64)) {
                    check("mp.second-viewer", true, "the owner's 64 cobblestone in slot 0");
                    next(Phase.CRAFT);
                } else if (clock - since > WAIT) {
                    fail("mp.second-viewer", "the owner's placement never reached this client: " + SlotGestures.describe(menu));
                    finish();
                }
            }
            case CRAFT -> {
                click(menu, STONE);
                click(menu, ContainerExamples.SHARED_REFUSED);
                next(Phase.CRAFTED);
            }
            case CRAFTED -> {
                if (clock - since < STEP) return;
                boolean refused = menu != null && menu.slot(ContainerExamples.SHARED_REFUSED).stack().isEmpty()
                        && "minecraft:stone".equals(menu.carried().item());
                check("mp.crafted", refused, refused ? "the server refused the stone this client predicted would fit; the slot is empty, the stone carried"
                        : SlotGestures.describe(menu));
                // As the player closes it, telling the server: a screen taken down alone leaves the menu open
                if (menu != null) CgContainers.act(menu.id(), new Action.Close());
                next(Phase.RETURN);
            }
            case RETURN -> {
                if (clock - since < STEP) return;
                // The player's own menu: the hotbar from 36
                boolean back = menu != null && menu.isPlayerInventory() && holds(menu, 37, "minecraft:stone", 4);
                check("mp.carried-returns", back, back ? "closed carrying 4 stone: they are back in the hotbar"
                        : "after closing: " + SlotGestures.describe(menu));
                command("shared");
                next(Phase.REOPEN);
            }
            case REOPEN -> {
                if (vault(menu) && CgUiScreen.runOnScreen(d -> { })) {
                    // Ended by the server, as a block broken under it: the owner still has it open
                    command("shared-seal");
                    next(Phase.SEALED);
                } else if (clock - since > WAIT) {
                    fail("mp.invalid", "the shared vault did not open again: the menu " + type(menu));
                    finish();
                }
            }
            case SEALED -> {
                if (!closed(menu) && clock - since <= WAIT) return;
                checkClosed(menu);
                finish();
            }
            case DONE -> { }
        }
    }

    // Back to the player's own menu, our screen down
    private static boolean closed(CgContainers.Menu menu) {
        return menu != null && menu.isPlayerInventory() && !CgUiScreen.runOnScreen(d -> { });
    }

    private void checkClosed(CgContainers.Menu menu) {
        boolean shut = closed(menu);
        check("mp.invalid", shut, shut ? "the server's validity rule failed and closed this viewer's screen, as a broken block does"
                : "the vault is still open: the menu " + type(menu));
    }

    private boolean command(String example) {
        return CgPlatform.get(CgWorldStimulus.SERVICE).command(ContainerExamples.COMMAND + " " + example);
    }

    private static void click(CgContainers.Menu menu, int slot) {
        if (menu != null) CgContainers.act(menu.id(), new Action.Click(slot, 0, ClickType.PICKUP));
    }

    private static boolean vault(CgContainers.Menu menu) {
        return menu != null && VAULT.equals(menu.type());
    }

    private static String type(CgContainers.Menu menu) {
        return menu == null ? "none" : menu.type();
    }

    private static boolean holds(CgContainers.Menu menu, int slot, String item, int count) {
        if (menu == null || slot >= menu.slots().size()) return false;
        CgItemStack stack = menu.slot(slot).stack();
        return item.equals(stack.item()) && stack.count() == count;
    }

    private void next(Phase p) {
        phase = p;
        since = clock;
    }

    private void finish() {
        next(Phase.DONE);
        endTest();
    }
}
