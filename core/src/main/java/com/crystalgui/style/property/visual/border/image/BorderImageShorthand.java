package com.crystalgui.style.property.visual.border.image;

import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_OUTSET;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_REPEAT;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_SLICE;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_SOURCE;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_WIDTH;
import static com.crystalgui.style.property.StylePropertyRegistry.MASK_BORDER_MODE;
import static com.crystalgui.style.property.StylePropertyRegistry.MASK_BORDER_OUTSET;
import static com.crystalgui.style.property.StylePropertyRegistry.MASK_BORDER_REPEAT;
import static com.crystalgui.style.property.StylePropertyRegistry.MASK_BORDER_SLICE;
import static com.crystalgui.style.property.StylePropertyRegistry.MASK_BORDER_SOURCE;
import static com.crystalgui.style.property.StylePropertyRegistry.MASK_BORDER_WIDTH;
import static com.crystalgui.style.property.StylePropertyRegistry.OUTLINE_IMAGE_REPEAT;
import static com.crystalgui.style.property.StylePropertyRegistry.OUTLINE_IMAGE_SLICE;
import static com.crystalgui.style.property.StylePropertyRegistry.OUTLINE_IMAGE_SOURCE;
import static com.crystalgui.style.property.StylePropertyRegistry.OUTLINE_IMAGE_WIDTH;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

import org.jetbrains.annotations.Nullable;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

/**
 * CSS {@code border-image: <source> || <slice> [/ <width>? [/ <outset>]?]? || <repeat>}, and ours,
 * {@code outline-image}, the same without the outset. What is left out is set to its initial value.
 *
 * <pre>{@code
 * border-image: url(frame.png) 16 fill / 16px round;
 * border-image: url(glow.webp) 24 / 12px / 8px;
 * border-image: none;
 * outline-image: url(frame.png) 16 / 2 round;   // twice outline-width
 * outline-image: url(frame.png);                // no slice: the picture stretches whole
 * }</pre>
 */
public final class BorderImageShorthand implements Shorthand {

    private final String name;
    private final StyleProperty<?> sourceProperty, sliceProperty, widthProperty, repeatProperty;
    @Nullable
    private final StyleProperty<?> outsetProperty;

    /** {@code mask-border-mode}, which only {@code mask-border} has. */
    @Nullable
    private StyleProperty<?> modeProperty;

    private BorderImageShorthand(String name, StyleProperty<?> source, StyleProperty<?> slice, StyleProperty<?> width,
                                 @Nullable StyleProperty<?> outset, StyleProperty<?> repeat) {
        this.name = name;
        this.sourceProperty = source;
        this.sliceProperty = slice;
        this.widthProperty = width;
        this.outsetProperty = outset;
        this.repeatProperty = repeat;
    }

    public static BorderImageShorthand border() {
        return new BorderImageShorthand("border-image", BORDER_IMAGE_SOURCE, BORDER_IMAGE_SLICE, BORDER_IMAGE_WIDTH,
                BORDER_IMAGE_OUTSET, BORDER_IMAGE_REPEAT);
    }

    public static BorderImageShorthand outline() {
        return new BorderImageShorthand("outline-image", OUTLINE_IMAGE_SOURCE, OUTLINE_IMAGE_SLICE,
                OUTLINE_IMAGE_WIDTH, null, OUTLINE_IMAGE_REPEAT);
    }

