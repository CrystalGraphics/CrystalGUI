package com.crystalgui.style.property.visual;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;

/**
 * CSS's {@code border-shape}: an outline for the element in place of its rectangle, from {@code clip-path}'s shapes.
 *
 * <pre>{@code
 * // One shape: the border is a line along it
 * .badge { border: 4px solid gold; border-shape: polygon(50% 0, 100% 50%, 50% 100%, 0 50%); }
 * // Two: the border colour fills what lies between them
 * .ring  { border: 1px solid gold; border-shape: circle(50%) circle(30%); }
 * }</pre>
 *
 * <p>The line's width, colour and style are the top border's, and a border width has to be set for it to show.</p>
 *
 * @param outer the element's outline, or {@link ClipPath#NONE}
 * @param inner the inner edge of the border, or null for a line along {@code outer}
 */
public record BorderShape(ClipPath outer, @Nullable ClipPath inner) {

    public static final BorderShape NONE = new BorderShape(ClipPath.NONE, null);

    public boolean isNone() {
        return outer.isNone();
    }

    /** {@code none}, or one or two of {@code clip-path}'s shapes, each with a geometry box after it; null otherwise. */
    @Nullable
    public static BorderShape parse(String raw) {
        if (raw.trim().equalsIgnoreCase("none")) return NONE;
        List<String> parts = shapes(raw.trim());
        if (parts == null || parts.isEmpty() || parts.size() > 2) return null;
        ClipPath outer = ClipPath.parse(parts.get(0));
        if (outer == null) return null;
        if (parts.size() == 1) return new BorderShape(unsaid(outer, ClipPath.GeometryBox.HALF_BORDER_BOX), null);
        ClipPath inner = ClipPath.parse(parts.get(1));
        if (inner == null) return null;
        // The two boxes go unsaid only as the pair they would be anyway
        boolean usual = outer.box() == ClipPath.GeometryBox.BORDER_BOX && inner.box() == ClipPath.GeometryBox.PADDING_BOX
                && !outer.ownsBox() && !inner.ownsBox();
        return usual ? new BorderShape(outer.in(null), inner.in(null)) : new BorderShape(outer, inner);
    }

    /** A shape that names the box it would have anyway, without it, as CSS computes it. */
    private static ClipPath unsaid(ClipPath shape, ClipPath.GeometryBox usual) {
        return !shape.ownsBox() && shape.box() == usual ? shape.in(null) : shape;
    }

    /** The shapes written, or null where a box has no shape before it. */
    @Nullable
    private static List<String> shapes(String raw) {
        List<String> out = new ArrayList<>(2);
        boolean boxed = true;
        for (String part : CssParsingUtil.splitTopLevelSpaces(raw)) {
            if (part.endsWith(")")) {
                out.add(part);
                boxed = false;
            } else if (boxed) {
                return null;
            } else {
                out.set(out.size() - 1, out.get(out.size() - 1) + " " + part);
                boxed = true;
            }
        }
        return out;
    }

    @Override
    public String toString() {
        return inner == null ? outer.toString() : outer + " " + inner;
    }
}
