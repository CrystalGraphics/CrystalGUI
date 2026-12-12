package com.crystalgui.style.property.visual.paint;

import java.util.Locale;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

import static com.crystalgui.style.property.StylePropertyRegistry.FILL_COLOR;
import static com.crystalgui.style.property.StylePropertyRegistry.FILL_IMAGE;

/**
 * CSS Fill and Stroke 3's {@code fill}: the images and the colour under them, as {@code background} sets a box's.
 *
 * <pre>
 *   fill: gold;                                           a colour, and no image
 *   fill: none;                                           nothing: no colour, no image
 *   fill: linear-gradient(to bottom, gold, orange);       an image over currentcolor
 *   fill: material(mymod:fire), transparent;    an image, and nothing under it
 * </pre>
 *
 * <p>Like every shorthand it resets what it omits. {@code fill-break}, {@code fill-opacity} and
 * {@code fill-blend-mode} are separate properties.</p>
 */
public final class FillShorthand implements Shorthand {

    @Override
    public String name() {
        return "fill";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(FILL_COLOR, FILL_IMAGE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String v = value.trim();
        // An svg's marker or use takes the paint of what it is on: kept as a reference only its painter reads
        if (v.equalsIgnoreCase("context-fill") || v.equalsIgnoreCase("context-stroke")) {
            out.add(Shorthand.declaration(FILL_COLOR, "transparent", important));
            out.add(Shorthand.declaration(FILL_IMAGE, "url(\"#" + v.toLowerCase(Locale.ROOT) + "\")", important));
            return true;
        }
        if (v.equalsIgnoreCase("none")) {
            out.add(Shorthand.declaration(FILL_COLOR, "transparent", important));
            out.add(Shorthand.initial(FILL_IMAGE, important));
            return true;
        }
        List<String> parts = CssParsingUtil.splitTopLevelCommas(v);
        String last = parts.get(parts.size() - 1).trim();
        boolean colour = ColorValue.isColor(last);
        out.add(colour ? Shorthand.declaration(FILL_COLOR, last, important) : Shorthand.initial(FILL_COLOR, important));
        if (colour) parts = parts.subList(0, parts.size() - 1);
        out.add(parts.isEmpty() ? Shorthand.initial(FILL_IMAGE, important)
                : Shorthand.declaration(FILL_IMAGE, String.join(", ", parts), important));
        return true;
    }
}
