package com.crystalgui.style.property.visual.paint;

import java.util.Locale;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

import static com.crystalgui.style.property.StylePropertyRegistry.STROKE_COLOR;
import static com.crystalgui.style.property.StylePropertyRegistry.STROKE_IMAGE;

/**
 * CSS Fill and Stroke 3's {@code stroke}: the stroke images and the colour under them. Its width is
 * {@code stroke-width}'s, as the spec keeps it apart.
 *
 * <pre>
 *   stroke: gold;                                            one gold stroke (and a scene marker's line colour)
 *   stroke: none;                                            no stroke
 *   stroke: linear-gradient(to bottom, gold, orange);        a gradient stroke
 *   stroke: material(mymod:sparks), transparent;   a material stroke and nothing under it
 * </pre>
 *
 * <p>Like every shorthand it resets what it omits.</p>
 */
public final class StrokeShorthand implements Shorthand {

    @Override
    public String name() {
        return "stroke";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(STROKE_COLOR, STROKE_IMAGE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String v = value.trim();
        // An svg's marker or use takes the paint of what it is on: kept as a reference only its painter reads
        if (v.equalsIgnoreCase("context-fill") || v.equalsIgnoreCase("context-stroke")) {
            out.add(Shorthand.declaration(STROKE_COLOR, "transparent", important));
            out.add(Shorthand.declaration(STROKE_IMAGE, "url(\"#" + v.toLowerCase(Locale.ROOT) + "\")", important));
            return true;
        }
        if (v.equalsIgnoreCase("none")) {
            out.add(Shorthand.initial(STROKE_COLOR, important));
            out.add(Shorthand.initial(STROKE_IMAGE, important));
            return true;
        }
        List<String> parts = CssParsingUtil.splitTopLevelCommas(v);
        String last = parts.get(parts.size() - 1).trim();
        boolean colour = ColorValue.isColor(last) || last.equalsIgnoreCase("currentcolor");
        out.add(colour ? Shorthand.declaration(STROKE_COLOR, last, important) : Shorthand.initial(STROKE_COLOR, important));
        if (colour) parts = parts.subList(0, parts.size() - 1);
        out.add(parts.isEmpty() ? Shorthand.initial(STROKE_IMAGE, important)
                : Shorthand.declaration(STROKE_IMAGE, String.join(", ", parts), important));
        return true;
    }
}
