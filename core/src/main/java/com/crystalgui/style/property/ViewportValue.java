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
 * {@code vmax}, {@code vi}, {@code vb} and their {@code s}, {@code l} and {@code d} forms (the document), {@code rem}
 * and {@code rlh} (the root element's font size, and a normal line of it), with {@code rex}, {@code rch}, {@code rcap}
 * and {@code ric} the same measured in the root's x-height, digit width, cap height and ideograph, or {@code cqw}, {@code cqh}, {@code cqi},
 * {@code cqb}, {@code cqmin}, {@code cqmax} (the nearest {@code container-type} element above, else the document),
 * and {@code sibling-index()} and {@code sibling-count()} (the element's place among its parent's elements, from 1,
 * and how many there are). Parsed again, with each turned into a number, each time the style engine resolves it.
 *
 * <pre>{@code
 * .panel { width: 50vw; padding: 1rem; height: calc(100vh - 20px); }
 * .row { animation-delay: calc(sibling-index() * 60ms); }          // a stagger: each row 60 ms after the one before
 * }</pre>
 *
 * Not read in an inline style, a {@code var()}'s value or a {@code @keyframes} frame.
 */
public final class ViewportValue<T> extends StyleValue<T> {

    private static final Pattern UNIT =
            Pattern.compile("(?i)(?<![\\w.#-])([+-]?(?:\\d+\\.?\\d*|\\.\\d+))([sld]?v(?:w|h|i|b|min|max)|rem|rlh|rex|rch|rcap|ric|cqw|cqh|cqi|cqb|cqmin|cqmax)(?![\\w-])");
    private static final Pattern SIBLING = Pattern.compile("(?i)(?<![\\w-])sibling-(index|count)\\(\\s*\\)");
    /**
     * The place read with no element: Chromium parses a tree-counting function as an integer it does not know yet, so
     * 2 stands for it, the least every integer bound here takes ({@code steps(n, jump-none)} needs 2).
     */
    public static final int REFERENCE_SIBLINGS = 2;

    private final StyleProperty<T> property;
    /** The shorthand the value was written for, whose expansion this is one longhand of, or null. */
    @Nullable
    private final Shorthand shorthand;
    private float width = -1f, height = -1f, rem = -1f, across = -1f, down = -1f;
    private int index = -1, count = -1;
    /** Whether a container's size is part of the answer, which makes it each element's own. */
    private final boolean ofContainer;
    /** Whether the element's place among its siblings is, which does too. */
    private final boolean ofSiblings;
    private final boolean ofScreen;
    @Nullable
    private StyleValue<T> parsed;

    public ViewportValue(StyleProperty<T> property, @Nullable Shorthand shorthand, String raw) {
        super(raw);
        this.property = property;
        this.shorthand = shorthand;
        this.ofContainer = raw.toLowerCase(Locale.ROOT).contains("cq");
        this.ofSiblings = SIBLING.matcher(raw).find();
        this.ofScreen = !ofSiblings || UNIT.matcher(raw).find();
    }

    /** Whether a unit is part of the answer, so the value is worked out again when the document or a container resizes. */
    public boolean ofScreen() {
        return ofScreen;
    }

    public boolean ofContainer() {
        return ofContainer;
    }

    public boolean ofSiblings() {
        return ofSiblings;
    }

    /** Whether {@code value} is written with one of these units or functions. */
    public static boolean uses(String value) {
        if (SIBLING.matcher(value).find()) return true;
        // `v`, `m`, `q` or `h` is in every one of them
        for (int i = 0; i < value.length(); i++) {
            char c = Character.toLowerCase(value.charAt(i));
            if (c == 'v' || c == 'm' || c == 'q' || c == 'h') return UNIT.matcher(value).find();
        }
        return false;
    }

    /** {@code value} with each unit as pixels of a document {@code width} by {@code height}, its root {@code rem}. */
    public static String inPixels(String value, float width, float height, float rem) {
        return inPixels(value, width, height, rem, width, height);
    }

    /** As {@link #inPixels(String, float, float, float)}, inside a container {@code across} by {@code down}. */
    public static String inPixels(String value, float width, float height, float rem, float across, float down) {
        return inPixels(value, width, height, rem, across, down, REFERENCE_SIBLINGS, REFERENCE_SIBLINGS);
    }

    /** As {@link #inPixels(String, float, float, float, float, float)}, for the {@code index}th of {@code count} siblings. */
    public static String inPixels(String value, float width, float height, float rem, float across, float down,
                                  int index, int count) {
        Matcher sibling = SIBLING.matcher(value);
        if (sibling.find()) {
            StringBuilder counted = new StringBuilder();
            do {
                sibling.appendReplacement(counted, sibling.group(1).equalsIgnoreCase("index") ? Integer.toString(index)
                        : Integer.toString(count));
            } while (sibling.find());
            sibling.appendTail(counted);
            value = counted.toString();
        }
        Matcher found = UNIT.matcher(value);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            String unit = found.group(2).toLowerCase(Locale.ROOT);
            // A game window has no bars that come and go, so the small, large and dynamic viewports are the one
            if (unit.length() > 2 && unit.charAt(1) == 'v') unit = unit.substring(1);
            float of = switch (unit) {
                case "vw", "vi" -> width;
                case "vh", "vb" -> height;
                case "rlh" -> rem * 120f;
                // the root font's x-height and digit width as CssLength reads them, half an em; its cap height 0.7, ic 1
                case "rex", "rch" -> rem * 50f;
                case "rcap" -> rem * 70f;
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
    public StyleValue<T> at(float width, float height, float rem, float across, float down) {
        return at(width, height, rem, across, down, REFERENCE_SIBLINGS, REFERENCE_SIBLINGS);
    }

    /** As {@link #at(float, float, float, float, float)}, for the {@code index}th, from 1, of {@code count} siblings. */
    @Nullable
    @SuppressWarnings("unchecked")
    public synchronized StyleValue<T> at(float width, float height, float rem, float across, float down, int index,
                                         int count) {
        if (width != this.width || height != this.height || rem != this.rem || across != this.across
                || down != this.down || index != this.index || count != this.count) {
            this.across = across;
            this.down = down;
            this.width = width;
            this.height = height;
            this.rem = rem;
            this.index = index;
            this.count = count;
            String pixels = inPixels(rawValue, width, height, rem, across, down, index, count);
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
