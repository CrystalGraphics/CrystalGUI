package com.crystalgui.widget.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import java.util.WeakHashMap;
import javax.annotation.Nullable;

import org.joml.Vector4f;

import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.ContainerMirror;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgraphics.mc.item.CgIngredient;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.container.ContainerType;
import com.crystalgui.core.property.Property;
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
import com.crystalgui.application.AppContext;
import com.crystalgui.core.CrystalGuiCore;

/**
 * Every slot of an open menu over one {@link ContainerView}: each shows what the game says it holds, and every press,
 * drag and key on any of them goes through the view's one {@link ContainerInteraction}, so the server sees vanilla's
 * traffic and stays the authority.
 *
 * <pre>{@code
 * new ItemSlot().bind("input:0");                        // a container application's page: joins its slots itself
 *
 * ContainerSlots slots = ContainerSlots.scoped(machine);  // or by hand, in a page of the application
 * machine.append(slots.slot(0), slots.slot(1));
 * inventory.append(slots.playerInventory());              // rows and hotbar: parts `row`, `hotbar`
 * document.append(slots.carried());                       // the stack on the pointer, in the top layer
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

    public static final String PLAYER_INVENTORY_CLASS = "player-inventory", CARRIED_CLASS = "carried-item";
    /** On a slot while it shows its share of a drag. */
    public static final String DRAG_SHARE_STATE = "drag-share";
    public static final String ROW_PART = "row", HOTBAR_PART = "hotbar";

    private final ContainerView view;
    private final ContainerInteraction input;
    /** Slots made or adopted so far, by menu index; an ItemSlot among them shows its stack itself. */
    private final Map<Integer, UIElement> slots = new TreeMap<>();
    private final Map<UIElement, Integer> indexOf = new IdentityHashMap<>();
    /** Each asked-for slot's stack, for an element that shows it its own way. */
    private final Map<Integer, Property<CgItemStack>> stacks = new HashMap<>();
    /** Slots named {@code group:offset}, bound once the menu says where each group is. */
    private final Map<UIElement, String> named = new LinkedHashMap<>();
    /** Slots whose presses are their owner's: vanilla's gestures off. */
    private final Set<Integer> ownGestures = new HashSet<>();
    private final ItemView carried = new ItemView();
    @Nullable
    private UIElement panel;
    @Nullable
    private UIElement playerInventory;
    @Nullable
    private CgContainers.Menu menu;
    private volatile int hovered = ContainerInteraction.NONE;
    /** Each menu slot's place from the panel's corner in device pixels, x, y, NaN for none: published each frame. */
    private volatile float[] places;
    /** The panel's size in device pixels, published each frame; null with no panel laid out. */
    private volatile float[] panelSize;
    /** Names already reported as no slot of their container. */
    private final Set<String> reported = new HashSet<>();
    /** Each application's slots, by its document: what the host's container screen reads. */
    private static final Map<UIDocument, ContainerSlots> BY_DOCUMENT = Collections.synchronizedMap(new WeakHashMap<>());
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
            document.scheduler().every(carried, (delta, self) -> { if (!followPointer()) self.disconnect(); });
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

    /**
     * The slots of {@code element}'s application: one for each application, over the player's menu, made the first time
     * a slot of it joins the tree. Null outside an application. On the document.
     *
     * <pre>{@code
     * ContainerSlots slots = ContainerSlots.scoped(this);       // in a page of a container application
     * slots.stack(3).changed.connect((was, now) -> gem.setText(now.name()));
     * }</pre>
     */
    @Nullable
    public static ContainerSlots scoped(UIElement element) {
        AppContext app = AppContext.of(element);
        UIDocument document = element.document();
        if (app == null || document == null) return null;
        ContainerSlots known = BY_DOCUMENT.get(document);
        if (known != null) return known;
        UIElement root = element;
        while (root.parentElement() != null) root = root.parentElement();
        ContainerSlots made = of(ContainerView.of(root, app.kind().menuType())).panel(root);
        BY_DOCUMENT.put(document, made);
        document.scheduler().afterLayout(root, delta -> {
            made.publish();
        });
        return made;
    }

    /** The slots of the application in {@code document}, as last laid out; null for none. Any thread. */
    @Nullable
    public static ContainerSlots of(UIDocument document) {
        return BY_DOCUMENT.get(document);
    }

    /** A slot joining the tree: bound by its index or its name, as it says. */
    public void join(ItemSlot slot) {
        if (indexOf.containsKey(slot) || named.containsKey(slot)) return;
        Integer index = slot.slot().get();
        String name = slot.bind().get();
        if (index != null && index >= 0) {
            if (!slots.containsKey(index)) adopt(index, slot);
        } else if (name != null && !name.isEmpty()) {
            bind(slot, name);
        }
    }

    /** The panel's size, then each menu slot's place from its corner, in device pixels: what the host's screen reads. */
    private void publish() {
        UIElement shown = panel;
        Box box = shown == null ? null : shown.box();
        if (box == null) {
            panelSize = null;
            return;
        }
        CgContainers.Menu now = menu;
        int count = now == null ? 0 : now.slots().size();
        float[] out = new float[count * 2];
        Arrays.fill(out, Float.NaN);
        for (Map.Entry<Integer, UIElement> e : slots.entrySet()) {
            Box at = e.getValue().box();
            if (at == null || e.getKey() >= count) continue;
            out[e.getKey() * 2] = at.worldX() - box.worldX();
            out[e.getKey() * 2 + 1] = at.worldY() - box.worldY();
        }
        places = out;
        panelSize = new float[] {box.width() * box.zoom(), box.height() * box.zoom()};
    }

    /** Each menu slot's place from the panel's corner in device pixels, x, y, NaN for none; null before a layout. Any thread. */
    @Nullable
    public float[] places() {
        return places;
    }

    /** The panel's width and height in device pixels; null before a layout. Any thread. */
    @Nullable
    public float[] panelSize() {
        return panelSize;
    }

    /** The screen's panel: a press on it between slots is nothing, one beyond it a click outside the menu. */
    public ContainerSlots panel(@Nullable UIElement panel) {
        this.panel = panel;
        return this;
    }

    /** The slot at {@code index} of the menu, made once. */
    public ItemSlot slot(int index) {
        UIElement slot = slots.get(index);
        if (slot == null) return adopt(index, new ItemSlot());
        if (slot instanceof ItemSlot s) return s;
        throw new IllegalStateException("slot " + index + " is bound to an element that is not an ItemSlot");
    }

    /**
     * Makes {@code element} menu slot {@code index}: any element, its presses the slot's and its stack
     * {@link #stack}'s, to show as it likes. An {@link ItemSlot} shows its own.
     *
     * <pre>{@code
     * UIElement gem = new UIElement().addClass("socket");
     * slots.bind(gem, 3);
     * slots.stack(3).changed.connect((was, now) -> gem.setText(now.name()));
     * }</pre>
     */
    public ContainerSlots bind(UIElement element, int index) {
        if (index < 0) throw new IllegalArgumentException("slot " + index);
        adopt(index, element);
        return this;
    }

    /**
     * Makes {@code element} the slot named {@code group:offset} ({@code input:0}) of a mod's container
     * ({@code ContainerType}), bound once the menu is open and says where its groups are.
     */
    public ContainerSlots bind(UIElement element, String name) {
        int colon = name.lastIndexOf(':');
        if (colon <= 0 || colon == name.length() - 1) throw new IllegalArgumentException("a slot name is group:offset, not " + name);
        named.put(element, name);
        CgContainers.Menu now = menu;
        if (now != null) bindNamed(now);
        return this;
    }

    /** Menu slot {@code index}'s stack, as the game holds it; empty while no menu is open. On the document. */
    public Property<CgItemStack> stack(int index) {
        return stacks.computeIfAbsent(index, i -> {
            CgContainers.Menu now = menu;
            return Property.of(now != null && i < now.slots().size() ? now.slot(i).stack() : CgItemStack.EMPTY);
        });
    }

    /**
     * Whether vanilla's gestures run on menu slot {@code index}: off, its presses and keys are its owner's, who sends
     * what they mean with {@link ContainerView#act}.
     */
    public ContainerSlots gestures(int index, boolean on) {
        if (on) ownGestures.remove(index);
        else ownGestures.add(index);
        return this;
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
            if (!(e instanceof ItemSlot s) || indexOf.containsKey(s) || named.containsKey(s)) continue;
            Integer index = s.slot().get();
            String name = s.bind().get();
            if (index != null && index >= 0) {
                if (!slots.containsKey(index)) adopt(index, s);
            } else if (name != null && !name.isEmpty()) {
                bind(s, name);
            }
        }
        return this;
    }

    // Named slots onto the open menu's: a name that is not one, or a container slot no name reaches, fails here
    private void bindNamed(CgContainers.Menu now) {
        if (named.isEmpty()) return;
        ContainerType type = ContainerType.get(now.type());
        if (type == null) throw new IllegalStateException("slots named " + named.values() + " need a ContainerType; menu " + now.type() + " has none");
        ContainerType.Layout layout = type.layout(now.slots().size());
        if (layout == null) throw new IllegalStateException(now.type() + " has " + now.slots().size() + " slots, which is no layout of its type");
        for (Map.Entry<UIElement, String> e : named.entrySet()) {
            String name = e.getValue();
            int colon = name.lastIndexOf(':');
            int index;
            try {
                index = layout.slot(name.substring(0, colon), Integer.parseInt(name.substring(colon + 1)));
            } catch (NumberFormatException notAnOffset) {
                index = -1;
            }
            // REPORTED ONCE: a page may name a group its container lacks, and shows the slot empty
            if (index < 0) {
                if (reported.add(name)) CrystalGuiCore.LOGGER.warn("[cgui] '{}' is no slot of {}: it shows empty", name, type.id());
                continue;
            }
            if (!slots.containsKey(index)) adopt(index, e.getKey());
        }
        named.clear();
    }

    // One slot of the menu's, made here or a document's: its pointer tracked, its stack shown
    private <E extends UIElement> E adopt(int index, E made) {
        slots.put(index, made);
        indexOf.put(made, index);
        made.onMouseEnter.connect(e -> hovered = index);
        made.onMouseLeave.connect(e -> {
            if (hovered == index) hovered = ContainerInteraction.NONE;
        });
        made.whileConnected(() -> {
            listen(made.document());
            return this::unlisten;
        });
        CgContainers.Menu shown = menu;
        if (shown != null && index < shown.slots().size()) show(index, shown.slot(index));
        return made;
    }

    /**
     * The player's inventory as vanilla lays it: three rows of nine (part {@code row}), then the hotbar (part
     * {@code hotbar}). Filled when the menu says which of its slots they are.
     */
    public UIElement playerInventory() {
        if (playerInventory != null) return playerInventory;
        UIElement inventory = new UIElement().addClass(PLAYER_INVENTORY_CLASS);
        // The built-in rules ask for it, so an app's own element of that class takes none of them
        inventory.setState("container-slots", true);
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

    /** The menu slot under the pointer; {@link ContainerInteraction#NONE} for none. Any thread. */
    public int hovered() {
        return hovered;
    }

    /** The panel set with {@link #panel(UIElement)}; null for none. */
    @Nullable
    public UIElement panel() {
        return panel;
    }

    public int slotCount() {
        CgContainers.Menu now = menu;
        return now == null ? 0 : now.slots().size();
    }

    /** The element that is menu slot {@code index}; null for one not made. */
    @Nullable
    public UIElement slotElement(int index) {
        return slots.get(index);
    }

    /** A mod's own menu ({@code ContainerType}): its slots are placed where these elements are. */
    public boolean placesSlots() {
        CgContainers.Menu now = menu;
        return now != null && ContainerType.get(now.type()) != null;
    }

    /** The view its slots show. */
    public ContainerView view() {
        return view;
    }

    // ── The game's side ─────────────────────────────────────────────────────────────────────────────

    private void update(ContainerMirror.Update update) {
        if (update.closed()) {
            menu = null;
            for (int i : slots.keySet()) show(i, null);
            for (Property<CgItemStack> stack : stacks.values()) stack.set(CgItemStack.EMPTY);
            carried.items().set(CgIngredient.EMPTY);
            return;
        }
        CgContainers.Menu now = update.menu();
        if (now == null) return;
        boolean first = menu == null || update.opened();
        menu = now;
        if (first) {
            bindNamed(now);
            for (int i : slots.keySet()) show(i, i < now.slots().size() ? now.slot(i) : null);
            for (Map.Entry<Integer, Property<CgItemStack>> e : stacks.entrySet()) {
                e.getValue().set(e.getKey() < now.slots().size() ? now.slot(e.getKey()).stack() : CgItemStack.EMPTY);
            }
            if (playerInventory != null) fillPlayerInventory(now);
        } else {
            for (int i : update.slots()) if (i < now.slots().size()) show(i, now.slot(i));
        }
        if (first || update.carried()) {
            CgItemStack held = now.carried();
            carried.items().set(held.isEmpty() ? CgIngredient.EMPTY : CgIngredient.of(held));
            // Vanilla shows no slot's tooltip while something is carried
            ItemView.TooltipStyle tips = held.isEmpty() ? ItemView.TooltipStyle.MINECRAFT : ItemView.TooltipStyle.NONE;
            for (UIElement e : slots.values()) if (e instanceof ItemSlot s) s.tooltip().set(tips);
        }
        preview();
    }

    // Slot index as the game holds it: in its element, and in its stack property where one was asked for
    private void show(int index, @Nullable CgContainers.Slot model) {
        if (slots.get(index) instanceof ItemSlot s) show(s, model);
        Property<CgItemStack> stack = stacks.get(index);
        if (stack != null) stack.set(model == null ? CgItemStack.EMPTY : model.stack());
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
                document.onMouseDown.connect(e -> {
                    int slot = slotAt(e.getTarget());
                    if (ownGestures.contains(slot)) return;
                    input.press(slot, e.getButtonId(), shift());
                    preview();
                }),
                document.onMouseUp.connect(e -> {
                    int slot = slotAt(e.getTarget());
                    if (ownGestures.contains(slot)) return;
                    input.release(slot, e.getButtonId(), shift());
                    preview();
                }),
                document.onMouseMove.connect(e -> {
                    int slot = slotAt(e.getTarget());
                    if (ownGestures.contains(slot)) return;
                    input.move(slot);
                    preview();
                }),
                // A key a slot acted on is handled: left unhandled, it reaches the host's screen, which acts on it again
                document.onKeyDown.connect(e -> {
                    if (key(e.getKeyCode())) e.preventDefault();
                }),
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
            if (!(slots.get(i) instanceof ItemSlot s)) continue;
            s.setState(DRAG_SHARE_STATE, false);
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
            if (!(slots.get(i) instanceof ItemSlot s)) continue;
            s.items().set(CgIngredient.of(held.withCount(count)));
            s.countText().set(text);
            s.setState(DRAG_SHARE_STATE, true);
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

    /** Whether the key acted on the hovered slot. */
    private boolean key(int key) {
        UIDocument document = listening;
        if (document == null || ownGestures.contains(hovered)) return false;
        if (key >= CgKeyCodes.KEY_1 && key <= CgKeyCodes.KEY_9) return input.hotbarKey(hovered, key - CgKeyCodes.KEY_1);
        if (key == CgKeyCodes.KEY_F) return input.offhandKey(hovered);
        if (key == CgKeyCodes.KEY_Q) return input.dropKey(hovered, CgModifiers.hasCtrl(document.input().modifiers()));
        return false;
    }

    private boolean shift() {
        UIDocument document = listening;
        return document != null && CgModifiers.hasShift(document.input().modifiers());
    }

    /** The menu slot under {@code target}; nothing on the panel between slots; outside the menu beyond it. */
    private int slotAt(@Nullable EventTarget target) {
        for (UIElement e = target instanceof UIElement ? (UIElement) target : null; e != null; e = e.parentElement()) {
            Integer index = indexOf.get(e);
            if (index != null) return index;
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
