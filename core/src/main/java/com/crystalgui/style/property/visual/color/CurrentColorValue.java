package com.crystalgui.style.property.visual.color;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.property.StyleValue;

import java.util.regex.Pattern;

/**
 * A colour that names {@code currentcolor}, on a property whose computed value is a plain ARGB: alone, or inside
 * {@code color-mix()} or {@code contrast-color()}. The cascade resolves it for each element ({@link #against}), and again
 * when the element's {@code color} moves.
 *
 * <pre>{@code
 * .dot  { background-color: currentcolor; }
 * .soft { background-color: color-mix(in srgb, currentcolor 20%, transparent); }
 * }</pre>
 */
public final class CurrentColorValue extends StyleValue<Integer> {

    private static final Pattern CURRENT = Pattern.compile("(?i)(?<![\\w-])currentcolor(?![\\w-])");

    CurrentColorValue(String rawValue) {
        super(rawValue);
    }

    static boolean names(String raw) {
        return CURRENT.matcher(raw).find();
    }

    /** The colour with {@code currentcolor} standing for {@code argb}; null where it is not a colour. */
    public Integer against(int argb) {
        return ColorValue.parseCssColor(CURRENT.matcher(rawValue).replaceAll(CgColor.toHex(argb)));
    }

    /** Of black, where there is no element to take a colour from. */
    @Override
    protected Integer doCompute(String raw) {
        return against(0xFF000000);
    }
}
