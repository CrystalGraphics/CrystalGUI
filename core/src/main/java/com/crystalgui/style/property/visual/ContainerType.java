package com.crystalgui.style.property.visual;

import java.util.Locale;

import javax.annotation.Nullable;

/**
 * CSS {@code container-type}: whether {@code @container} rules inside an element ask about its size.
 *
 * <pre>
 *   .sidebar { container-type: inline-size; }
 *   @container (max-width: 200px) { .label { display: none; } }
 * </pre>
 *
 * <p>{@code scroll-state} makes it a container for {@code scroll-state()} queries instead, which ask whether it can
 * scroll, last scrolled, is stuck or snapped: {@code @container scroll-state(scrollable: bottom) { ... }}.</p>
 *
 * <p>Unlike a browser, the element still sizes to its contents: give it a width that does not depend on what the rules
 * change.</p>
 */
public enum ContainerType {
    NORMAL, SIZE, INLINE_SIZE,
    /** What {@code @container scroll-state(...)} asks about: how far it scrolls, whether it is stuck or snapped. */
    SCROLL_STATE,
    SIZE_SCROLL_STATE, INLINE_SIZE_SCROLL_STATE,
    /** CSS's {@code anchored}, taken and doing nothing: there are no anchored queries. Beside a size it is dropped. */
    ANCHORED;

    /** Whether it is asked about its size, in either direction. */
    public boolean sizes() {
        return this == SIZE || this == INLINE_SIZE || this == SIZE_SCROLL_STATE || this == INLINE_SIZE_SCROLL_STATE;
    }

    /** Whether {@code scroll-state()} asks about it. */
    public boolean scrollState() {
        return this == SCROLL_STATE || this == SIZE_SCROLL_STATE || this == INLINE_SIZE_SCROLL_STATE;
    }

    /** {@code normal}, or a size, {@code scroll-state} and {@code anchored} in any order, each once. Null otherwise. */
    @Nullable
    public static ContainerType parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("normal")) return NORMAL;
        ContainerType size = null;
        boolean scroll = false, anchored = false;
        for (String word : text.split("\\s+")) {
            switch (word) {
                case "size", "inline-size" -> {
                    if (size != null) return null;
                    size = word.equals("size") ? SIZE : INLINE_SIZE;
                }
                case "scroll-state" -> {
                    if (scroll) return null;
                    scroll = true;
                }
                case "anchored" -> {
                    if (anchored) return null;
                    anchored = true;
                }
                default -> {
                    return null;
                }
            }
        }
        if (size == null) return scroll ? SCROLL_STATE : ANCHORED;
        if (!scroll) return size;
        return size == SIZE ? SIZE_SCROLL_STATE : INLINE_SIZE_SCROLL_STATE;
    }

    public String css() {
        return switch (this) {
            case SIZE_SCROLL_STATE -> "size scroll-state";
            case INLINE_SIZE_SCROLL_STATE -> "inline-size scroll-state";
            default -> name().toLowerCase(Locale.ROOT).replace('_', '-');
        };
    }
}
