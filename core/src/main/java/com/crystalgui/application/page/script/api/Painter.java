package com.crystalgui.application.page.script.api;

/**
 * Draws a {@code canvas} widget: called when the script asks ({@link Page#draw}), never per frame. What it draws is
 * kept and replayed by the engine until the next draw.
 *
 * <pre>{@code
 * page.draw("chart", c -> {
 *     c.rect(0, 0, c.width(), c.height(), 0xFF1E1E24);
 *     for (int i = 0; i < 12; i++) c.rect(8 + i * 20, c.height() - h[i], 14, h[i], 0xFFFFD45A);
 * });
 * }</pre>
 */
@FunctionalInterface
public interface Painter {

    void paint(Canvas canvas);
}
