package com.crystalgui.widget.game;

import java.util.Objects;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.dom.UIElement;

/**
 * Minecraft's tooltip of an item, on anything: a quest card, a reward row, a button.
 *
 * <pre>{@code
 * ItemTooltips.attach(rewardCard, quest.reward);              // Property<CgItemStack>: follows what it holds
 * ItemTooltips.attach(badge, CgItemStack.parse("minecraft:nether_star"));
 * }</pre>
 *
 * <p>Placed by the top layer, as a {@code Tooltip} is. An empty stack shows none. For the theme's look or added lines,
 * construct an {@link ItemTooltip}.</p>
 */
public final class ItemTooltips {

    private ItemTooltips() {
    }

    /** Minecraft's tooltip of whatever {@code stack} holds while the pointer rests on {@code anchor}. */
    public static ItemTooltip attach(UIElement anchor, Property<CgItemStack> stack) {
        Objects.requireNonNull(stack, "stack");
        return new ItemTooltip(stack::get, () -> ItemView.TooltipStyle.MINECRAFT, null).attachTo(anchor);
    }

    /** Minecraft's tooltip of {@code stack} while the pointer rests on {@code anchor}. */
    public static ItemTooltip attach(UIElement anchor, CgItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        return new ItemTooltip(() -> stack, () -> ItemView.TooltipStyle.MINECRAFT, null).attachTo(anchor);
    }
}
