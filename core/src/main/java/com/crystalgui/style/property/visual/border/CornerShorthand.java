package com.crystalgui.style.property.visual.border;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code corner} and its sides and corners: shapes and radii written together, in either order. Whichever of the two is
 * left out goes back to its initial value, as with every shorthand.
 *
 * <pre>{@code
 * corner: scoop 12px;                // every corner a 12px scoop
 * corner-top: 8px notch;             // the top two corners
 * corner-top-left: bevel 20px 10px;  // one corner, elliptical
 * }</pre>
 *
 * <p>It is a shape shorthand ({@code corner-shape}, {@code corner-top-shape}, ...) and a radius shorthand
 * ({@code border-radius}, {@code border-top-radius}, ...) read from one value: the words that are shapes go to the first, the
 * rest to the second.</p>
 */
public final class CornerShorthand implements Shorthand {

    private final String name, shape, radius;

    private CornerShorthand(String name, String shape, String radius) {
        this.name = name;
        this.shape = shape;
        this.radius = radius;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        List<StyleProperty<?>> all = new ArrayList<>(properties(shape));
        all.addAll(properties(radius));
        return all;
    }

    /** What {@code part} sets: a registered shorthand's longhands, else the one property it names. */
    private static List<StyleProperty<?>> properties(String part) {
        Shorthand s = Shorthands.byName(part);
        if (s != null) return s.longhands();
        StyleProperty<?> p = StylePropertyRegistry.byName(part);
        return p == null ? List.of() : List.of(p);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> shapes = new ArrayList<>(), rest = new ArrayList<>();
        List<String> last = null;
        for (String word : CssParsingUtil.splitTopLevelSpaces(value.trim())) {
            List<String> into = CornerShape.parse(word) != null ? shapes : rest;
            // Each half is written in one run: `10px round 5px` is nothing
            if (into != last && !into.isEmpty()) return false;
            into.add(word);
            last = into;
        }
        List<StyleRule.Declaration> made = new ArrayList<>();
        if (!part(made, shape, String.join(" ", shapes), important)) return false;
        if (!part(made, radius, String.join(" ", rest), important)) return false;
        out.addAll(made);
        return true;
    }

    /** One half: {@code words} through the shorthand or property {@code part}, or its initial values for no words. */
    private static boolean part(List<StyleRule.Declaration> out, String part, String words, boolean important) {
        Shorthand s = Shorthands.byName(part);
        if (words.isEmpty()) {
            for (StyleProperty<?> p : properties(part)) out.add(Shorthand.initial(p, important));
            return true;
        }
        if (s != null) return s.expand(out, words, important);
        StyleProperty<?> p = StylePropertyRegistry.byName(part);
        if (p == null) return false;
        StyleRule.Declaration d = Shorthand.declaration(p, words, important);
        if (d.value().compute() == null) return false;
        out.add(d);
        return true;
    }

    /** The seventeen, as {@code Shorthands} lists them. */
    public static List<Shorthand> all() {
        List<Shorthand> all = new ArrayList<>();
        all.add(new CornerShorthand("corner", "corner-shape", "border-radius"));
        for (String side : List.of("top", "right", "bottom", "left", "block-start", "block-end", "inline-start", "inline-end")) {
            all.add(new CornerShorthand("corner-" + side, "corner-" + side + "-shape", "border-" + side + "-radius"));
        }
        for (String corner : List.of("top-left", "top-right", "bottom-right", "bottom-left", "start-start", "start-end",
                "end-start", "end-end")) {
            all.add(new CornerShorthand("corner-" + corner, "corner-" + corner + "-shape", "border-" + corner + "-radius"));
        }
        return all;
    }
}
