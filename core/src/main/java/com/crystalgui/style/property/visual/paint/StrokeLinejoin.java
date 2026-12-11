package com.crystalgui.style.property.visual.paint;

/**
 * CSS Fill and Stroke 3's {@code stroke-linejoin}: how a stroke turns a glyph's corner.
 *
 * <pre>{@code
 * .comic { stroke-width: 6px; stroke-color: black; stroke-linejoin: round; }
 * }</pre>
 *
 * <ul>
 *   <li>{@code arcs} and {@code miter-clip} are refused. {@code bevel} cuts a path's corner; text's outlines draw a
 *       mitre or a round join, so a glyph's bevel is a mitre.</li>
 * </ul>
 */
public enum StrokeLinejoin {
    /** A sharp corner, as a path stroke's. The initial value, SVG's. */
    MITER,
    /** A rounded corner: the glyph's true distance. */
    ROUND,
    /** A straight cut across the corner. A path stroke draws it; a glyph's stroke is mitred. */
    BEVEL
}