    public static BorderImageShorthand mask() {
        BorderImageShorthand mask = new BorderImageShorthand("mask-border", MASK_BORDER_SOURCE, MASK_BORDER_SLICE,
                MASK_BORDER_WIDTH, MASK_BORDER_OUTSET, MASK_BORDER_REPEAT);
        mask.modeProperty = MASK_BORDER_MODE;
        return mask;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        if (modeProperty != null) {
            return List.of(sourceProperty, sliceProperty, widthProperty, outsetProperty, repeatProperty, modeProperty);
        }
        return outsetProperty == null ? List.of(sourceProperty, sliceProperty, widthProperty, repeatProperty)
                : List.of(sourceProperty, sliceProperty, widthProperty, outsetProperty, repeatProperty);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String source = null;
        StringJoiner[] numbers = {new StringJoiner(" "), new StringJoiner(" "), new StringJoiner(" ")};
        int[] counts = new int[3];
        StringJoiner repeat = new StringJoiner(" ");
        int repeats = 0, slot = 0;
        String mode = null;
        for (String token : tokens(value)) {
            if (modeProperty != null && (token.equalsIgnoreCase("alpha") || token.equalsIgnoreCase("luminance"))) {
                if (mode != null) return false;
                mode = token;
            } else if (token.equals("/")) {
                // A slice has to come before the first slash
                if (++slot > (outsetProperty == null ? 1 : 2) || counts[0] == 0) return false;
            } else if (BorderImageRepeat.keyword(token.toLowerCase(Locale.ROOT)) != null) {
                repeat.add(token);
                repeats++;
            } else if (token.equalsIgnoreCase("none") || token.indexOf('(') >= 0) {
                // The source is no part of what a slash starts
                if (source != null || slot > 0 && counts[slot] == 0) return false;
                source = token;
            } else {
                numbers[slot].add(token);
                counts[slot]++;
            }
        }
        // "30 /" says nothing after its slash; "30 / / 4px" leaves the width out (a bare // is a comment here)
        if (slot > 0 && counts[slot] == 0) return false;
        String slice = numbers[0].toString(), width = numbers[1].toString(), outset = numbers[2].toString();
        if (source == null && counts[0] == 0 && repeats == 0 && mode == null) return false;
        if (counts[0] > 0 && BorderImageSlice.parse(slice) == null) return false;
        if (counts[1] > 0 && BorderImageSides.parse(width, false) == null) return false;
        if (counts[2] > 0 && BorderImageSides.parse(outset, true) == null) return false;
        if (repeats > 0 && BorderImageRepeat.parse(repeat.toString()) == null) return false;

        List<StyleRule.Declaration> made = new ArrayList<>(5);
        made.add(source != null ? Shorthand.declaration(sourceProperty, source, important)
                : Shorthand.initial(sourceProperty, important));
        made.add(counts[0] > 0 ? Shorthand.declaration(sliceProperty, slice, important)
                : Shorthand.initial(sliceProperty, important));
        made.add(counts[1] > 0 ? Shorthand.declaration(widthProperty, width, important)
                : Shorthand.initial(widthProperty, important));
        if (outsetProperty != null) {
            made.add(counts[2] > 0 ? Shorthand.declaration(outsetProperty, outset, important)
                    : Shorthand.initial(outsetProperty, important));
        }
        made.add(repeats > 0 ? Shorthand.declaration(repeatProperty, repeat.toString(), important)
                : Shorthand.initial(repeatProperty, important));
        if (modeProperty != null) {
            made.add(mode != null ? Shorthand.declaration(modeProperty, mode, important)
                    : Shorthand.initial(modeProperty, important));
        }
        out.addAll(made);
        return true;
    }

    /** Split on spaces and {@code /} outside brackets and quotes, each {@code /} a token of its own. */
    private static List<String> tokens(String value) {
        List<String> out = new ArrayList<>();
        int depth = 0, start = -1;
        char quote = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (quote != 0) {
                if (c == '\\') i++;
                else if (c == quote) quote = 0;
                continue;
            }
            boolean space = depth == 0 && Character.isWhitespace(c), slash = depth == 0 && c == '/';
            if (space || slash) {
                if (start >= 0) out.add(value.substring(start, i));
                start = -1;
                if (slash) out.add("/");
                continue;
            }
            if (start < 0) start = i;
            if (c == '"' || c == '\'') quote = c;
            else if (c == '(') depth++;
            else if (c == ')') depth--;
        }
        if (start >= 0) out.add(value.substring(start));
        return out;
    }
}
