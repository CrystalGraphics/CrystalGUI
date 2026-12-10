package com.crystalgui.style.property.visual;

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

    /** {@code none} or one or two of {@code clip-path}'s shapes, or null otherwise. */
    @Nullable
    public static BorderShape parse(String raw) {
        List<String> parts = CssParsingUtil.splitTopLevelSpaces(raw.trim());
        if (parts.isEmpty() || parts.size() > 2) return null;
        ClipPath outer = ClipPath.parse(parts.get(0));
        if (outer == null) return null;
        if (parts.size() == 1) return outer.isNone() ? NONE : new BorderShape(outer, null);
        ClipPath inner = ClipPath.parse(parts.get(1));
        return inner == null || inner.isNone() || outer.isNone() ? null : new BorderShape(outer, inner);
    }

    @Override
    public String toString() {
        return inner == null ? outer.toString() : outer + " " + inner;
    }
}
