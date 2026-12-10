package com.crystalgui.style.property.visual.scroll;

import java.util.Locale;

import org.jetbrains.annotations.Nullable;

/**
 * CSS {@code scroll-snap-align}: where an element is a snap point of the scroll container around it. One value is both
 * ways; two are down then across.
 *
 * <pre>
 *   scroll-snap-align: start;          // its start edge on the container's
 *   scroll-snap-align: none center;    // across only, centred
 * </pre>
 */
public record ScrollSnapAlign(Edge block, Edge inline) {

    public enum Edge { NONE, START, CENTER, END }

    public static final ScrollSnapAlign NONE = new ScrollSnapAlign(Edge.NONE, Edge.NONE);

    @Nullable
    public static ScrollSnapAlign parse(String raw) {
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length > 2) return null;
        Edge block = edge(words[0]), inline = words.length == 2 ? edge(words[1]) : block;
        return block == null || inline == null ? null : new ScrollSnapAlign(block, inline);
    }

    @Nullable
    private static Edge edge(String word) {
        for (Edge each : Edge.values()) {
            if (each.name().toLowerCase(Locale.ROOT).equals(word)) return each;
        }
        return null;
    }

    @Override
    public String toString() {
        String first = block.name().toLowerCase(Locale.ROOT);
        return block == inline ? first : first + " " + inline.name().toLowerCase(Locale.ROOT);
    }
}
