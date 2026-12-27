package com.crystalgui.style.property.visual.color;

import org.jetbrains.annotations.Nullable;
import java.util.function.Function;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.property.StyleValue;

import java.util.regex.Pattern;

/**
 * A value that names {@code currentcolor} where the computed value holds plain ARGB: a colour, alone or inside
 * {@code color-mix()} or {@code contrast-color()}, or an image, as {@code image(currentcolor)}. The cascade resolves it
 * for each element ({@link #against}), and again when the element's {@code color} moves.
 *
 * <pre>{@code
 * .dot  { background-color: currentcolor; }
 * .soft { background-color: color-mix(in srgb, currentcolor 20%, transparent); }
 * }</pre>
 */
public final class CurrentColorValue<T> extends StyleValue<T> {

    private static final Pattern CURRENT = Pattern.compile("(?i)(?<![\\w-])currentcolor(?![\\w-])");

    private final Function<String, T> read;

    /** {@code read} takes the value with {@code currentcolor} written as a hex colour. */
    public CurrentColorValue(String rawValue, Function<String, T> read) {
        super(rawValue);
        this.read = read;
    }

    public static boolean names(String raw) {
        return CURRENT.matcher(raw).find();
    }

    /** The value with {@code currentcolor} standing for {@code argb}; null where that reads as nothing. */
    @Nullable
    public T against(int argb) {
        return read.apply(CURRENT.matcher(rawValue).replaceAll(CgColor.toHex(argb)));
    }

    /** Of black, where there is no element to take a colour from. */
    @Override
    protected T doCompute(String raw) {
        return against(0xFF000000);
    }
}
