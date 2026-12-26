package com.crystalgui.style;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.text.OverflowWrap;
import com.crystalgui.style.property.visual.text.TextAlign;
import dev.vfyjxf.taffy.style.BoxSizing;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyDisplay;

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
 * <p>A widget whose own stylesheet was written for a browser's values says so for its parts alone, leaving what an
 * app puts inside it as it was:</p>
 *
 * <pre>{@code
 * public class Meter extends UIElement {
 *     @Override
 *     public CssDefaults widgetDefaults() {
 *         return CssDefaults.WEB;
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

    static {
        web(LayoutProperties.DISPLAY, TaffyDisplay.BLOCK);
        web(LayoutProperties.FLEX_DIRECTION, FlexDirection.ROW);
        web(LayoutProperties.FLEX_SHRINK, 1f);
        web(LayoutProperties.BOX_SIZING, BoxSizing.CONTENT_BOX);
        web(LayoutProperties.MIN_WIDTH, TaffyDimension.AUTO);
        web(LayoutProperties.MIN_HEIGHT, TaffyDimension.AUTO);
        web(StylePropertyRegistry.OVERFLOW_WRAP, OverflowWrap.NORMAL);
        web(StylePropertyRegistry.TEXT_ALIGN, TextAlign.START);
    }

    private static <T> void web(StyleProperty<T> property, T value) {
        property.setWebInitial(value);
    }

    /** Whether {@code property} starts somewhere else under {@link #WEB}. */
    public static boolean differs(StyleProperty<?> property) {
        return property.initialValue(true) != property.initialValue;
    }
}
