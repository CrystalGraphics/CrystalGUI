package com.crystalgui.style.property;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/** {@code -webkit-text-stroke: <width> || <colour>}: an outline's width and colour, where {@code stroke} is SVG's paint. */
final class TextStrokeShorthand implements Shorthand {

    @Override
    public String name() {
        return "-webkit-text-stroke";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.STROKE_WIDTH, StylePropertyRegistry.STROKE_COLOR);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> parts = CssParsingUtil.splitTopLevelSpaces(value);
        if (parts.isEmpty() || parts.size() > 2) return false;
        StyleRule.Declaration width = null, colour = null;
        for (String part : parts) {
            StyleRule.Declaration read = Shorthand.declaration(StylePropertyRegistry.STROKE_COLOR, part, important);
            if (read.value().compute() != null) {
                if (colour != null) return false;
                colour = read;
            } else {
                read = Shorthand.declaration(StylePropertyRegistry.STROKE_WIDTH, part, important);
                if (width != null || read.value().compute() == null) return false;
                width = read;
            }
        }
        // A width left out is 0, not stroke-width's own 1px
        out.add(width != null ? width : Shorthand.declaration(StylePropertyRegistry.STROKE_WIDTH, "0px", important));
        // And a colour left out is the text's own
        out.add(colour != null ? colour : Shorthand.declaration(StylePropertyRegistry.STROKE_COLOR, "currentcolor", important));
        return true;
    }
}
