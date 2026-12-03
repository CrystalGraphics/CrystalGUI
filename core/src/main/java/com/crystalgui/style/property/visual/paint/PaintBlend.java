package com.crystalgui.style.property.visual.paint;

import java.util.Locale;

/**
 * How one fill or stroke layer lands on what is under it, written with Compositing 2's {@code <blend-mode>} names.
 *
 * <ul>
 *   <li>Only {@code normal} and {@code plus-lighter} draw on text: any other blend mode is refused.</li>
 * </ul>
 */
public enum PaintBlend {
    /** Over what is under it, by its alpha. */
    NORMAL,
    /** Added to what is under it: a glow, a hologram. */
    PLUS_LIGHTER;

    /** As CSS writes it: {@code plus-lighter}. */
    public String css() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** {@code css} as a blend, or null when it is none of these two. */
    public static PaintBlend parse(String css) {
        return switch (css.trim().toLowerCase(Locale.ROOT)) {
            case "normal" -> NORMAL;
            case "plus-lighter" -> PLUS_LIGHTER;
            default -> null;
        };
    }
}
