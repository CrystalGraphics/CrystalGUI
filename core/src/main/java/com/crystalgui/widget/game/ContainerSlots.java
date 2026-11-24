package com.crystalgui.widget.game;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import javax.annotation.Nullable;

import org.joml.Vector4f;

import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.ContainerMirror;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgraphics.mc.item.CgIngredient;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.screen.ContainerInteraction;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.EventTarget;

/**
 * Every slot of an open menu over one {@link ContainerView}: each shows what the game says it holds, and every press,
 * drag and key on any of them goes through the view's one {@link ContainerInteraction}, so the server sees vanilla's
 * traffic and stays the authority.
 *
 * <pre>{@code
 * ScreenKind.of("mymod:crusher", screen -> {
 *     ContainerSlots slots = ContainerSlots.of(ContainerView.of(screen)).panel(machine);
 *     machine.append(slots.slot(0), slots.slot(1));
 *     inventory.append(slots.playerInventory());          // rows and hotbar: parts `row`, `hotbar`
 *     screen.document().append(slots.carried());           // the stack on the pointer, in the top layer
 * });
 * }</pre>
 *
 * <ul>
 *   <li>A slot never writes a stack or sends a click itself: the mirror's deltas update it.</li>
 *   <li>A press on the {@link #panel} between slots is nothing; anywhere else outside a slot it is a click outside
 *       the menu, which drops what the pointer carries, as vanilla's.</li>
 *   <li>Number keys, F and Q act on the slot under the pointer. Slot tooltips hide while something is carried.</li>
 *   <li>Each slot knows its slot model ({@link ItemSlot#slotModel}); a result that cannot be taken is
 *       {@code :disabled}.</li>
 * </ul>
 */
public final class ContainerSlots {

    public static final String PLAYER_INVENTORY_CLASS = "__player-inventory__", CARRIED_CLASS = "__carried__";
    /** A slot showing its share of a drag. */
    public static final String DRAG_CLASS = "__drag__";
    public static final String ROW_PART = "row", HOTBAR_PART = "hotbar";

    private final ContainerView view;
    private final ContainerInteraction input;
    /** Slots made so far, by menu index. */
    private final Map<Integer, ItemSlot> slots = new TreeMap<>();
    private final Map<ItemSlot, Integer> indexOf = new IdentityHashMap<>();
    private final ItemView carried = new ItemView();
    @Nullable
    private UIElement panel;
    @Nullable
    private UIElement playerInventory;
    @Nullable
    private CgContainers.Menu menu;
    private int hovered = ContainerInteraction.NONE;
    /** The document whose pointer and keys it listens to, and how many of its slots are there. */
    @Nullable
    private UIDocument listening;
    private Connection[] listeners = {};
    private int connectedSlots;
    /** Slots showing a drag's share now. */
    private final List<Integer> previewing = new ArrayList<>();

    private ContainerSlots(ContainerView view) {
        this.view = Objects.requireNonNull(view, "view");
        this.input = view.interaction();
        carried.addClass(CARRIED_CLASS);
        carried.tooltip().set(ItemView.TooltipStyle.NONE);
        carried.setHitTest(false);
        carried.onConnected(() -> {
            UIDocument document = carried.document();
            if (document == null) return;
            document.promote(carried);
            document.animation().every(carried, delta -> followPointer());
        });
        view.onUpdate.connect(this::update);
        // A view that already holds a menu (a preview, or one made late) shows it at once
        CgContainers.Menu now = view.menu();
        if (now != null) update(new ContainerMirror.Update(now, true, false, new int[0], true, true));
    }

    /** Every slot of {@code view}'s menu, made as they are asked for. On the document. */
    public static ContainerSlots of(ContainerView view) {
        return new ContainerSlots(view);
    }

    /** The screen's panel: a press on it between slots is nothing, one beyond it a click outside the menu. */
    public ContainerSlots panel(@Nullable UIElement panel) {
        this.panel = panel;
        return this;
    }

    /** The slot at {@code index} of the menu, made once. */
    public ItemSlot slot(int index) {
        ItemSlot slot = slots.get(index);
        return slot != null ? slot : adopt(index, new ItemSlot());
    }

    /**
     * Binds every slot under {@code root} that names one ({@link ItemSlot#slot}, a document's {@code slot}) to that slot
     * of the menu: what a container screen built in the UI Builder is bound by. A slot bound already keeps its own.
     *
     * <pre>{@code
     * UIElement furnace = UiTemplates.load("mymod:screens/furnace").inflateInto(screen.root());
     * ContainerSlots.of(ContainerView.of(screen)).panel(furnace).bind(furnace);
     * }</pre>
     */
    public ContainerSlots bind(UIElement root) {
        for (UIElement e : root.querySelectorAll("*")) {
            if (!(e instanceof ItemSlot s)) continue;
            Integer index = s.slot().get();
            if (index != null && index >= 0 && !slots.containsKey(index)) adopt(index, s);
        }
        return this;
    }

