package com.crystalgui.style.property.layout;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.StringJoiner;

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
        out.add(Shorthand.declaration(LayoutProperties.GRID_ROW_START, canonical(rowStart), important));
        out.add(Shorthand.declaration(LayoutProperties.GRID_ROW_END, canonical(rowEnd), important));
        out.add(Shorthand.declaration(LayoutProperties.GRID_COLUMN_START, canonical(columnStart), important));
        out.add(Shorthand.declaration(LayoutProperties.GRID_COLUMN_END, canonical(columnEnd), important));
        return true;
    }

    /** One name for both ends is written once: it fills the area of that name. */
    private static String line(String start, String end) {
        return start.equals(end) && isName(start) ? start : start + " / " + end;
    }

    static boolean isName(String part) {
        return part.indexOf(' ') < 0 && !part.equals("auto") && !part.isEmpty() && !part.matches("[+-]?[\\d.].*");
    }

    /** A grid line as CSS writes it back: {@code span}, then the number, then the name. */
    static String canonical(String line) {
        if (line.indexOf('(') >= 0) return line;
        String span = null, number = null, name = null;
        for (String token : line.split("\\s+")) {
            if (token.equalsIgnoreCase("span")) span = "span";
            else if (token.matches("[+-]?\\d{1,9}")) number = String.valueOf(Integer.parseInt(token));
            else name = token;
        }
        StringJoiner out = new StringJoiner(" ");
        if (span != null) out.add(span);
        // A span of one says nothing beside a name
        if (number != null && !(span != null && name != null && number.equals("1"))) out.add(number);
        if (name != null) out.add(name);
        return out.toString();
    }
}
