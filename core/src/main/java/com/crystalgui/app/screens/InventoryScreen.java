package com.crystalgui.app.screens;

import com.crystalgui.fs.client.WorkspaceClient;

import com.crystalgraphics.mc.render.label.CgLabelPicture;
import com.crystalgraphics.platform.input.CgKeyBindings;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.screen.ScreenKind;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.ContainerSlots;
import com.crystalgui.widget.game.EntityView;
import com.crystalgui.widget.game.ItemSlot;
import com.crystalgui.widget.game.PictureView;

/**
 * <b>The player's inventory as a game screen</b>, as vanilla draws it: its texture, its slots in their places, its
 * title in the game's font, at the game's GUI scale. The first screen built on {@link ContainerSlots}.
 *
 * <pre>{@code
 * InventoryScreen.declareKey();                 // once, at client start: "Inventory" in the game's controls, unbound
 * CgUiScreen.show(InventoryScreen.SCREEN);
 *
 * ItemSlot first = (ItemSlot) screen.document().getElementById(InventoryScreen.slotId(36));   // the hotbar's first
 * }</pre>
 *
 * <p>Each slot has the id {@link #slotId} of its index in vanilla's {@code InventoryMenu}: 0 result, 1-4 crafting,
 * 5-8 armour (head first), 9-35 main, 36-44 hotbar, 45 offhand. The player's model follows the pointer in an {@link EntityView}
 * (GS4) into {@link #PLAYER_VIEW}; the recipe book's button is not drawn.</p>
 */
public final class InventoryScreen {

    public static final String ID = "crystalgui:inventory";

    /** Class of the box the player's model is drawn into. */
    public static final String PLAYER_VIEW = "__inv-player-view__";

    private static final String PANEL = "__inv__";
    private static final String PLACED = "__inv-placed__";

    /** Vanilla's {@code InventoryMenu}: each slot's item position, in GUI units from the panel's corner. */
    private static final int[][] SLOTS = slots();

    /** The screen's sheet, in vanilla's units: the screen is laid out at the game's GUI scale. */
    private static final StyleSheet SHEET = StyleSheet.parse(sheet());

    /** What the screen is: built each time it is shown, on its own document. */
    public static final ScreenKind SCREEN = ScreenKind.of(ID, screen -> {
        screen.document().styles().addStylesheet(SHEET);
        UIElement panel = new UIElement().addClass(PANEL);
        ContainerView view = ContainerView.of(screen);
        ContainerSlots slots = ContainerSlots.of(view).panel(panel);
        for (int i = 0; i < SLOTS.length; i++) {
            ItemSlot slot = slots.slot(i);
            slot.addClass(PLACED);
            slot.setId(slotId(i));
            panel.append(slot);
        }
        EntityView player = new EntityView();
        player.look().set(EntityView.Look.POINTER);
        player.addClass(PLAYER_VIEW).addClass(PLACED);
        player.setId("player-view");
        panel.append(player);
        PictureView title = new PictureView(CgLabelPicture.translated("container.crafting", 0xFF404040, false));
        title.addClass(PLACED).setId("title");
        panel.append(title);
        screen.root().append(panel);
        screen.document().append(slots.carried());
        // A container the server opened (a chest, a furnace) is another screen's
        view.onUpdate.connect(update -> {
            if (!update.closed() && update.menu() != null && !update.menu().isPlayerInventory()) screen.close();
        });
    }).closedBy(CgKeyCodes.KEY_E).gameScale();

    /** The launcher's entry: shows the screen in place of the desktop. */
    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Inventory").multiInstance().needs(WorkspaceClient.class)
            .keywords("inventory", "player", "container", "screen")
            .action(context -> CgUiScreen.show(SCREEN)).build();

    private InventoryScreen() {
    }

    /** The element id of the slot at {@code index} of vanilla's {@code InventoryMenu}. */
    public static String slotId(int index) {
        return "slot-" + index;
    }

    /** Lists the inventory in the game's controls, unbound until the player binds it. Client start. */
    public static void declareKey() {
        CgKeyBindings.declare(ID, CgKeyCodes.KEY_NONE, "crystalgui:keys", () -> CgUiScreen.show(SCREEN));
    }

    private static int[][] slots() {
        int[][] at = new int[46][];
        at[0] = new int[] {154, 28};
        for (int i = 0; i < 4; i++) at[1 + i] = new int[] {98 + (i % 2) * 18, 18 + (i / 2) * 18};
        for (int i = 0; i < 4; i++) at[5 + i] = new int[] {8, 8 + i * 18};
        for (int i = 0; i < 27; i++) at[9 + i] = new int[] {8 + (i % 9) * 18, 84 + (i / 9) * 18};
        for (int i = 0; i < 9; i++) at[36 + i] = new int[] {8 + i * 18, 142};
        at[45] = new int[] {77, 62};
        return at;
    }

    // Vanilla's texture draws the panel and its slot frames; the slots draw items and the wash over it. A slot's box is
    // vanilla's hover area, a unit round the item (isHovering's x - 1 to x + 17): the unit an unpainted border
    private static String sheet() {
        StringBuilder css = new StringBuilder("""
                .__game-screen__ { justify-content: center; align-items: center; }
                .__inv__ { width: 176px; height: 166px;
                    background: image("minecraft:textures/gui/container/inventory.png", "0 0 176 166", "256 256"); }
                .__inv-placed__ { position: absolute; }
                .__inv__ itemslot { width: 18px; height: 18px; background-color: var(--mc-none, #00000000);
                    border-top-color: var(--mc-none, #00000000); border-right-color: var(--mc-none, #00000000);
                    border-bottom-color: var(--mc-none, #00000000); border-left-color: var(--mc-none, #00000000); }
                #title { left: 97px; top: 6px; width: auto; height: auto; }
                #player-view { left: 26px; top: 8px; width: 49px; height: 70px; object-fit: none; }
                """);
        for (int i = 0; i < SLOTS.length; i++) {
            css.append('#').append(slotId(i)).append(" { left: ").append(SLOTS[i][0] - 1).append("px; top: ")
                    .append(SLOTS[i][1] - 1).append("px; }\n");
        }
        return css.toString();
    }
}
