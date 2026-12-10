package com.crystalgui.style.property.visual.scroll;

import java.util.Locale;

import org.jetbrains.annotations.Nullable;

/**
 * CSS {@code scroll-snap-type}: which ways a scroll container stops at its children's snap points, and how firmly.
 *
 * <pre>
 *   scroll-snap-type: x mandatory;     // across, always on a point
 *   scroll-snap-type: y proximity;     // down, on a point when it lands near one
 *   scroll-snap-type: both;            // proximity, CSS's default
 *   scroll-snap-type: pair mandatory;  // both ways onto one element's point
 * </pre>
 */
public record ScrollSnapType(boolean x, boolean y, boolean mandatory, boolean pair) {

    public static final ScrollSnapType NONE = new ScrollSnapType(false, false, false, false);

    @Nullable
    public static ScrollSnapType parse(String raw) {
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length == 1 && words[0].equals("none")) return NONE;
        if (words.length > 2) return null;
        boolean x, y, pair = false;
        switch (words[0]) {
            case "x", "inline" -> { x = true; y = false; }
            case "y", "block" -> { x = false; y = true; }
            case "both" -> { x = true; y = true; }
            case "pair" -> { x = true; y = true; pair = true; }
            default -> { return null; }
        }
        if (words.length == 2 && !words[1].equals("mandatory") && !words[1].equals("proximity")) return null;
        return new ScrollSnapType(x, y, words.length == 2 && words[1].equals("mandatory"), pair);
    }

    @Override
    public String toString() {
        if (!x && !y) return "none";
        return (pair ? "pair" : x && y ? "both" : x ? "x" : "y") + (mandatory ? " mandatory" : " proximity");
    }
}
