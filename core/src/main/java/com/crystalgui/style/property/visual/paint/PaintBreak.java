package com.crystalgui.style.property.visual.paint;

/**
 * CSS Fill and Stroke 3's {@code fill-break} and {@code stroke-break}: what a gradient on text spans.
 *
 * <pre>{@code
 * .title { fill-image: linear-gradient(to bottom, gold, orange); fill-break: clone; }   // each line, top to bottom
 * .logo  { fill-image: linear-gradient(to bottom, gold, orange); fill-break: glyph; }   // each letter on its own
 * }</pre>
 *
 * <ul>
 *   <li>{@code slice} (one gradient run across the lines as if they were one) is not offered: nothing draws it.</li>
 *   <li>A material ignores it: it always spans the whole text.</li>
 * </ul>
 */
public enum PaintBreak {
    /** The whole text's box, every line together. The initial value. */
    BOUNDING_BOX,
    /** Each line's own box, as CSS's {@code clone} gives each fragment its own. */
    CLONE,
    /** Each glyph's own box: ours, which CSS has no value for. */
    GLYPH
}
