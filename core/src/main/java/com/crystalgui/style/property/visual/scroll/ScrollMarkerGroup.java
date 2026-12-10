package com.crystalgui.style.property.visual.scroll;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * CSS {@code scroll-marker-group}: whether a scroll container makes a {@code ::scroll-marker-group} for its
 * {@code ::scroll-marker}s, and which side of it.
 *
 * <pre>{@code
 * .carousel                      { scroll-marker-group: after; }
 * .carousel::scroll-marker-group { gap: 4px; }
 * .carousel .slide::scroll-marker               { content: ""; width: 8px; height: 8px; }
 * .carousel .slide::scroll-marker:target-current { background-color: gold; }
 * }</pre>
 *
 * <p>{@code links} and {@code tabs} say how a screen reader reads them, which nothing here does.</p>
 */
public record ScrollMarkerGroup(boolean generates, boolean before, @Nullable String mode) {

    public static final ScrollMarkerGroup NONE = new ScrollMarkerGroup(false, false, null);

    @Nullable
    public static ScrollMarkerGroup parse(String raw) {
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length == 1 && words[0].equals("none")) return NONE;
        String side = null, mode = null;
        for (String word : words) {
            if (side == null && (word.equals("before") || word.equals("after"))) side = word;
            else if (mode == null && (word.equals("links") || word.equals("tabs"))) mode = word;
            else return null;
        }
        return new ScrollMarkerGroup(true, "before".equals(side), mode);
    }

    @Override
    public String toString() {
        if (!generates) return "none";
        return (before ? "before" : "after") + (mode == null ? "" : " " + mode);
    }
}
