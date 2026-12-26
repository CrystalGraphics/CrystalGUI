package com.crystalgui.style.property.visual.lanes;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CSS {@code grid-lanes}: the lanes' track list, optionally their area names, and the direction, in any order.
 *
 * <pre>{@code
 * grid-lanes: repeat(4, 1fr);                  // four columns, the waterfall
 * grid-lanes: row 120px 240px;                 // two rows, items flowing across
 * grid-lanes: "a b" 1fr 2fr column fill-reverse;
 * }</pre>
 *
 * <p>Sets {@code grid-template-columns} or {@code -rows} (the other to {@code none}), {@code grid-template-areas} and
 * {@code grid-lanes-direction}. Without {@code row} or {@code column} the lanes are columns.</p>
 */
public final class GridLanesShorthand implements Shorthand {

    @Override
    public String name() {
        return "grid-lanes";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(LayoutProperties.GRID_TEMPLATE_COLUMNS, LayoutProperties.GRID_TEMPLATE_ROWS,
                LayoutProperties.GRID_TEMPLATE_AREAS, GridLanes.DIRECTION);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String axis = null, areas = null;
        boolean track = false, fill = false;
        List<String> tracks = new ArrayList<>();
        for (String word : CssParsingUtil.splitTopLevelSpaces(value.trim())) {
            String lower = word.toLowerCase(Locale.ROOT);
            if (lower.equals("row") || lower.equals("column")) {
                if (axis != null) return false;
                axis = lower;
            } else if (lower.equals("track-reverse")) {
                if (track) return false;
                track = true;
            } else if (lower.equals("fill-reverse")) {
                if (fill) return false;
                fill = true;
            } else if (word.startsWith("\"") || word.startsWith("'")) {
                if (areas != null) return false;
                areas = word;
            } else {
                tracks.add(word);
            }
        }
        if (tracks.isEmpty() || axis == null && (track || fill)) return false;
        boolean rows = "row".equals(axis);
        String list = String.join(" ", tracks);
        String direction = axis == null ? "normal" : axis + (track ? " track-reverse" : "") + (fill ? " fill-reverse" : "");
        List<StyleRule.Declaration> made = List.of(
                Shorthand.declaration(LayoutProperties.GRID_TEMPLATE_COLUMNS, rows ? "none" : list, important),
                Shorthand.declaration(LayoutProperties.GRID_TEMPLATE_ROWS, rows ? list : "none", important),
                Shorthand.declaration(LayoutProperties.GRID_TEMPLATE_AREAS, areas == null ? "none" : areas, important),
                Shorthand.declaration(GridLanes.DIRECTION, direction, important));
        for (StyleRule.Declaration each : made) if (each.value().compute() == null) return false;
        out.addAll(made);
        return true;
    }
}
