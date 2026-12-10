package com.crystalgui.style.property.layout.grid;

import java.util.Locale;
import com.crystalgui.style.property.StyleValue;
import dev.vfyjxf.taffy.geometry.TaffyLine;
import dev.vfyjxf.taffy.style.GridPlacement;

import javax.annotation.Nullable;

/**
 * Parses CSS grid-row and grid-column syntax.
 *
 * Supported syntax:
 * <pre>
 * grid-row: auto;
 * grid-row: 1;                     // Line 1 (start), auto (end)
 * grid-row: 1 / 3;                 // Line 1 to line 3
 * grid-row: span 2;                // Span 2 tracks
 * grid-row: 1 / span 2;            // Start at line 1, span 2 tracks
 * grid-row: header;                // Named line (start)
 * grid-row: header / footer;       // Named lines
 * grid-row: header 2 / footer;     // 2nd occurrence of "header" line
 * grid-row: span header;           // Span until "header" line
 * grid-row: span header 2;         // Span until 2nd "header" line
 * grid-row: -1;                    // Last line (negative indexing)
 * </pre>
 */
public class GridValue extends StyleValue<Grid> {

    public GridValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected @Nullable Grid doCompute(String rawValue) {
        return parse(rawValue);
    }

    public static Grid parse(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return Grid.EMPTY;
        }
        String[] parts = rawValue.trim().split("/", -1);
        if (parts.length > 2) return null;
        GridPlacement start = parsePlacement(parts[0].trim());
        if (start == null) return null;
        if (parts.length == 2) {
            GridPlacement end = parsePlacement(parts[1].trim());
            return end == null ? null : new Grid(new TaffyLine<>(start, end));
        }
        // CSS: a lone name is both ends, so `grid-column: header` fills the area "header"
        boolean lone = start.isNamedLine() && rawValue.trim().indexOf(' ') < 0;
        return new Grid(new TaffyLine<>(start, lone ? start : GridPlacement.auto()));
    }

    /** CSS's {@code <grid-line>}: {@code auto}, or a line number and/or a name, optionally spanning; null when neither. */
    private static GridPlacement parsePlacement(String value) {
        if (value.equalsIgnoreCase("auto")) return GridPlacement.auto();
        boolean span = false;
        Integer number = null;
        String name = null;
        String[] tokens = value.split("\\s+");
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            // `span` leads or trails; it never splits a number from its name
            if (token.equalsIgnoreCase("span") && !span && (i == 0 || i == tokens.length - 1)) {
                span = true;
            } else if (token.matches("[+-]?\\d{1,9}") && number == null) {
                number = Integer.parseInt(token);
            } else if (isName(token) && name == null) {
                name = token;
            } else {
                return null;
            }
        }
        if (number != null && (number == 0 || span && number < 0)) return null;
        if (span) {
            if (name != null) return GridPlacement.namedSpan(name, number == null ? 1 : number);
            return number == null ? null : GridPlacement.span(number);
        }
        if (name != null) return number == null ? GridPlacement.namedLine(name) : GridPlacement.namedLine(name, number);
        return number == null ? null : GridPlacement.line(number);
    }

    /** A custom identifier: not a keyword CSS keeps for itself. */
    private static boolean isName(String token) {
        return token.matches("(-?[\\p{L}_]|--)[\\p{L}\\p{N}_-]*") && !token.toLowerCase(Locale.ROOT)
                .matches("auto|span|inherit|initial|unset|revert|revert-layer|default");
    }

    // ==================== Serialization to CSS String ====================

    public static String toString(Grid grid) {
        if (grid == null || grid == Grid.EMPTY) {
            return "auto";
        }

        TaffyLine<GridPlacement> line = grid.grid();
        String startStr = placementToString(line.start);
        String endStr = placementToString(line.end);

        // If end is auto, just return start
        if (line.end.isAuto()) {
            return startStr;
        }

        // Return full shorthand
        return startStr + " / " + endStr;
    }

    private static String placementToString(GridPlacement placement) {
        if (placement == null || placement.isAuto()) {
            return "auto";
        }

        return switch (placement.getType()) {
            case AUTO -> "auto";
            case LINE -> String.valueOf(placement.getValue());
            case NAMED_LINE -> {
                int nthIndex = placement.getNthIndex();
                if (nthIndex == 1) {
                    yield placement.getLineName();
                } else {
                    yield placement.getLineName() + " " + nthIndex;
                }
            }
            case SPAN -> "span " + placement.getValue();
            case NAMED_SPAN -> {
                int count = placement.getValue();
                if (count == 1) {
                    yield "span " + placement.getLineName();
                } else {
                    yield "span " + placement.getLineName() + " " + count;
                }
            }
        };
    }
}
