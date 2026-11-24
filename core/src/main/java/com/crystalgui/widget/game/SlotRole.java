package com.crystalgui.widget.game;

import java.util.Locale;

/**
 * What a slot is to a recipe viewer: its recipes and uses, a catalyst, or a ghost slot. Also a class of the same
 * name on the slot ({@code itemslot.output}), so a sheet styles each.
 *
 * <pre>{@code
 * input.role().set(SlotRole.INPUT);     // R and U show its recipes and uses
 * filter.role().set(SlotRole.FILTER);   // takes a copy of what is dropped on it, never the item
 * }</pre>
 */
public enum SlotRole {
    /** A slot and nothing more. */
    PLAIN,
    /** A recipe's input: a recipe viewer shows its recipes and uses. */
    INPUT,
    /** A recipe's output: as {@link #INPUT}. */
    OUTPUT,
    /** What a recipe is made in or with. */
    CATALYST,
    /** A ghost slot: takes a copy of what is dropped on it, from the cursor or a recipe viewer, never the item. */
    FILTER;

    /** Its class: {@code input}, {@code output}. */
    public String className() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** From its class name, as markup writes it; {@code PLAIN} for anything else. */
    public static SlotRole of(String name) {
        for (SlotRole role : values()) if (role.className().equals(name)) return role;
        return PLAIN;
    }
}
