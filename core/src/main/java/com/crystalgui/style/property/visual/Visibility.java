package com.crystalgui.style.property.visual;

/**
 * CSS {@code visibility}: a hidden element keeps its space, paints nothing of its own and takes no pointer, while a
 * child set {@code visible} shows. {@code collapse} on a table's row, column or group of either takes it out after
 * the table is sized, with its spacing; on anything else it's {@code hidden}.
 */
public enum Visibility {
    VISIBLE, HIDDEN, COLLAPSE;

    /** Partway from one to the other: visible while either end is, so what fades out stays until it has. */
    public static Visibility interpolate(Visibility from, Visibility to, float t) {
        if (t <= 0f || from == to) return from;
        if (t >= 1f) return to;
        if (from == VISIBLE || to == VISIBLE) return VISIBLE;
        return t < 0.5f ? from : to;
    }
}
