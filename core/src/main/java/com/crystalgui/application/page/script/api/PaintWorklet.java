package com.crystalgui.application.page.script.api;

import java.util.List;
import java.util.Map;

/**
 * A painter a page's script registers for CSS's {@code paint(name)}: CSS's Paint API, drawing with the page's
 * {@link Canvas}.
 *
 * <pre>{@code
 * // JavaScript
 * page.registerPaint('stripes', {
 *     inputProperties: ['--stripe'],
 *     inputArguments: ['<length>'],
 *     paint: function (c, properties, args) {
 *         var step = parseFloat(args[0]);
 *         for (var x = 0; x < c.width(); x += step * 2) c.rect(x, 0, step, c.height(), 0xFFFFD45A);
 *     }
 * });
 * // CSS
 * .card { background: paint(stripes, 8px); }
 *
 * // Java
 * page.registerPaint("stripes", (c, properties, args) -> c.rect(0, 0, c.width(), c.height(), 0xFFFFD45A));
 * }</pre>
 *
 * <ul>
 *   <li>It draws shapes, never text, and at most {@link Canvas#MAX_ITEMS} of them.</li>
 *   <li>It runs under the script's budget, and again only when the box's size, its arguments or the
 *       {@link #inputProperties() properties it asked for} changed: what it drew is kept and replayed.</li>
 *   <li>{@code properties} and {@code args} are text, as CSS wrote them or the element computed them.</li>
 * </ul>
 */
@FunctionalInterface
public interface PaintWorklet {

    /** The properties it reads, by CSS name or {@code --custom} name: only these reach {@link #paint}. */
    default List<String> inputProperties() {
        return List.of();
    }

    /** Each argument's syntax, {@code <length>}, {@code <color>}...: what {@code paint(name, ...)} must be written with. */
    default List<String> inputArguments() {
        return List.of();
    }

    /** Draws into a {@code canvas} the size of the box. */
    void paint(Canvas canvas, Map<String, String> properties, List<String> arguments);
}
