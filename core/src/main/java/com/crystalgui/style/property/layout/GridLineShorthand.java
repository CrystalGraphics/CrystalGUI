package com.crystalgui.style.property.layout;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.grid.Grid;
import com.crystalgui.style.property.layout.grid.GridValue;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * CSS {@code grid-row} and {@code grid-column}: both ends at once, resetting the two longhands.
 *
 * <pre>
 *   grid-column: 1 / 3;
 *   grid-column-end: span 2;      // after the shorthand: one end replaced
 * </pre>
 */
public final class GridLineShorthand implements Shorthand {

    private final StyleProperty<Grid> pair;
    private final StyleProperty<String> start, end;

    private GridLineShorthand(StyleProperty<Grid> pair, StyleProperty<String> start, StyleProperty<String> end) {
        this.pair = pair;
        this.start = start;
        this.end = end;
    }

    public static GridLineShorthand row() {
        return new GridLineShorthand(LayoutProperties.GRID_ROW, LayoutProperties.GRID_ROW_START, LayoutProperties.GRID_ROW_END);
    }

    public static GridLineShorthand column() {
        return new GridLineShorthand(LayoutProperties.GRID_COLUMN, LayoutProperties.GRID_COLUMN_START,
                LayoutProperties.GRID_COLUMN_END);
    }

    @Override
    public String name() {
        return pair.name;
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(pair, start, end);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        if (GridValue.parse(value) == null) return false;
        String[] line = value.split("/", -1);
        String first = line[0].trim();
        // An omitted end is the start's name, or auto
        String last = line.length > 1 ? line[1].trim() : GridAreaShorthand.isName(first) ? first : "auto";
        out.add(Shorthand.declaration(pair, value, important));
        out.add(Shorthand.declaration(start, GridAreaShorthand.canonical(first), important));
        out.add(Shorthand.declaration(end, GridAreaShorthand.canonical(last), important));
        return true;
    }
}
