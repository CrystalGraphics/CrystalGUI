package com.crystalgui.style.property.layout;

/**
 * {@code pixel-snap}: whether lines and boxes go to whole device pixels, as a browser's do, or stay where layout puts
 * them. Inherited. CrystalGUI's own property.
 *
 * <pre>{@code
 * .dashboard { pixel-snap: none; }   // a line 18.4px tall stays 18.4px tall
 * }</pre>
 */
public enum PixelSnap {
    AUTO,
    NONE
}
