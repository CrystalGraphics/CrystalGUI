package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * How an image is sized in its layer box: CSS {@code background-size}'s keywords, shared by {@code mask-size}
 * and ours {@code overlay-size}.
 *
 * <pre>
 *   background-size: auto;        NONE: the image's own size; one with none fills
 *   background-size: contain;     CONTAIN: the largest that fits inside
 *   background-size: cover;       COVER: the smallest that covers
 *   background-size: 100% 100%;   FILL: stretched to the box
 * </pre>
 *
 * <p>{@code object-fit} writes its own names for the same four ({@code fill}, {@code none}).</p>
 */
public record DrawableFit(Mode mode, @Nullable LengthPercent width, @Nullable LengthPercent height) {

    public enum Mode {
        FILL, CONTAIN, COVER, NONE,
        /** {@link #width} and {@link #height} as given, null being {@code auto}. */
        SIZED
    }

    /** Stretched to exactly the box, ignoring aspect ratio. */
    public static final DrawableFit FILL = new DrawableFit(Mode.FILL, null, null);
    /** Scaled uniformly to the largest size that fits entirely inside the box. */
    public static final DrawableFit CONTAIN = new DrawableFit(Mode.CONTAIN, null, null);
    /** Scaled uniformly to the smallest size that fully covers the box, overflowing it. */
    public static final DrawableFit COVER = new DrawableFit(Mode.COVER, null, null);
    /** The image's natural size. */
    public static final DrawableFit NONE = new DrawableFit(Mode.NONE, null, null);

    /**
     * A size as {@code background-size: 32px auto} says it; null is {@code auto}, which keeps the image's shape from
     * the other side.
     */
    public static DrawableFit sized(@Nullable LengthPercent width, @Nullable LengthPercent height) {
        if (width == null && height == null) return NONE;
        if (width != null && height != null && width.percent && height.percent && width.value == 1f && height.value == 1f) {
            return FILL;
        }
        return new DrawableFit(Mode.SIZED, width, height);
    }

    /** As {@code background-size} writes it. */
    public static String write(DrawableFit fit) {
        return switch (fit.mode) {
            case FILL -> "100% 100%";
            case NONE -> "auto";
            case CONTAIN -> "contain";
            case COVER -> "cover";
            case SIZED -> (fit.width == null ? "auto" : fit.width.toString()) + " "
                    + (fit.height == null ? "auto" : fit.height.toString());
        };
    }

    /** CSS {@code background-size}: {@code auto}, {@code contain}, {@code cover}, or one or two lengths or {@code auto}. */
    public static final class Size extends StyleValue<DrawableFit> {

        public Size(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable DrawableFit doCompute(String raw) {
            List<String> t = CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT));
            if (t.size() == 1 && t.get(0).equals("contain")) return CONTAIN;
            if (t.size() == 1 && t.get(0).equals("cover")) return COVER;
            if (t.isEmpty() || t.size() > 2) return null;
            LengthPercent[] sides = new LengthPercent[2];
            for (int i = 0; i < t.size(); i++) {
                if (t.get(i).equals("auto")) continue;
                sides[i] = LengthPercent.parse(t.get(i));
                if (sides[i] == null || !sides[i].isCalc() && sides[i].value < 0f) return null;
            }
            return sized(sides[0], sides[1]);
        }
    }

    /**
     * Partway between two sizes, or null where there's nothing between them: {@code contain}, {@code cover} and
     * {@code auto} against a length.
     */
    public static DrawableFit interpolate(DrawableFit from, DrawableFit to, float t) {
        if (from.equals(to)) return from;
        if (from.mode() == DrawableFit.Mode.CONTAIN || from.mode() == DrawableFit.Mode.COVER
                || to.mode() == DrawableFit.Mode.CONTAIN || to.mode() == DrawableFit.Mode.COVER) return null;
        boolean fromFill = from.mode() == DrawableFit.Mode.FILL, toFill = to.mode() == DrawableFit.Mode.FILL;
        LengthPercent width = fromFill ? LengthPercent.percent(1f) : from.width();
        LengthPercent height = fromFill ? LengthPercent.percent(1f) : from.height();
        LengthPercent toWidth = toFill ? LengthPercent.percent(1f) : to.width();
        LengthPercent toHeight = toFill ? LengthPercent.percent(1f) : to.height();
        if ((width == null) != (toWidth == null) || (height == null) != (toHeight == null)) return null;
        return DrawableFit.sized(between(width, toWidth, t), between(height, toHeight, t));
    }

    /** A length on the way, never below zero. */
    private static LengthPercent between(LengthPercent from, LengthPercent to, float t) {
        if (from == null) return null;
        LengthPercent mixed = LengthPercent.lerp(from, to, t);
        // A calc()'s value is only its pixels
        if (mixed.isCalc() || mixed.value >= 0f) return mixed;
        return mixed.percent ? LengthPercent.percent(0f) : LengthPercent.px(0f);
    }
}
