package com.crystalgui.gauntlet;

import org.joml.Vector2f;

import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * A player's input on a container screen's slots, as the host would send it, on the screen's document: what a
 * gauntlet plays vanilla's gestures with. A slot is the element {@code slot-N}, the menu's slot N (a document's, or
 * {@code InventoryScreen}'s).
 *
 * <pre>{@code
 * move(d, 20);                       // the pointer over slot 20
 * click(d, 20, 0);                   // pressed and released, left button
 * tap(d, CgKeyCodes.KEY_3);          // a key over whatever is hovered
 * }</pre>
 */
final class SlotGestures {

    private SlotGestures() {
    }

    static String describe(CgContainers.Menu m) {
        StringBuilder s = new StringBuilder("carried ").append(m.carried());
        for (CgContainers.Slot slot : m.slots()) {
            if (!slot.stack().isEmpty()) s.append("; ").append(slot.index()).append(": ").append(slot.stack());
        }
        return s.toString();
    }

    static void click(UIDocument d, int slot, int button) {
        press(d, slot, button, true);
        press(d, slot, button, false);
    }

    static void press(UIDocument d, int slot, int button, boolean down) {
        Vector2f at = centre(d, slot);
        CgUiScreen.hostPointer(d, at.x, at.y, button, down);
    }

    static void move(UIDocument d, int slot) {
        Vector2f at = centre(d, slot);
        move(d, (int) at.x, (int) at.y);
    }

    static void move(UIDocument d, int x, int y) {
        CgUiScreen.hostPointer(d, x, y, -1, false);
    }

    static void tap(UIDocument d, int key) {
        key(d, key, true);
        key(d, key, false);
    }

    static void key(UIDocument d, int key, boolean down) {
        CgUiScreen.hostKey(key, down);
    }

    // A slot's centre in the surface's pixels
    static Vector2f centre(UIDocument d, int slot) {
        UIElement e = d.getElementById(InventoryScreen.slotId(slot));
        Box box = e == null ? null : e.box();
        if (box == null) return new Vector2f();
        return Transform2D.apply(box.localToWorld(), box.width() / 2f, box.height() / 2f);
    }
}
