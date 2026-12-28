package com.crystalgui.ui.dom;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.UserSelect;

import static com.crystalgui.style.property.visual.UserSelect.ALL;
import static com.crystalgui.style.property.visual.UserSelect.AUTO;
import static com.crystalgui.style.property.visual.UserSelect.NONE;
import static com.crystalgui.style.property.visual.UserSelect.TEXT;

/**
 * What {@code user-select} comes to on a node of the tree.
 *
 * <pre>{@code
 * if (UserSelects.used(label) != UserSelect.NONE) drag(label);     // a label of a page
 * if (UserSelects.editable(field) == UserSelect.ALL) takeAll();    // a text box
 * }</pre>
 */
public final class UserSelects {

    private UserSelects() {
    }

    /** What {@code node} comes to: {@code auto} takes {@code none} and {@code all} from what holds it, else is text. */
    public static UserSelect used(UIElement node) {
        for (UIElement at = node; at != null; at = at.composedParent()) {
            UserSelect own = at.computedStyle().get(StylePropertyRegistry.USER_SELECT);
            if (own == AUTO) continue;
            // What a container that only holds a selection in holds is ordinary text
            return at == node || own == ALL || own == NONE ? own : TEXT;
        }
        return TEXT;
    }

    /**
     * As {@link #used}, but the document's own value does not reach it: what a text box asks, which the app root's
     * {@code none} leaves selectable.
     */
    public static UserSelect editable(UIElement node) {
        for (UIElement at = node; at != null && !(at instanceof UIDocument); at = at.composedParent()) {
            UserSelect own = at.computedStyle().get(StylePropertyRegistry.USER_SELECT);
            if (own != AUTO) return own == ALL || own == NONE ? own : TEXT;
        }
        return TEXT;
    }
}
