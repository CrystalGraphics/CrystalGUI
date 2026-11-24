package com.crystalgui.widget.game;

import java.util.Objects;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgraphics.mc.item.CgIngredient;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.PropertyWatch;

/**
 * A slot, as vanilla's: its background, a white wash under the pointer, the item with its count, and Minecraft's
 * tooltip. {@code new ItemSlot()} needs nothing else.
 *
 * <pre>{@code
 * ItemSlot fuel = new ItemSlot();
 * fuel.bind(furnace.fuel);                        // Property<CgItemStack>: shows it
 * fuel.onPressed.connect(button -> ...);          // what was clicked; the slot moves nothing itself
 *
 * ItemSlot input = new ItemSlot(CgIngredient.tag("#minecraft:planks"));
 * input.role().set(SlotRole.INPUT);               // a recipe viewer shows its recipes and uses
 * input.chance().set(0.25f);
 * }</pre>
 *
 * <ul>
 *   <li><b>A slot never moves an item.</b> A bound one shows and reports presses; real items move only through a
 *       container's slots ({@code ContainerSlots}), where the server stays the authority.</li>
 *   <li>Its role is also its class ({@code itemslot.output}); part {@code highlight} is the pointer's wash.</li>
 *   <li>{@code :disabled} where its container slot takes nothing: a result that cannot be taken.</li>
 * </ul>
 */
public class ItemSlot extends ItemView {

    public static final Name NAME = Name.of("itemslot");

    /**
     * Parts: the pointer's wash, and what vanilla draws in the slot while it is empty (an armour slot's outline), its
     * slot model's {@link CgContainers.Layout#emptyIcon}.
     */
    public static final String HIGHLIGHT_PART = "highlight", EMPTY_PART = "empty";

    /** {@code .cgui}'s {@code role}: plain, input, output, catalyst or filter. */
    public static final State<ItemSlot, SlotRole> ROLE = State.<ItemSlot, SlotRole>of("role",
            StateTypes.keyword(SlotRole.class), s -> s.role().get(), (s, role) -> s.role().set(role), SlotRole.PLAIN)
            .omittedWhen(SlotRole.PLAIN).describedAs("What the slot is for: plain, input, output, catalyst or filter.");

    public static final WidgetContract<ItemSlot> CONTRACT = WidgetContracts.register(
            WidgetContract.of(ItemSlot.class, "itemslot")
                    .state(ItemView.<ItemSlot>itemsState()).state(ItemView.<ItemSlot>overlayState())
                    .state(ItemView.<ItemSlot>chanceState()).state(ItemView.<ItemSlot>amountState())
                    .state(ItemView.<ItemSlot>tooltipState()).state(ROLE)
                    .build());

    /** A press on it, with the mouse button. */
    public final Signal.Value<Integer> onPressed = new Signal.Value<>();

    private final Property<SlotRole> role = Property.of(SlotRole.PLAIN);
    private final EmptyIcon empty = new EmptyIcon();
    @Nullable
    private CgContainers.Slot model;

    public ItemSlot() {
        this(NAME);
    }

    public ItemSlot(CgItemStack stack) {
        this();
        items().set(CgIngredient.of(stack));
    }

    public ItemSlot(CgIngredient ingredient) {
        this();
        items().set(ingredient);
    }

    /** For a subclass of another kind. */
    protected ItemSlot(Name name) {
        super(name);
        empty.set(Attribute.PART, EMPTY_PART);
        empty.setHitTest(false);
        shadowRoot().append(empty);
        PropertyWatch shows = new PropertyWatch(this, items(), (was, now) -> empty.repaint());
        whileConnected(shows::start);
        UIElement highlight = new UIElement();
        highlight.set(Attribute.PART, HIGHLIGHT_PART);
        highlight.setHitTest(false);
        shadowRoot().append(highlight);
        addClass(SlotRole.PLAIN.className());
        PropertyWatch watch = new PropertyWatch(this, role, (SlotRole was, SlotRole now) -> {
            if (was != null) removeClass(was.className());
            if (now != null) addClass(now.className());
        });
        role.changed.connect((was, now) -> notifyStateChanged());
        whileConnected(watch::start);
        onMouseDown.subscribe((el, e) -> onPressed.emit(e.getButtonId()), false, true);
    }

    /** What it is to a recipe viewer; {@link SlotRole#PLAIN} by default. */
    public Property<SlotRole> role() {
        return role;
    }

    /** The container slot it shows, from {@code CgContainers}; null for a slot no menu backs. */
    @Nullable
    public CgContainers.Slot slotModel() {
        return model;
    }

    /** Gives it the container slot it shows. {@code ContainerSlots} does; a caller rarely does. */
    public ItemSlot slotModel(@Nullable CgContainers.Slot slot) {
        boolean enabledBefore = isEnabled();
        model = slot;
        empty.texture(slot == null ? null : slot.layout().emptyIcon());
        if (enabledBefore != isEnabled()) notifyStateChanged();
        return this;
    }

    @Override
    public boolean isEnabled() {
        CgContainers.Slot m = model;
        return super.isEnabled() && (m == null || m.canTake() || m.kind() != SlotKind.RESULT);
    }

    // The empty slot's picture, as vanilla's renderSlot draws it: the texture whole, while the slot shows nothing
    private final class EmptyIcon extends UIElement {

        @Nullable
        private String texture;
        @Nullable
        private CgBrush brush;

        void texture(@Nullable String path) {
            if (Objects.equals(path, texture)) return;
            texture = path;
            brush = path == null ? null : CgBrush.texture(path).sampler(CgSampler.NEAREST_CLAMP);
            repaint();
        }

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            CgBrush b = brush;
            CgIngredient shown = items().get();
            if (b == null || (shown != null && !shown.isEmpty())) return;
            ctx.canvas().image(b, 0f, 0f, box.width(), box.height());
        }
    }
}
