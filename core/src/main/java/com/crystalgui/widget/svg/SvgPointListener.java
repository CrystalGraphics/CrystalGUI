package com.crystalgui.widget.svg;

/**
 * Hears where in a drawing the pointer is, in the drawing's own units: the numbers its shapes are written in.
 *
 * <pre>{@code
 * map.onMove((x, y) -> marker.moveTo(x, y));
 * }</pre>
 */
@FunctionalInterface
public interface SvgPointListener {

    void at(float x, float y);
}
