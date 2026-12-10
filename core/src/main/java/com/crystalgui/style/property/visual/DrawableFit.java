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
                if (sides[i] == null || sides[i].value < 0f) return null;
            }
            return sized(sides[0], sides[1]);
        }
    }
}
