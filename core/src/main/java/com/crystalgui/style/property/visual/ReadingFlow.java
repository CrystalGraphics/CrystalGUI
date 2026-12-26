package com.crystalgui.style.property.visual;

/**
 * CSS {@code reading-flow}: the order Tab walks a container's items in. {@link #NORMAL} is document order. The flex
 * values apply to a flex container and the grid values to a grid; elsewhere only {@link #SOURCE_ORDER} does, which is
 * document order with {@code reading-order} applied.
 */
public enum ReadingFlow {
    NORMAL, SOURCE_ORDER, FLEX_VISUAL, FLEX_FLOW, GRID_ROWS, GRID_COLUMNS, GRID_ORDER
}