    // One slot of the menu's, made here or a document's: its pointer tracked, its stack shown
    private ItemSlot adopt(int index, ItemSlot made) {
        slots.put(index, made);
        indexOf.put(made, index);
        made.onMouseEnter.subscribe((el, e) -> hovered = index, false, true);
        made.onMouseLeave.subscribe((el, e) -> {
            if (hovered == index) hovered = ContainerInteraction.NONE;
        }, false, true);
        made.whileConnected(() -> {
            listen(made.document());
            return this::unlisten;
        });
        CgContainers.Menu shown = menu;
        if (shown != null && index < shown.slots().size()) show(made, shown.slot(index));
        return made;
    }

    /**
     * The player's inventory as vanilla lays it: three rows of nine (part {@code row}), then the hotbar (part
     * {@code hotbar}). Filled when the menu says which of its slots they are.
     */
    public UIElement playerInventory() {
        if (playerInventory != null) return playerInventory;
        UIElement inventory = new UIElement().addClass(PLAYER_INVENTORY_CLASS);
        ShadowRoot shadow = inventory.attachShadow();
        for (int r = 0; r < 4; r++) {
            UIElement line = new UIElement();
            line.set(Attribute.PART, r < 3 ? ROW_PART : HOTBAR_PART);
            shadow.append(line);
        }
        playerInventory = inventory;
        if (menu != null) fillPlayerInventory(menu);
        return inventory;
    }

    /** What the pointer carries, drawn at it in the top layer; append it to the document. */
    public ItemView carried() {
        return carried;
    }

    /** The menu slot under the pointer; {@link ContainerInteraction#NONE} for none. On the document. */
    public int hovered() {
        return hovered;
    }

    /** The view its slots show. */
    public ContainerView view() {
        return view;
    }

    // ── The game's side ─────────────────────────────────────────────────────────────────────────────

    private void update(ContainerMirror.Update update) {
        if (update.closed()) {
            menu = null;
            for (ItemSlot s : slots.values()) show(s, null);
            carried.items().set(CgIngredient.EMPTY);
            return;
        }
        CgContainers.Menu now = update.menu();
        if (now == null) return;
        boolean first = menu == null || update.opened();
        menu = now;
        if (first) {
            for (Map.Entry<Integer, ItemSlot> e : slots.entrySet()) {
                show(e.getValue(), e.getKey() < now.slots().size() ? now.slot(e.getKey()) : null);
            }
            if (playerInventory != null) fillPlayerInventory(now);
        } else {
            for (int i : update.slots()) {
                ItemSlot s = slots.get(i);
                if (s != null && i < now.slots().size()) show(s, now.slot(i));
            }
        }
        if (first || update.carried()) {
            CgItemStack held = now.carried();
            carried.items().set(held.isEmpty() ? CgIngredient.EMPTY : CgIngredient.of(held));
            // Vanilla shows no slot's tooltip while something is carried
            ItemView.TooltipStyle tips = held.isEmpty() ? ItemView.TooltipStyle.MINECRAFT : ItemView.TooltipStyle.NONE;
            for (ItemSlot s : slots.values()) s.tooltip().set(tips);
        }
        preview();
    }

    private static void show(ItemSlot slot, @Nullable CgContainers.Slot model) {
        slot.slotModel(model);
        CgItemStack stack = model == null ? CgItemStack.EMPTY : model.stack();
        slot.items().set(stack.isEmpty() ? CgIngredient.EMPTY : CgIngredient.of(stack));
    }

    private void fillPlayerInventory(CgContainers.Menu now) {
        UIElement inventory = playerInventory;
        if (inventory == null || inventory.shadowRoot() == null) return;
        UIElement[] lines = inventory.shadowRoot().children().toArray(new UIElement[0]);
        for (UIElement line : lines) line.removeAll();
        int main = 0;
        for (CgContainers.Slot s : now.slots()) {
            if (s.kind() == SlotKind.INVENTORY && main < 27) lines[main++ / 9].append(slot(s.index()));
            else if (s.kind() == SlotKind.HOTBAR) lines[3].append(slot(s.index()));
        }
    }

    // ── The player's side ───────────────────────────────────────────────────────────────────────────

    // One set of listeners on the slots' document, held while any of its slots is there
    private void listen(@Nullable UIDocument document) {
        connectedSlots++;
        if (document == null || document == listening) return;
        for (Connection c : listeners) c.disconnect();
        listening = document;
        listeners = new Connection[] {
                document.onMouseDown.subscribe((el, e) -> {
                    input.press(slotAt(e.getTarget()), e.getButtonId(), shift());
                    preview();
                }, false, true),
                document.onMouseUp.subscribe((el, e) -> {
                    input.release(slotAt(e.getTarget()), e.getButtonId(), shift());
                    preview();
                }, false, true),
                document.onMouseMove.subscribe((el, e) -> {
                    input.move(slotAt(e.getTarget()));
                    preview();
                }, false, true),
                document.onKeyDown.subscribe((el, e) -> key(e.getKeyCode()), false, true),
        };
    }

