package com.crystalgui.style.property.visual.lanes;

import com.crystalgui.style.CssParsingUtil;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code grid-lanes-direction}: which way a grid lanes container's lanes run and which way items stack in them.
 *
 * <pre>{@code
 * grid-lanes-direction: column;                    // lanes are columns, items stack downward (the waterfall)
 * grid-lanes-direction: row track-reverse;         // lanes are rows, the first lane last
 * grid-lanes-direction: column fill-reverse;       // items stack upward from the bottom
 * }</pre>
 *
 * <p>{@code normal} takes the axis from whichever of {@code grid-template-columns} and {@code grid-template-rows} is set.</p>
 *
 * @param axis         {@code normal}, or the axis the lanes are tracks of: {@code column} makes columns
 * @param trackReverse the lanes in reverse order
 * @param fillReverse  items stack from the far end of the lane
 */
public record GridLanesDirection(Axis axis, boolean trackReverse, boolean fillReverse) {

    public enum Axis { NORMAL, ROW, COLUMN }

    public static final GridLanesDirection NORMAL = new GridLanesDirection(Axis.NORMAL, false, false);

    /** {@code raw} read as a direction, or null. */
    public static GridLanesDirection parse(String raw) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT));
        if (words.isEmpty() || words.size() > 3) return null;
        if (words.size() == 1 && words.get(0).equals("normal")) return NORMAL;
        Axis axis = switch (words.get(0)) {
            case "row" -> Axis.ROW;
            case "column" -> Axis.COLUMN;
            default -> null;
        };
        if (axis == null) return null;
        boolean track = false, fill = false;
        for (String word : words.subList(1, words.size())) {
            if (word.equals("track-reverse") && !track) track = true;
            else if (word.equals("fill-reverse") && !fill) fill = true;
            else return null;
        }
        return new GridLanesDirection(axis, track, fill);
    }

    @Override
    public String toString() {
        if (axis == Axis.NORMAL) return "normal";
        return axis.name().toLowerCase(Locale.ROOT) + (trackReverse ? " track-reverse" : "") + (fillReverse ? " fill-reverse" : "");
    }
}
