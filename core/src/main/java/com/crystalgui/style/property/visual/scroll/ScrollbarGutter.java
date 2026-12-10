package com.crystalgui.style.property.visual.scroll;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * CSS {@code scrollbar-gutter}: whether a {@code ScrollerView} keeps room for its vertical bar before there is
 * anything to scroll, so its content does not shift when there is.
 *
 * <pre>{@code
 * .log     { scrollbar-gutter: stable; }
 * .centred { scrollbar-gutter: stable both-edges; }
 * }</pre>
 */
public record ScrollbarGutter(boolean stable, boolean bothEdges) {

    public static final ScrollbarGutter AUTO = new ScrollbarGutter(false, false);

    @Nullable
    public static ScrollbarGutter parse(String raw) {
        return switch (raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ")) {
            case "auto" -> AUTO;
            case "stable" -> new ScrollbarGutter(true, false);
            case "stable both-edges", "both-edges stable" -> new ScrollbarGutter(true, true);
            default -> null;
        };
    }

    @Override
    public String toString() {
        return !stable ? "auto" : bothEdges ? "stable both-edges" : "stable";
    }
}
