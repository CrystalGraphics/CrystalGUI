package com.crystalgui.style.property.layout;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * {@code grid-area: header}, or {@code row-start / column-start / row-end / column-end}. A name left out of the end is
 * its start's, and a line number's end is {@code auto}, as CSS has it.
 */
public final class GridAreaShorthand implements Shorthand {

    @Override
    public String name() {
        return "grid-area";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(LayoutProperties.GRID_ROW, LayoutProperties.GRID_COLUMN,
                LayoutProperties.GRID_ROW_START, LayoutProperties.GRID_ROW_END,
                LayoutProperties.GRID_COLUMN_START, LayoutProperties.GRID_COLUMN_END);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String[] part = value.split("/", -1);
        if (part.length > 4) return false;
        for (int i = 0; i < part.length; i++) {
            part[i] = part[i].trim();
            if (part[i].isEmpty()) return false;
        }
        String rowStart = part[0];
        String columnStart = part.length > 1 ? part[1] : isName(rowStart) ? rowStart : "auto";
        String rowEnd = part.length > 2 ? part[2] : isName(rowStart) ? rowStart : "auto";
        String columnEnd = part.length > 3 ? part[3] : isName(columnStart) ? columnStart : "auto";
        out.add(Shorthand.declaration(LayoutProperties.GRID_ROW, line(rowStart, rowEnd), important));
        out.add(Shorthand.declaration(LayoutProperties.GRID_COLUMN, line(columnStart, columnEnd), important));
        for (StyleProperty<?> end : longhands().subList(2, 6)) out.add(Shorthand.initial(end, important));
        return true;
    }

    /** One name for both ends is written once: it fills the area of that name. */
    private static String line(String start, String end) {
        return start.equals(end) && isName(start) ? start : start + " / " + end;
    }

    private static boolean isName(String part) {
        return part.indexOf(' ') < 0 && !part.equals("auto") && !part.isEmpty() && Character.isLetter(part.charAt(0));
    }
}
