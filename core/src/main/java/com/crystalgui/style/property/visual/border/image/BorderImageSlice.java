package com.crystalgui.style.property.visual.border.image;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;

/**
 * CSS {@code border-image-slice}: how far in from each side of the image it is cut, in the image's pixels or as a
 * percentage of it, and whether the middle draws.
 *
 * <pre>{@code
 * border-image-slice: 16;            // 16 image pixels on every side, the middle left empty
 * border-image-slice: 30% 8 fill;    // top and bottom 30%, left and right 8px, the middle drawn
 * outline-image-slice: none;         // not cut: the picture stretches whole (outline-image only, its initial)
 * }</pre>
 */
public record BorderImageSlice(Offset top, Offset right, Offset bottom, Offset left, boolean fill) {

    /** One cut: image pixels, or a fraction of the image's side. */
    public record Offset(float value, boolean percent) {

        /** In the image's pixels, no more than its {@code side}. */
        public float resolve(float side) {
            return Math.min(side, percent ? value * side : value);
        }

        String write() {
            return percent ? BorderImageSides.number(value * 100f) + "%" : BorderImageSides.number(value);
        }

        @Nullable
        private static Offset parse(String token) {
            boolean percent = token.endsWith("%");
            Float value = BorderImageSides.parseNumber(percent ? token.substring(0, token.length() - 1) : token);
            return value == null || value < 0f ? null : new Offset(percent ? value / 100f : value, percent);
        }
    }

    public static final BorderImageSlice INITIAL = of(new Offset(1f, true), false);

    /** {@code outline-image-slice: none}, no cut at all; its offsets are null. */
    public static final BorderImageSlice NONE = of(null, false);

    public boolean isNone() {
        return top == null;
    }

    private static BorderImageSlice of(@Nullable Offset all, boolean fill) {
        return new BorderImageSlice(all, all, all, all, fill);
    }

    /** One to four offsets, with {@code fill} before or after them; null for anything else. */
    @Nullable
    public static BorderImageSlice parse(String raw) {
        // `fill` leads or trails the offsets, never splits them
        boolean fill = false, trailing = false;
        List<Offset> offsets = new ArrayList<>(4);
        for (String token : CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT))) {
            if (token.equals("fill")) {
                if (fill) return null;
                fill = true;
                trailing = !offsets.isEmpty();
                continue;
            }
            Offset offset = Offset.parse(token);
            if (offset == null || offsets.size() == 4 || trailing) return null;
            offsets.add(offset);
        }
        if (offsets.isEmpty()) return null;
        return new BorderImageSlice(offsets.get(0), BorderImageSides.edge(offsets, 1), BorderImageSides.edge(offsets, 2),
                BorderImageSides.edge(offsets, 3), fill);
    }

    public String write() {
        if (isNone()) return "none";
        String out = top.write() + " " + right.write() + " " + bottom.write() + " " + left.write();
        return fill ? out + " fill" : out;
    }

    public static final class Value extends StyleValue<BorderImageSlice> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable BorderImageSlice doCompute(String raw) {
            return BorderImageSlice.parse(raw);
        }
    }

    /** {@code outline-image-slice}: a slice, or {@code none}. */
    public static final class OutlineValue extends StyleValue<BorderImageSlice> {

        public OutlineValue(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable BorderImageSlice doCompute(String raw) {
            return raw.trim().equalsIgnoreCase("none") ? NONE : BorderImageSlice.parse(raw);
        }
    }

    /** Partway between two slices. Numbers against percentages, or a change of {@code fill}, change halfway. */
    public static BorderImageSlice interpolate(BorderImageSlice from, BorderImageSlice to, float t) {
        if (from.isNone() || to.isNone() || from.fill() != to.fill() || from.top().percent() != to.top().percent()
                || from.right().percent() != to.right().percent() || from.bottom().percent() != to.bottom().percent()
                || from.left().percent() != to.left().percent()) {
            return t < 0.5f ? from : to;
        }
        return new BorderImageSlice(between(from.top(), to.top(), t), between(from.right(), to.right(), t),
                between(from.bottom(), to.bottom(), t), between(from.left(), to.left(), t), from.fill());
    }

    private static Offset between(Offset from, Offset to, float t) {
        return new Offset(Math.max(0f, from.value() + (to.value() - from.value()) * t), from.percent());
    }
}
