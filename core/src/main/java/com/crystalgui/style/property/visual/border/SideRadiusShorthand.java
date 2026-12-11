package com.crystalgui.style.property.visual.border;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;

/**
 * The radii of the two corners on one side of a box: {@code border-top-radius}, {@code -right-}, {@code -bottom-},
 * {@code -left-}, and the logical {@code -block-start-}, {@code -block-end-}, {@code -inline-start-},
 * {@code -inline-end-}. Each takes one or two values, then optionally {@code /} and one or two more for the vertical radii.
 *
 * <pre>{@code
 * border-top-radius: 12px;               // both top corners
 * border-left-radius: 4px 20px;          // top-left 4px, bottom-left 20px
 * border-bottom-radius: 10px / 5px 10px; // horizontal 10px; vertical 5px at the first corner, 10px at the second
 * }</pre>
 *
 * <p>The corners are taken in the order the specification lists them: top-left then top-right for the top, top-right
 * then bottom-right for the right, bottom-left then bottom-right for the bottom, top-left then bottom-left for the left.
 * The logical names are the physical ones in a left-to-right, top-to-bottom flow, as every logical property here.</p>
 */
public final class SideRadiusShorthand implements Shorthand {

    private final String name;
    private final StyleProperty<?>[] first, second;

    /** {@code first} and {@code second} are each a corner's horizontal then vertical radius. */
    public SideRadiusShorthand(String name, StyleProperty<?>[] first, StyleProperty<?>[] second) {
        this.name = name;
        this.first = first;
        this.second = second;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(first[0], first[1], second[0], second[1]);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String[] sides = value.split("/", -1);
        if (sides.length > 2) return false;
        List<String> h = CssParsingUtil.splitTopLevelSpaces(sides[0].trim());
        List<String> v = sides.length == 2 ? CssParsingUtil.splitTopLevelSpaces(sides[1].trim()) : h;
        if (h.isEmpty() || h.size() > 2 || v.isEmpty() || v.size() > 2) return false;
        String[] raw = {h.get(0), v.get(0), h.get(h.size() - 1), v.get(v.size() - 1)};
        StyleProperty<?>[] to = {first[0], first[1], second[0], second[1]};
        List<StyleRule.Declaration> made = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            StyleRule.Declaration each = Shorthand.declaration(to[i], raw[i], important);
            if (each.value().compute() == null) return false;
            made.add(each);
        }
        out.addAll(made);
        return true;
    }

    /** The eight, as {@code Shorthands} lists them. */
    public static List<Shorthand> all() {
        StyleProperty<?>[] tl = {BorderRadiusProperties.TOP_LEFT_X, BorderRadiusProperties.TOP_LEFT_Y};
        StyleProperty<?>[] tr = {BorderRadiusProperties.TOP_RIGHT_X, BorderRadiusProperties.TOP_RIGHT_Y};
        StyleProperty<?>[] br = {BorderRadiusProperties.BOTTOM_RIGHT_X, BorderRadiusProperties.BOTTOM_RIGHT_Y};
        StyleProperty<?>[] bl = {BorderRadiusProperties.BOTTOM_LEFT_X, BorderRadiusProperties.BOTTOM_LEFT_Y};
        return List.of(
                new SideRadiusShorthand("border-top-radius", tl, tr),
                new SideRadiusShorthand("border-right-radius", tr, br),
                new SideRadiusShorthand("border-bottom-radius", bl, br),
                new SideRadiusShorthand("border-left-radius", tl, bl),
                new SideRadiusShorthand("border-block-start-radius", tl, tr),
                new SideRadiusShorthand("border-block-end-radius", bl, br),
                new SideRadiusShorthand("border-inline-start-radius", tl, bl),
                new SideRadiusShorthand("border-inline-end-radius", tr, br));
    }
}
