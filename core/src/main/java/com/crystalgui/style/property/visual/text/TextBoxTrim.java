package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code text-box-trim}: whether the space above a text's first line and below its last is cut off, down to the
 * edges {@code text-box-edge} names.
 *
 * <pre>{@code
 * button { text-box: trim-both cap alphabetic; }   // the letters, not the font's room, are centred
 * }</pre>
 */
public enum TextBoxTrim {
    NONE,
    TRIM_START,
    TRIM_END,
    TRIM_BOTH
}
