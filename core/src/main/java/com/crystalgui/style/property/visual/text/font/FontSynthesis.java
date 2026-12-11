package com.crystalgui.style.property.visual.text.font;

/**
 * Whether a font lacking a style may have it faked: the value of {@code font-synthesis-weight}, {@code -style},
 * {@code -small-caps} and {@code -position}.
 *
 * <pre>{@code
 * .logo { font-synthesis: none; }   // only what the font file draws
 * }</pre>
 */
public enum FontSynthesis {
    AUTO,
    NONE,
    /** {@code font-synthesis-style} alone: lean a face for {@code oblique}, never for {@code italic}. */
    OBLIQUE_ONLY
}