    /**
     * A drag's preview, ported from vanilla's {@code AbstractContainerScreen.renderSlot} and
     * {@code recalculateQuickCraftRemaining} (1.20.1): past one slot, each crossed slot shows what it would hold, washed
     * under its item, a count capped at the limit in yellow; the pointer shows what is left.
     */
    private void preview() {
        // Every pointer move asks: nothing shown and nothing to show costs nothing
        if (previewing.isEmpty() && (!input.dragging() || input.dragSlots().size() < 2)) return;
        CgContainers.Menu now = menu;
        for (int i : previewing) {
            ItemSlot s = slots.get(i);
            if (s == null) continue;
            s.removeClass(DRAG_CLASS);
            s.countText().set(null);
            show(s, now != null && i < now.slots().size() ? now.slot(i) : null);
        }
        previewing.clear();
        carried.countText().set(null);
        CgItemStack held = now == null ? CgItemStack.EMPTY : now.carried();
        List<Integer> drag = input.dragSlots();
        if (now == null || held.isEmpty() || !input.dragging() || drag.size() < 2) {
            carried.items().set(held.isEmpty() ? CgIngredient.EMPTY : CgIngredient.of(held));
            return;
        }
        int left = held.count();
        for (int i : drag) {
            CgContainers.Slot slot = now.slot(i);
            // Slot.getMaxStackSize(stack): the slot's limit and the item's, the smaller; a stack not read from the game has none
            int limit = held.maxStackSize() > 0 ? Math.min(slot.layout().maxStack(), held.maxStackSize()) : slot.layout().maxStack();
            int had = slot.stack().isEmpty() ? 0 : slot.stack().count();
            int count = share(drag.size(), input.dragType(), held.count(), limit) + had;
            String text = null;
            if (count > limit) {
                count = limit;
                text = "§e" + limit;
            }
            left -= count - had;
            ItemSlot s = slots.get(i);
            if (s == null) continue;
            s.items().set(CgIngredient.of(held.withCount(count)));
            s.countText().set(text);
            s.addClass(DRAG_CLASS);
            previewing.add(i);
        }
        // Vanilla draws nothing on the pointer once the drag has shared it all
        carried.items().set(left > 0 ? CgIngredient.of(held.withCount(left)) : CgIngredient.EMPTY);
    }

    // AbstractContainerMenu.getQuickCraftPlaceCount
    private static int share(int slotCount, int type, int count, int limit) {
        return switch (type) {
            case 0 -> count / slotCount;
            case 1 -> 1;
            default -> limit;
        };
    }

    private void unlisten() {
        if (--connectedSlots > 0) return;
        for (Connection c : listeners) c.disconnect();
        listeners = new Connection[] {};
        listening = null;
    }

    private void key(int key) {
        UIDocument document = listening;
        if (document == null) return;
        if (key >= CgKeyCodes.KEY_1 && key <= CgKeyCodes.KEY_9) input.hotbarKey(hovered, key - CgKeyCodes.KEY_1);
        else if (key == CgKeyCodes.KEY_F) input.offhandKey(hovered);
        else if (key == CgKeyCodes.KEY_Q) input.dropKey(hovered, CgModifiers.hasCtrl(document.input().modifiers()));
    }

    private boolean shift() {
        UIDocument document = listening;
        return document != null && CgModifiers.hasShift(document.input().modifiers());
    }

    /** The menu slot under {@code target}; nothing on the panel between slots; outside the menu beyond it. */
    private int slotAt(@Nullable EventTarget target) {
        for (UIElement e = target instanceof UIElement ? (UIElement) target : null; e != null; e = e.parentElement()) {
            if (e instanceof ItemSlot s) {
                Integer index = indexOf.get(s);
                if (index != null) return index;
            }
            if (e == panel) return ContainerInteraction.NONE;
        }
        return panel == null ? ContainerInteraction.NONE : CgContainers.OUTSIDE;
    }

    // Each frame: the carried stack centred on the pointer, as vanilla draws it
    private boolean followPointer() {
        UIDocument document = carried.document();
        Box box = carried.box();
        Box host = box == null ? null : box.host();
        if (document == null || host == null) return true;
        Vector4f p = new Vector4f(document.input().pointer().x(), document.input().pointer().y(), 0f, 1f)
                .mul(host.worldToLocal());
        // Both in the host's CSS pixels
        box.setTransform(Transform.translate(p.x - box.width() / 2f, p.y - box.height() / 2f));
        return true;
    }
}
