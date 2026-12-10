package com.crystalgui.style.property.visual.scroll;

/**
 * CSS {@code overflow-anchor}: whether a scroll container keeps what is on screen still when content before it
 * changes size, and whether this element may be what it holds.
 *
 * <pre>{@code
 * .log     { overflow-anchor: none; }  // never adjust this one
 * .spinner { overflow-anchor: none; }  // never anchor to this element
 * }</pre>
 */
public enum OverflowAnchor {
    AUTO,
    NONE
}
