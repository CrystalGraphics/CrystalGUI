package com.crystalgui.style.property.visual.anchor;

/** CSS {@code position-visibility}: when a box placed against an anchor is not shown at all. */
public enum PositionVisibility {
    /** Shown wherever it ends up. */
    ALWAYS,
    /** Hidden while its anchor is scrolled out of sight. The default, as in CSS. */
    ANCHORS_VISIBLE,
    /** Hidden while it does not fit even after its fallbacks. */
    NO_OVERFLOW
}
