package com.crystalgui.style.property.visual.lanes;

/**
 * Whether {@code display} named {@code grid-lanes} or {@code inline-grid-lanes}, kept beside the layout's own
 * {@code display}, which is {@code grid} for both. @see DisplayShorthand
 */
public enum LanesDisplay {
    NONE, LANES, INLINE_LANES;

    public boolean on() {
        return this != NONE;
    }
}
