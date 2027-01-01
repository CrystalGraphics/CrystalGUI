package com.crystalgui.style.property.layout;

/**
 * {@code pixel-snap}: what goes to whole device pixels, and what stays where layout puts it. Inherited. CrystalGUI's
 * own property. Vectors are icons, {@code svg} drawings and marks.
 *
 * <pre>{@code
 * :root      { pixel-snap: auto; }    // icons and drawings snap too
 * .dashboard { pixel-snap: none; }    // a line 18.4px tall stays 18.4px tall
 * }</pre>
 */
public enum PixelSnap {
    /** Lines, boxes and vectors. The initial value. */
    AUTO,
    /** Lines and boxes, leaving vectors where they are: what the built-in styles set. */
    BOXES,
    /** Nothing. */
    NONE
}
