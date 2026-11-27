package com.crystalgui.application.page.script.api;

/**
 * What a {@link Painter} draws with: a facade of the engine's canvas, in the widget's own pixels, colours
 * {@code 0xAARRGGBB}.
 *
 * <pre>{@code
 * c.rect(0, 0, c.width(), c.height(), 0xFF1E1E24);
 * c.line(0, 40, 200, 10, 2, 0xFFFFD45A);
 * c.text(4, 12, "12 gold", 0xFFFFFFFF);
 * }</pre>
 *
 * <ul>
 *   <li>A draw holds at most {@link #MAX_ITEMS} shapes; one more refuses the draw and keeps the previous one.</li>
 *   <li>Coordinates outside the widget are clipped.</li>
 * </ul>
 */
public interface Canvas {

    /** The most shapes one draw may hold. */
    int MAX_ITEMS = 4096;

    /** The widget's width, in its pixels. */
    double width();

    /** Its height. */
    double height();

    /** A filled rectangle. */
    void rect(double x, double y, double width, double height, int argb);

    /** A rounded one. */
    void roundRect(double x, double y, double width, double height, double radius, int argb);

    /** A line of {@code thickness}. */
    void line(double x1, double y1, double x2, double y2, double thickness, int argb);

    /** A filled circle. */
    void circle(double cx, double cy, double radius, int argb);

    /** Text in the page's font, its baseline at {@code y}. */
    void text(double x, double y, String text, int argb);
}
