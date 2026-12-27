package com.crystalgui.style;

import com.crystalgui.style.property.StyleProperty;

/**
 * Which values an element's unsaid properties start at: this engine's, or a web browser's.
 *
 * <p>Set it on the root of what should behave as a web page does. Everything inside takes it, what a widget holds
 * included, and a widget's own parts keep the widget's:</p>
 *
 * <pre>{@code
 * panel.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);   // its children lay out in a block, rows shrink, and so on
 * }</pre>
 *
 * <p>A widget whose own stylesheet was written for a browser's values names the element that sheet styles, for
 * itself and its parts, leaving what an app puts inside it as it was:</p>
 *
 * <pre>{@code
 * public class Meter extends UIElement {
 *     public static final Name NAME = Name.of("meter");
 *
 *     public Meter() {
 *         super(NAME);
 *     }
 *
 *     @Override
 *     public Name webDefaultsFor() {
 *         return NAME;   // a subclass going by another name keeps what is around it
 *     }
 * }
 * }</pre>
 */
public enum CssDefaults {
    /** Whatever the element above has, and {@link #TODAY} at the top. */
    INHERITED,
    /** This engine's: a flexbox column that doesn't shrink, sized by its border box. */
    TODAY,
    /** A browser's: a block, whose flex items are a row that shrinks, sized by its content box. */
    WEB;

    /** Whether {@code property} starts somewhere else under {@link #WEB}. */
    public static boolean differs(StyleProperty<?> property) {
        return property.initialValue(true) != property.initialValue || property.hasKeywordInitial();
    }
}
