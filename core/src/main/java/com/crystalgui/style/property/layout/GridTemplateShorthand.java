package com.crystalgui.style.property.layout;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.crystalgui.style.property.layout.LayoutProperties.*;

/**
 * CSS {@code grid-template} and {@code grid}.
 *
 * <pre>{@code
 * grid-template: 40px 1fr / 120px 1fr;                          // rows / columns
 * grid-template: "head head" 40px "side main" 1fr / 120px 1fr;  // areas, each with its row's height
 * grid: auto-flow 32px / 1fr 1fr;                               // `grid` only: rows made as needed
 * grid: 1fr 1fr / auto-flow dense;                              // ...or columns
 * }</pre>
 */
public final class GridTemplateShorthand implements Shorthand {

    private final boolean grid;

    /** @param grid whether this is {@code grid}, which sets the implicit tracks too */
    public GridTemplateShorthand(boolean grid) {
        this.grid = grid;
    }

    @Override
    public String name() {
        return grid ? "grid" : "grid-template";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return grid ? List.of(GRID_TEMPLATE_ROWS, GRID_TEMPLATE_COLUMNS, GRID_TEMPLATE_AREAS, GRID_AUTO_FLOW,
                GRID_AUTO_ROWS, GRID_AUTO_COLUMNS) : List.of(GRID_TEMPLATE_ROWS, GRID_TEMPLATE_COLUMNS, GRID_TEMPLATE_AREAS);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> sides = slashed(value);
        if (sides.size() > 2) return false;
        String first = sides.get(0), second = sides.size() > 1 ? sides.get(1) : null;
        if (first.equalsIgnoreCase("none") && second == null) return add(out, important, "none", "none", "none", null, null);
        if (first.indexOf('"') >= 0 || first.indexOf('\'') >= 0) return areas(out, important, first, second);
        if (second == null) return false;
        boolean rowsFlow = flows(first), columnsFlow = flows(second);
        if (!rowsFlow && !columnsFlow) return add(out, important, first, second, "none", null, null);
        if (!grid || rowsFlow && columnsFlow) return false;
        // `auto-flow` says which way items go; what is left on that side is the size of each track made for them
        String flowing = (rowsFlow ? first : second).toLowerCase(Locale.ROOT);
        boolean dense = flowing.matches(".*(?<![\\w-])dense(?![\\w-]).*");
        String size = (rowsFlow ? first : second).replaceAll("(?i)(?<![\\w-])(auto-flow|dense)(?![\\w-])", "").trim();
        String flow = (rowsFlow ? "row" : "column") + (dense ? " dense" : "");
        return rowsFlow ? add(out, important, "none", second, "none", flow, size)
                : add(out, important, first, "none", "none", flow, size);
    }

    private static boolean flows(String side) {
        return side.toLowerCase(Locale.ROOT).matches(".*(?<![\\w-])auto-flow(?![\\w-]).*");
    }

    /** {@code "a b" <height>? "c d" <height>?}, then the columns. */
    private boolean areas(List<StyleRule.Declaration> out, boolean important, String first, @Nullable String columns) {
        StringBuilder areas = new StringBuilder(), rows = new StringBuilder();
        int i = 0;
        while (i < first.length()) {
            char quote = first.charAt(i);
            if (Character.isWhitespace(quote)) {
                i++;
                continue;
            }
            if (quote != '"' && quote != '\'') return false;
            int close = first.indexOf(quote, i + 1);
            if (close < 0) return false;
            areas.append(areas.isEmpty() ? "" : " ").append(first, i, close + 1);
            int next = close + 1;
            while (next < first.length() && first.charAt(next) != '"' && first.charAt(next) != '\'') next++;
            String height = first.substring(close + 1, next).trim();
            rows.append(rows.isEmpty() ? "" : " ").append(height.isEmpty() ? "auto" : height);
            i = next;
        }
        return add(out, important, rows.toString(), columns == null ? "none" : columns, areas.toString(), null, null);
    }

    private boolean add(List<StyleRule.Declaration> out, boolean important, String rows, String columns, String areas,
                        @Nullable String flow, @Nullable String size) {
        List<StyleRule.Declaration> made = new ArrayList<>();
        made.add(Shorthand.declaration(GRID_TEMPLATE_ROWS, rows, important));
        made.add(Shorthand.declaration(GRID_TEMPLATE_COLUMNS, columns, important));
        made.add(Shorthand.declaration(GRID_TEMPLATE_AREAS, areas, important));
        if (grid) {
            boolean byColumn = flow != null && flow.startsWith("column");
            made.add(flow == null ? Shorthand.initial(GRID_AUTO_FLOW, important)
                    : Shorthand.declaration(GRID_AUTO_FLOW, flow, important));
            boolean sized = size != null && !size.isEmpty();
            made.add(sized && !byColumn ? Shorthand.declaration(GRID_AUTO_ROWS, size, important)
                    : Shorthand.initial(GRID_AUTO_ROWS, important));
            made.add(sized && byColumn ? Shorthand.declaration(GRID_AUTO_COLUMNS, size, important)
                    : Shorthand.initial(GRID_AUTO_COLUMNS, important));
        }
        // One part CSS can't read makes the whole declaration invalid
        for (StyleRule.Declaration each : made) {
            if (each.value().compute() == null) return false;
        }
        out.addAll(made);
        return true;
    }

    /** {@code value} split at each {@code /} outside brackets and quotes, each part trimmed. */
    private static List<String> slashed(String value) {
        List<String> out = new ArrayList<>();
        int depth = 0, from = 0;
        char quote = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (c == '/' && depth == 0) {
                out.add(value.substring(from, i).trim());
                from = i + 1;
            }
        }
        out.add(value.substring(from).trim());
        return out;
    }
}
