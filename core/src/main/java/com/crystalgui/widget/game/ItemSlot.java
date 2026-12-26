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
import com.crystalgui.ui.contract.PropertyWatch;
import com.crystalgui.core.signal.Connection;

/**
 * A slot, as vanilla's: its background, a white wash under the pointer, the item with its count, and Minecraft's
 * tooltip. {@code new ItemSlot()} needs nothing else.
 *
 * <pre>{@code
 * ItemSlot fuel = new ItemSlot();
 * fuel.bind(ItemView.ITEMS, furnace.fuel.map(CgIngredient::of));   // shows it
 * fuel.onPressed.connect(button -> ...);          // what was clicked; the slot moves nothing itself
 *
 * ItemSlot input = new ItemSlot(CgIngredient.tag("#minecraft:planks"));
 * input.chance().set(0.25f);
 * input.addClass("fuel");                          // what it is for is the mod's: style it by its own class
 * }</pre>
 *
 * <ul>
 *   <li><b>A slot never moves an item.</b> A bound one shows and reports presses; real items move only through a
 *       container's slots ({@code ContainerSlots}), where the server stays the authority.</li>
 *   <li>Part {@code highlight} is the pointer's wash.</li>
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

    /** {@code .cgui}'s {@code bind}: which of a mod's container's slots it is, by group and offset ({@code input:0}). */
    public static final State<ItemSlot, String> BIND = State.<ItemSlot, String>of("bind", StateTypes.STRING,
            s -> s.bind().get(), (s, name) -> s.bind().set(name), "").omittedWhen("")
            .describedAs("Which of a mod's container's slots it is, by group and offset: input:0.");
    /** {@code .cgui}'s {@code slot}: which of the open menu's slots it is, by index; -1 for none. */
    public static final State<ItemSlot, Integer> SLOT = State.<ItemSlot, Integer>of("slot", StateTypes.INT,
            s -> s.slot().get(), (s, index) -> s.slot().set(index), -1).omittedWhen(-1)
            .describedAs("Which of the menu's slots it is, by index: a container screen binds it to that slot.");

    public static final WidgetContract<ItemSlot> CONTRACT = WidgetContracts.register(
            WidgetContract.of(ItemSlot.class, "itemslot")
                    .state(ItemView.<ItemSlot>itemsState()).state(ItemView.<ItemSlot>overlayState())
                    .state(ItemView.<ItemSlot>chanceState()).state(ItemView.<ItemSlot>amountState())
                    .state(ItemView.<ItemSlot>tooltipState()).state(BIND).state(SLOT)
                    .build());

    /** A press on it, with the mouse button. */
    public final Signal.Value<Integer> onPressed = new Signal.Value<>();

    private final Property<String> bind = Property.of("");
    private final Property<Integer> slot = Property.of(-1);
    private final EmptyIcon empty = new EmptyIcon();
    @Nullable
    private CgContainers.Slot model;

    @Override
    public Name webDefaultsFor() {
        return NAME;
    }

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
        bind.changed.connect((was, now) -> notifyStateChanged());
        slot.changed.connect((was, now) -> notifyStateChanged());
        onMouseDown.connect(e -> onPressed.emit(e.getButtonId()));
        // A SLOT THAT NAMES ONE joins its application's menu as it joins the tree: any page, any dialog
        whileConnected(() -> {
            String named = bind.get();
            Integer index = slot.get();
            if ((named == null || named.isEmpty()) && (index == null || index < 0)) return Connection.DISCONNECTED;
            ContainerSlots slots = ContainerSlots.scoped(this);
            if (slots != null) slots.join(this);
            return Connection.DISCONNECTED;
        });
    }

    /**
     * Makes it the slot named {@code group:offset} of its application's container: bound as it joins the tree, on any
     * page or dialog.
     *
     * <pre>{@code
     * new ItemSlot().bind("stock:0");
     * }</pre>
     */
    public ItemSlot bind(String name) {
        bind.set(name);
        return this;
    }

    /**
     * Which of a mod's container's slots it is, as {@code group:offset} ({@code ContainerType}); empty for none. A
     * container screen binds it to that slot once the menu says where the group is.
     */
    public Property<String> bind() {
        return bind;
    }

    /**
     * Which of the open menu's slots it is, by index; -1 for none. A document's slot says it, and
     * {@link ContainerSlots#bind} binds it to that slot.
     */
    public Property<Integer> slot() {
        return slot;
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

        /** Repainted by {@link #texture} and by the slot's items moving (its watch): a kept layer can hold it. */
        @Override
        public boolean paintsDynamically() {
            return false;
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
