package com.crystalgui.style.property.visual.scroll;

/**
 * What {@code position} said beyond how the box is laid out: {@code static} and {@code sticky} are laid out as
 * {@code relative}, and {@code fixed} as {@code absolute} against the screen.
 */
public enum PositionScheme {
    NONE,
    /** Its insets and {@code z-index} do nothing, and it holds no absolute box. A browser's starting value. */
    STATIC,
    STICKY,
    FIXED
}
