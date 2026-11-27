package com.crystalgui.ui.contract;

import com.crystalgui.core.property.Property;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIElement;

/** Where {@code UIElement.bind} and {@code bindBidirectional} land: the slot checked against the element's contract. */
public final class SlotBindings {

    private SlotBindings() {
    }

    @SuppressWarnings("unchecked")
    public static <W extends UIElement, V> Connection bind(UIElement element, State<W, V> slot, Property<V> property,
                                                           boolean bidirectional) {
        if (!declares(element.getClass(), slot)) {
            throw new IllegalArgumentException(slot + " is not a slot of " + element.getClass().getSimpleName()
                    + ": bind one its contract declares");
        }
        return SlotBinding.bind((W) element, slot, property, bidirectional);
    }

    /** Whether {@code type}'s contract, or a superclass's, declares {@code slot}. */
    private static boolean declares(Class<?> type, State<?, ?> slot) {
        for (Class<?> at = type; at != null && at != Object.class; at = at.getSuperclass()) {
            WidgetContract<?> contract = WidgetContracts.of(at);
            if (contract != null && contract.states().contains(slot)) return true;
        }
        return false;
    }
}
