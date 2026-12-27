package com.crystalgui.style;

import com.crystalgui.style.property.StyleProperty;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A value for each of some properties, found by the property's identity: what a {@link ComputedStyle} is read from, many
 * thousands of times a frame. One array, each key beside its value, never more than half full.
 *
 * <pre>{@code
 * PropertyTable table = new PropertyTable(16);
 * table.put(StylePropertyRegistry.COLOR, 0xFFD9A93F);
 * Object color = table.get(StylePropertyRegistry.COLOR);   // null where nothing was put
 * }</pre>
 */
final class PropertyTable {

    static final PropertyTable EMPTY = new PropertyTable(0);

    private Object[] slots;
    private int mask, size;

    PropertyTable(int expected) {
        int capacity = 4;
        while (capacity < expected * 2) capacity <<= 1;
        slots = new Object[capacity * 2];
        mask = capacity - 1;
    }

    /** Where {@code property} is, or the free place it would go. */
    private static int find(Object[] slots, int mask, StyleProperty<?> property) {
        int at = property.spread() & mask;
        while (true) {
            Object key = slots[at * 2];
            if (key == property || key == null) return at * 2;
            at = (at + 1) & mask;
        }
    }

    @Nullable
    Object get(StyleProperty<?> property) {
        Object[] in = slots;
        int at = find(in, mask, property);
        return in[at + 1];
    }

    boolean contains(StyleProperty<?> property) {
        return get(property) != null;
    }

    /** Puts {@code value}, never null, in place of any before it. */
    void put(StyleProperty<?> property, Object value) {
        int at = find(slots, mask, property);
        if (slots[at] == null) {
            if ((size + 1) * 2 > mask + 1) {
                grow();
                at = find(slots, mask, property);
            }
            slots[at] = property;
            size++;
        }
        slots[at + 1] = value;
    }

    private void grow() {
        Object[] old = slots;
        Object[] next = new Object[old.length * 2];
        int nextMask = next.length / 2 - 1;
        for (int i = 0; i < old.length; i += 2) {
            if (old[i] == null) continue;
            int at = find(next, nextMask, (StyleProperty<?>) old[i]);
            next[at] = old[i];
            next[at + 1] = old[i + 1];
        }
        slots = next;
        mask = nextMask;
    }

    int size() {
        return size;
    }

    /** How many places there are: {@link #keyAt} and {@link #valueAt} answer null for one not used. */
    int places() {
        return mask + 1;
    }

    @Nullable
    StyleProperty<?> keyAt(int place) {
        return (StyleProperty<?>) slots[place * 2];
    }

    Object valueAt(int place) {
        return slots[place * 2 + 1];
    }

    Set<StyleProperty<?>> keys() {
        Set<StyleProperty<?>> out = new LinkedHashSet<>();
        for (int i = 0; i < places(); i++) if (keyAt(i) != null) out.add(keyAt(i));
        return Collections.unmodifiableSet(out);
    }
}
