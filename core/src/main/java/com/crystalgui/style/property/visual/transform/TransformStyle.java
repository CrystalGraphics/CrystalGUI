package com.crystalgui.style.property.visual.transform;

/**
 * CSS {@code transform-style}. {@link #PRESERVE_3D} keeps children in the same space, ordered by depth, instead of
 * flattening them onto this element. As in CSS, {@code opacity} below 1, a {@code filter}, a mask or clipping
 * flattens anyway. Planes that cross are not cut into each other: the whole of the nearer one is drawn over.
 */
public enum TransformStyle {
    FLAT, PRESERVE_3D
}
