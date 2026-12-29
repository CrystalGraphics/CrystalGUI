package com.crystalgui.ui.dom;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.PseudoClasses;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * A composite's own tree: its parts, hung off a {@linkplain #host() host} rather than under it.
 *
 * <p>Never a light child (its {@code parent()} is null; {@link #host()} is the way up), never
 * described by the codec, never observed by the mirror, never reached by a selector from outside —
 * a rule outside matches nothing in here, and a part is exposed for theming by name through
 * {@code ::part()} (spike S2). Inherited style still crosses the boundary, as it does on the web.
 * Content the host is given as light children appears inside this tree wherever a {@link UISlot} takes
 * it; a light child no slot takes is not rendered at all.</p>
 *
 * <p>Slot assignment is recomputed at the end of any mutation that could have moved it — a change to
 * the host's light children, a slot appearing, disappearing or being renamed in here, a child's
 * {@code slot} attribute — and a slot whose assigned nodes changed hears {@code slotChanged()} with the
 * other lifecycle callbacks, after the mutation. A detached tree assigns lazily on the first read.</p>
 *
 * <p>Focus: a shadow tree is its own navigation scope, and {@link #delegatesFocus()} says whether
 * focusing the host focuses the first focusable thing inside instead — the composite's answer to
 * "a focusable container is a wall".</p>
 */
public final class ShadowRoot extends UINode {

    /**
     * <b>The HOST, because a shadow root has no parent and the walk must still get out.</b>
     *
     * <p>{@code commandParent()} is the step {@code DataContext} and the keymap resolver take
     * outward from wherever a gesture landed, and {@code UIElement}'s answer is {@code parent()} --
     * which is null here by design ({@link #host()} is the way up). So the walk stopped at the
     * boundary: a command invoked from inside ANY composite -- which is every widget with a shadow
     * tree -- resolved against nothing, and a {@code DataKey} its host answers came back null with
     * nothing reporting it. Encapsulation is about which RULES match a node, never about which
     * questions it may ask outward.</p>
     */
    @Override
    public com.crystalgui.ui.input.keymap.KeymapScope commandParent() {
        return host();
    }

    /** A shadow root: never a light child, never described, never styled from outside. */
    public static final Name NAME = Name.of("shadow-root");

    private final UIElement host;
    private final boolean delegatesFocus;

    private boolean slotsDirty = true;
    private List<UISlot> slots = List.of();

    /** Every animation on the elements in here, in tree order: the web's {@code shadowRoot.getAnimations()}. */
    public List<Animation> getAnimations() {
        List<Animation> out = new ArrayList<>();
        for (UINode child : children()) {
            if (child instanceof UIElement element) out.addAll(element.getAnimations(true));
        }
        out.sort(Animation.COMPOSITE_ORDER);
        return out;
    }

    ShadowRoot(UIElement host, boolean delegatesFocus) {
        super(NAME);
        this.host = host;
        this.delegatesFocus = delegatesFocus;
        this.inShadow = true;
    }

    public UIElement host() {
        return host;
    }

    public boolean delegatesFocus() {
        return delegatesFocus;
    }

    /** The shadow root is transparent in the flat tree; its children's composed parent is the host. */
    @Override
    @Nullable
    public UIElement composedParent() {
        return host;
    }

    /** The slots in this tree, in tree order, as of the last assignment. */
    public List<UISlot> slots() {
        ensureAssigned();
        return slots;
    }

    /** The slot named {@code name} ({@code ""} for the default slot), or null. */
    @Nullable
    public UISlot slot(String name) {
        for (UISlot slot : slots()) {
            if (slot.slotName().equals(name)) return slot;
        }
        return null;
    }

    void markSlotsDirty() {
        slotsDirty = true;
        inheritanceMoved();
        UIDocument doc = document;
        if (doc != null) doc.slotsDirty(this);
    }

    void ensureAssigned() {
        if (slotsDirty) assign();
    }

    private void assign() {
        slotsDirty = false;
        List<UISlot> found = new ArrayList<>();
        collectSlots(this, found);

        Map<UISlot, List<UIElement>> before = new HashMap<>();
        for (UISlot slot : slots) before.put(slot, slot.assignedSnapshot());
        for (UISlot slot : found) slot.beginAssignment();

        for (UIElement child : host.children()) {
            String wanted = child.get(Attribute.SLOT);
            UISlot target = null;
            for (UISlot slot : found) {
                if (slot.slotName().equals(wanted)) {
                    target = slot;
                    break;
                }
            }
            boolean moved = child.assignedSlot != target;
            child.assignedSlot = target;
            if (moved) inheritanceMoved();
            if (moved && document != null && !child.frozen) {
                // It inherits from its slot, and ::slotted() rules get to it through that
                document.styles().markUnresolved(child);
                if (document.styles().readsSlotted()) {
                    document.styles().markDirty(child);
                    if (child instanceof UISlot slot) slot.markSlotted(document.styles());
                }
            }
            if (target != null) target.assign(child);
        }
        slots = found;

        for (UISlot slot : found) {
            List<UIElement> was = before.getOrDefault(slot, List.of());
            if (!was.equals(slot.assignedSnapshot())) {
                if (was.isEmpty() == slot.hasSlotted()) slot.invalidateStateMatch(PseudoClasses.HAS_SLOTTED);
                UIDocument doc = document;
                if (doc != null) doc.queue(slot::slotChanged);
                else slot.slotChanged();
            }
        }
    }

    /** Slots in THIS tree: light descendants, never inside a nested host's own shadow tree. */
    private static void collectSlots(UINode at, List<UISlot> into) {
        for (UIElement child : at.children()) {
            if (child instanceof UISlot) into.add((UISlot) child);
            collectSlots(child, into);
        }
    }

    @Override
    public String toString() {
        return "<shadow-root of " + host + ">";
    }
}
