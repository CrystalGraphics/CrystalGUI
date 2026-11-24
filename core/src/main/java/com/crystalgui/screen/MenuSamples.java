package com.crystalgui.screen;

import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgraphics.serialization.nbt.CgNbtCompound;

/**
 * A menu of a type with sample stacks, laid out as vanilla's menu class lays that type ({@code FurnaceMenu},
 * {@code ChestMenu}, {@code InventoryMenu}): what {@link ContainerView#preview} shows. A type it does not know is the
 * player's 36 slots alone.
 */
final class MenuSamples {

    /** A preview's window id: no window, so nothing acts on it. */
    static final int NO_WINDOW = -1;

    private MenuSamples() {
    }

    static CgContainers.Menu of(String type) {
        List<CgContainers.Slot> slots = new ArrayList<>();
        int inventoryTop;
        switch (type) {
            case "minecraft:furnace", "minecraft:blast_furnace", "minecraft:smoker" -> {
                container(slots, 56, 17, SlotKind.CONTAINER, "minecraft:raw_iron", 8);
                container(slots, 56, 53, SlotKind.CONTAINER, "minecraft:coal", 16);
                container(slots, 116, 35, SlotKind.RESULT, "minecraft:iron_ingot", 3);
                inventoryTop = 84;
            }
            case "minecraft:player" -> {
                container(slots, 154, 28, SlotKind.RESULT, "", 0);
                for (int i = 0; i < 4; i++) container(slots, 98 + i % 2 * 18, 18 + i / 2 * 18, SlotKind.CONTAINER, "", 0);
                for (int i = 0; i < 4; i++) container(slots, 8, 8 + i * 18, SlotKind.ARMOR, "", 0);
                inventoryTop = 84;
            }
            default -> {
                int rows = rows(type);
                for (int i = 0; i < rows * 9; i++) {
                    container(slots, 8 + i % 9 * 18, 18 + i / 9 * 18, SlotKind.CONTAINER,
                            i % 7 == 0 ? "minecraft:oak_planks" : "", 32);
                }
                inventoryTop = rows == 0 ? 84 : 31 + rows * 18;
            }
        }
        int base = slots.size();
        for (int i = 0; i < 36; i++) {
            boolean hotbar = i >= 27;
            int x = 8 + i % 9 * 18, y = hotbar ? inventoryTop + 58 : inventoryTop + i / 9 * 18;
            String item = i == 0 ? "minecraft:cobblestone" : i == 27 ? "minecraft:bread" : "";
            slots.add(new CgContainers.Slot(base + i, stack(item, i == 0 ? 64 : 12),
                    new CgContainers.Layout(1, hotbar ? i - 27 : i + 9, x, y, hotbar ? SlotKind.HOTBAR : SlotKind.INVENTORY,
                            64, null), true));
        }
        if (type.equals("minecraft:player")) {
            slots.add(new CgContainers.Slot(slots.size(), CgItemStack.EMPTY,
                    new CgContainers.Layout(1, 40, 77, 62, SlotKind.OFFHAND, 64, null), true));
        }
        return new CgContainers.Menu(NO_WINDOW, type, "", slots, CgItemStack.EMPTY, new CgNbtCompound());
    }

    // A chest's rows from its type, generic_9x3 and the like; none for a type it does not know
    private static int rows(String type) {
        if (!type.startsWith("minecraft:generic_9x")) return 0;
        try {
            return Math.max(1, Math.min(6, Integer.parseInt(type.substring("minecraft:generic_9x".length()))));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void container(List<CgContainers.Slot> slots, int x, int y, SlotKind kind, String item, int count) {
        int index = slots.size();
        slots.add(new CgContainers.Slot(index, stack(item, count),
                new CgContainers.Layout(0, index, x, y, kind, 64, null), kind != SlotKind.RESULT || !item.isEmpty()));
    }

    private static CgItemStack stack(String item, int count) {
        return item.isEmpty() ? CgItemStack.EMPTY : CgItemStack.of(item, count);
    }
}
