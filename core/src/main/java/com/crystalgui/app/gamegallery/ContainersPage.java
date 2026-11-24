package com.crystalgui.app.gamegallery;

import java.util.LinkedHashSet;
import java.util.Set;

import javax.annotation.Nullable;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgraphics.mc.item.CgIngredient;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.app.gamegallery.GalleryChecks.Result;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.ContainerSlots;
import com.crystalgui.widget.game.ItemSlot;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.game.SlotRole;

/**
 * GS3's page: an ingredient cycling its alternatives, slots by role, and the player's own inventory through
 * {@link ContainerSlots}, live, every press going to the server as vanilla's would.
 */
final class ContainersPage extends UIElement {

    private static final int SETTLE = 300;

    @Nullable
    private static volatile ContainersPage shown;

    final ItemView cycling = new ItemView(CgIngredient.of(CgItemStack.of("minecraft:oak_planks", 1),
            CgItemStack.of("minecraft:spruce_planks", 1), CgItemStack.of("minecraft:birch_planks", 1)));
    final ContainerSlots slots;
    /** What the cycling view has shown so far. */
    final Set<CgItemStack> cycled = new LinkedHashSet<>();
    /** The open menu as the game answered it, for the checks; null until asked and answered. */
    @Nullable
    CgContainers.Menu truth;
    boolean asked;

    ContainersPage() {
        addClass("gg-page");
        slots = ContainerSlots.of(ContainerView.of(this));

        UIElement views = GalleryKit.card("Items",
                "An ingredient's alternatives in turn, every view in step; a chance and an amount past a stack");
        ItemView chance = new ItemView(CgItemStack.of("minecraft:diamond", 1));
        chance.chance().set(0.25f);
        ItemView amount = new ItemView(CgItemStack.of("minecraft:redstone", 1));
        amount.amount().set(12_500L);
        UIElement tiles = GalleryKit.element("gg-tiles");
        tiles.append(GalleryKit.tile(mc(cycling), "Cycling", "#planks, one a second"),
                GalleryKit.tile(mc(chance), "Chance", "25%"), GalleryKit.tile(mc(amount), "Amount", "12.5k"));
        views.append(tiles);

        UIElement roles = GalleryKit.card("Slots", "Vanilla's bevel, in Minecraft's units; a role is a class to style");
        UIElement roleTiles = GalleryKit.element("gg-tiles");
        for (SlotRole role : SlotRole.values()) {
            ItemSlot slot = new ItemSlot(CgItemStack.of("minecraft:iron_ingot", 3));
            slot.role().set(role);
            roleTiles.append(GalleryKit.tile(mc(slot), role.className()));
        }
        roles.append(roleTiles);

        UIElement inventory = GalleryKit.card("Your inventory",
                "Live, through ContainerSlots: what the game holds, and every press sent as vanilla's click");
        Button open = new Button("Open the inventory screen");
        open.addClass("gg-segment");
        open.attachListener(() -> CgUiScreen.show(InventoryScreen.SCREEN));
        UIElement panel = mc(slots.playerInventory());
        slots.panel(panel);
        inventory.append(GalleryKit.row("gg-toolbar", open), panel);

        append(GalleryKit.header(GalleryPage.CONTAINERS), views, roles, inventory, slots.carried());
        onConnected(() -> {
            shown = this;
            if (document() != null) document().animation().every(this, dt -> {
                CgItemStack now = cycling.shown();
                if (!now.isEmpty()) cycled.add(now);
                return true;
            });
        });
    }

    // Shown at Minecraft's size, three screen pixels a unit
    private static UIElement mc(UIElement content) {
        UIElement scaled = GalleryKit.element("gg-mc");
        scaled.append(content);
        return scaled;
    }

    /** GS3's claims on this page. */
    static void checks() {
        String page = GalleryPage.CONTAINERS.id();
        GalleryChecks.add("containers.cycle", page, "An ingredient shows its alternatives in turn", frame -> {
            String absent = CgPlatform.get(CgItemIcons.HOST).absent();
            if (absent != null) return Result.skip(absent);
            ContainersPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            if (p.cycled.size() >= 2) return Result.pass(p.cycled.size() + " alternatives shown by frame " + frame);
            return frame < SETTLE ? null : Result.fail("only " + p.cycled + " shown");
        });
        GalleryChecks.add("containers.slots", page, "Every inventory slot shows what the game holds there", frame -> {
            ContainersPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            if (!p.asked) {
                p.asked = true;
                CgHostThread.CLIENT.call(CgContainers::menu).then(menu -> p.truth = menu);
            }
            CgContainers.Menu menu = p.truth;
            if (menu == null) return frame < SETTLE ? null : Result.skip("no player, so no menu");
            int compared = 0, held = 0;
            StringBuilder wrong = new StringBuilder();
            for (CgContainers.Slot s : menu.slots()) {
                if (s.kind() != SlotKind.INVENTORY && s.kind() != SlotKind.HOTBAR) continue;
                compared++;
                if (!s.stack().isEmpty()) held++;
                CgItemStack showing = p.slots.slot(s.index()).shown();
                if (!showing.equals(s.stack())) wrong.append(s.index()).append(": ").append(showing).append(" for ")
                        .append(s.stack()).append("; ");
            }
            if (compared > 0 && wrong.length() == 0) {
                return Result.pass(compared + " slots match the game, " + held + " holding items");
            }
            if (frame < SETTLE) {
                // The inventory may have moved between the answer and the view: ask again, now and then
                if (frame % 30 == 0) p.asked = false;
                return null;
            }
            return Result.fail(compared == 0 ? "the menu has no inventory slots" : wrong.toString());
        });
    }
}
