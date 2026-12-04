package com.crystalgui.style.property.visual.border.image;

import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_OUTSET;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_REPEAT;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_SLICE;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_SOURCE;
import static com.crystalgui.style.property.StylePropertyRegistry.BORDER_IMAGE_WIDTH;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

/**
 * CSS {@code border-image: <source> || <slice> [/ <width>? [/ <outset>]?]? || <repeat>}. What is left out is set to
 * its initial value.
 *
 * <pre>{@code
 * border-image: url(frame.png) 16 fill / 16px round;
 * border-image: url(glow.webp) 24 / 12px / 8px;
 * border-image: none;
 * }</pre>
 */
public final class BorderImageShorthand implements Shorthand {

    @Override
    public String name() {
        return "border-image";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(BORDER_IMAGE_SOURCE, BORDER_IMAGE_SLICE, BORDER_IMAGE_WIDTH, BORDER_IMAGE_OUTSET,
                BORDER_IMAGE_REPEAT);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String source = null;
        StringJoiner[] numbers = {new StringJoiner(" "), new StringJoiner(" "), new StringJoiner(" ")};
        int[] counts = new int[3];
        StringJoiner repeat = new StringJoiner(" ");
        int repeats = 0, slot = 0;
        for (String token : tokens(value)) {
            if (token.equals("/")) {
                // A slice has to come before the first slash
                if (++slot > 2 || counts[0] == 0) return false;
            } else if (BorderImageRepeat.keyword(token.toLowerCase(Locale.ROOT)) != null) {
                repeat.add(token);
                repeats++;
            } else if (token.equalsIgnoreCase("none") || token.indexOf('(') >= 0) {
                if (source != null) return false;
                source = token;
            } else {
                numbers[slot].add(token);
                counts[slot]++;
            }
        }
        // "30 /" says nothing after its slash; "30 / / 4px" leaves the width out (a bare // is a comment here)
        if (slot > 0 && counts[slot] == 0) return false;
        String slice = numbers[0].toString(), width = numbers[1].toString(), outset = numbers[2].toString();
        if (source == null && counts[0] == 0 && repeats == 0) return false;
        if (counts[0] > 0 && BorderImageSlice.parse(slice) == null) return false;
        if (counts[1] > 0 && BorderImageSides.parse(width, false) == null) return false;
        if (counts[2] > 0 && BorderImageSides.parse(outset, true) == null) return false;
        if (repeats > 0 && BorderImageRepeat.parse(repeat.toString()) == null) return false;

        List<StyleRule.Declaration> made = new ArrayList<>(5);
        made.add(source != null ? Shorthand.declaration(BORDER_IMAGE_SOURCE, source, important)
                : Shorthand.initial(BORDER_IMAGE_SOURCE, important));
        made.add(counts[0] > 0 ? Shorthand.declaration(BORDER_IMAGE_SLICE, slice, important)
                : Shorthand.initial(BORDER_IMAGE_SLICE, important));
        made.add(counts[1] > 0 ? Shorthand.declaration(BORDER_IMAGE_WIDTH, width, important)
                : Shorthand.initial(BORDER_IMAGE_WIDTH, important));
        made.add(counts[2] > 0 ? Shorthand.declaration(BORDER_IMAGE_OUTSET, outset, important)
                : Shorthand.initial(BORDER_IMAGE_OUTSET, important));
        made.add(repeats > 0 ? Shorthand.declaration(BORDER_IMAGE_REPEAT, repeat.toString(), important)
                : Shorthand.initial(BORDER_IMAGE_REPEAT, important));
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
