package com.crystalgui.style.property;

import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A sheet's value written in {@code vw}, {@code vh}, {@code vmin} or {@code vmax}: parsed again, with the units turned
 * into pixels, each time the style engine resolves it against the document's size.
 *
 * <pre>{@code
 * .panel { width: 50vw; padding: 2vh; height: calc(100vh - 20px); }
 * }</pre>
 *
 * Not read in an inline style, a {@code var()}'s value or a {@code @keyframes} frame.
 */
public final class ViewportValue<T> extends StyleValue<T> {

    private static final Pattern UNIT =
            Pattern.compile("(?i)(?<![\\w.#-])([+-]?(?:\\d+\\.?\\d*|\\.\\d+))(vw|vh|vmin|vmax)(?![\\w-])");

    private final StyleProperty<T> property;
    /** The shorthand the value was written for, whose expansion this is one longhand of, or null. */
    @Nullable
    private final Shorthand shorthand;
    private float width = -1f, height = -1f;
    @Nullable
    private StyleValue<T> parsed;

    public ViewportValue(StyleProperty<T> property, @Nullable Shorthand shorthand, String raw) {
        super(raw);
        this.property = property;
        this.shorthand = shorthand;
    }

    /** Whether {@code value} is written with a viewport unit. */
    public static boolean uses(String value) {
        return value.indexOf('v') >= 0 || value.indexOf('V') >= 0 ? UNIT.matcher(value).find() : false;
    }

    /** {@code value} with each viewport unit as pixels of a document {@code width} by {@code height}. */
    public static String inPixels(String value, float width, float height) {
        Matcher found = UNIT.matcher(value);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            float of = switch (found.group(2).toLowerCase(java.util.Locale.ROOT)) {
                case "vw" -> width;
                case "vh" -> height;
                case "vmin" -> Math.min(width, height);
                default -> Math.max(width, height);
            };
            found.appendReplacement(out, Float.parseFloat(found.group(1)) * of / 100f + "px");
        }
        found.appendTail(out);
        return out.toString();
    }

    /** The value over a document {@code width} by {@code height} CSS pixels, or null if the property can't take it. */
    @Nullable
    @SuppressWarnings("unchecked")
    public synchronized StyleValue<T> at(float width, float height) {
        if (width != this.width || height != this.height) {
            this.width = width;
            this.height = height;
            String pixels = inPixels(rawValue, width, height);
            if (shorthand == null) {
                parsed = property.valueParser.parse(pixels);
            } else {
                parsed = null;
                List<StyleRule.Declaration> out = new ArrayList<>();
                if (shorthand.expand(out, pixels, false)) {
                    for (StyleRule.Declaration each : out) {
                        if (each.property() == property) parsed = (StyleValue<T>) each.value();
                    }
                }
            }
        }
        return parsed;
    }

    /** Over a reference size, for whoever reads it with no document. */
    @Override
    @Nullable
    protected T doCompute(String raw) {
        StyleValue<T> at = at(800f, 600f);
        return at == null ? null : at.compute();
    }
}
