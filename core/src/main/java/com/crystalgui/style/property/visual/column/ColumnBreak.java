package com.crystalgui.style.property.visual.column;

/**
 * CSS {@code break-before} and {@code break-after}: whether a new column starts there.
 *
 * <pre>{@code
 * .chapter { break-before: column; }
 * }</pre>
 */
public enum ColumnBreak {
    AUTO, AVOID, AVOID_COLUMN, COLUMN, ALWAYS, ALL,
    // Breaks of printed pages: read, and there are no pages here
    AVOID_PAGE, PAGE, LEFT, RIGHT, RECTO, VERSO;

    public boolean forces() {
        return this == COLUMN || this == ALWAYS || this == ALL;
    }
}
