package com.crystalgui.style.property.visual.color;

import org.jetbrains.annotations.Nullable;
import java.util.function.Function;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgui.style.property.StyleValue;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A value that names {@code currentcolor}, or a system colour that a dark {@code color-scheme} changes, where the
 * computed value holds plain ARGB: a colour, alone or inside
 * {@code color-mix()} or {@code contrast-color()}, or an image, as {@code image(currentcolor)}. The cascade resolves it
 * for each element ({@link #against}), and again when the element's {@code color} moves.
 *
 * <pre>{@code
 * .dot  { background-color: currentcolor; }
 * .soft { background-color: color-mix(in srgb, currentcolor 20%, transparent); }
 * .page { color-scheme: dark; color: CanvasText; }   // white, where it is black without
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

    private static final Pattern WORD = Pattern.compile("(?<![^\\s(,])[a-zA-Z]{4,}(?![^\\s),/])");

    public static boolean names(String raw) {
        return CURRENT.matcher(raw).find() || namesSystem(raw);
    }

    /** Whether {@code raw} names a system colour that differs in the dark scheme. */
    static boolean namesSystem(String raw) {
        Matcher word = WORD.matcher(raw);
        while (word.find()) if (CgCssColors.dark(word.group()) != null) return true;
        return false;
    }

    /**
     * The value with {@code currentcolor} standing for {@code argb}, its system colours those of the light or dark
     * scheme; null where that reads as nothing.
     */
    @Nullable
    public T against(int argb, boolean dark) {
        String text = CURRENT.matcher(rawValue).replaceAll(CgColor.toHex(argb));
        if (dark) {
            Matcher word = WORD.matcher(text);
            StringBuffer out = new StringBuffer();
            while (word.find()) {
                Integer colour = CgCssColors.dark(word.group());
                word.appendReplacement(out, colour == null ? word.group() : CgColor.toHex(colour));
            }
            text = word.appendTail(out).toString();
        }
        return read.apply(text);
    }

    /** Of black, where there is no element to take a colour from. */
    @Override
    protected T doCompute(String raw) {
        return against(0xFF000000, false);
    }
}
