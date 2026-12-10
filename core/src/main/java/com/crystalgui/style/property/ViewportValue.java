package com.crystalgui.style.property;

import com.crystalgui.style.CssMath;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A sheet's value written in a unit measured against something outside it: {@code vw}, {@code vh}, {@code vmin},
 * {@code vmax} (the document), {@code rem} (the root element's font size), or {@code cqw}, {@code cqh}, {@code cqi},
 * {@code cqb}, {@code cqmin}, {@code cqmax} (the nearest {@code container-type} element above, else the document).
 * Parsed again, with the units turned into pixels, each time the style engine resolves it.
 *
 * <pre>{@code
 * .panel { width: 50vw; padding: 1rem; height: calc(100vh - 20px); }
 * }</pre>
 *
 * Not read in an inline style, a {@code var()}'s value or a {@code @keyframes} frame.
 */
public final class ViewportValue<T> extends StyleValue<T> {

    private static final Pattern UNIT =
            Pattern.compile("(?i)(?<![\\w.#-])([+-]?(?:\\d+\\.?\\d*|\\.\\d+))(vw|vh|vmin|vmax|rem|cqw|cqh|cqi|cqb|cqmin|cqmax)(?![\\w-])");

    private final StyleProperty<T> property;
    /** The shorthand the value was written for, whose expansion this is one longhand of, or null. */
    @Nullable
    private final Shorthand shorthand;
    private float width = -1f, height = -1f, rem = -1f, across = -1f, down = -1f;
    /** Whether a container's size is part of the answer, which makes it each element's own. */
    private final boolean ofContainer;
    @Nullable
    private StyleValue<T> parsed;

    public ViewportValue(StyleProperty<T> property, @Nullable Shorthand shorthand, String raw) {
        super(raw);
        this.property = property;
        this.shorthand = shorthand;
        this.ofContainer = raw.toLowerCase(Locale.ROOT).contains("cq");
    }

    public boolean ofContainer() {
        return ofContainer;
    }

    /** Whether {@code value} is written with one of these units. */
    public static boolean uses(String value) {
        // `v` or `m` is in every one of them, and in few other values
        for (int i = 0; i < value.length(); i++) {
            char c = Character.toLowerCase(value.charAt(i));
            if (c == 'v' || c == 'm' || c == 'q') return UNIT.matcher(value).find();
        }
        return false;
    }

    /** {@code value} with each unit as pixels of a document {@code width} by {@code height}, its root {@code rem}. */
    public static String inPixels(String value, float width, float height, float rem) {
        return inPixels(value, width, height, rem, width, height);
    }

    /** As {@link #inPixels(String, float, float, float)}, inside a container {@code across} by {@code down}. */
    public static String inPixels(String value, float width, float height, float rem, float across, float down) {
        Matcher found = UNIT.matcher(value);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            float of = switch (found.group(2).toLowerCase(Locale.ROOT)) {
                case "vw" -> width;
                case "vh" -> height;
                case "vmin" -> Math.min(width, height);
                case "vmax" -> Math.max(width, height);
                case "cqw", "cqi" -> across;
                case "cqh", "cqb" -> down;
                case "cqmin" -> Math.min(across, down);
                case "cqmax" -> Math.max(across, down);
                default -> rem * 100f;
            };
            found.appendReplacement(out, Float.parseFloat(found.group(1)) * of / 100f + "px");
        }
        found.appendTail(out);
        return CssMath.fold(out.toString());
    }

    /** The value in a document {@code width} by {@code height} CSS pixels, or null if the property can't take it. */
    @Nullable
    @SuppressWarnings("unchecked")
    public synchronized StyleValue<T> at(float width, float height, float rem) {
        return at(width, height, rem, width, height);
    }

    /** As {@link #at(float, float, float)}, inside a container {@code across} by {@code down}. */
    @Nullable
    @SuppressWarnings("unchecked")
    public synchronized StyleValue<T> at(float width, float height, float rem, float across, float down) {
        if (width != this.width || height != this.height || rem != this.rem || across != this.across
                || down != this.down) {
            this.across = across;
            this.down = down;
            this.width = width;
            this.height = height;
            this.rem = rem;
            String pixels = inPixels(rawValue, width, height, rem, across, down);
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
        StyleValue<T> at = at(800f, 600f, FontRelative.REFERENCE_FONT_SIZE);
        return at == null ? null : at.compute();
    }
}
