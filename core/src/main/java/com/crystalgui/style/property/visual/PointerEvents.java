package com.crystalgui.style.property.visual;

/**
 * CSS {@code pointer-events}: {@code none} lets the pointer through to what is behind, though a child set
 * {@code auto} still takes it.
 *
 * <p>The rest are SVG's, for the shapes of an {@code svg}: which part of a shape takes the pointer. A shape's
 * {@code auto} is {@code visiblepainted}: its fill where it has one, its stroke where it has one. {@code visible*} need the
 * shape to be {@code visible}, {@code painted}, {@code fill}, {@code stroke} and {@code all} do not; the fill and stroke
 * ones ignore whether it is painted.</p>
 *
 * <pre>{@code
 * .hollow { pointer-events: visiblestroke; }   // a ring that takes the pointer on its line, not in its middle
 * }</pre>
 */
public enum PointerEvents {
    AUTO, NONE, VISIBLEPAINTED, VISIBLEFILL, VISIBLESTROKE, VISIBLE, PAINTED, FILL, STROKE, ALL, BOUNDING_BOX
}
