package com.crystalgui.style.property.visual;

import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * How an image is sized in its layer box: CSS {@code background-size}'s keywords, shared by {@code mask-size},
 * ours {@code overlay-size}, and {@code object-fit}.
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
public enum DrawableFit {
    /** Stretched to exactly the box, ignoring aspect ratio. */
    FILL,
    /** Scaled uniformly to the largest size that fits entirely inside the box. */
    CONTAIN,
    /** Scaled uniformly to the smallest size that fully covers the box, overflowing it. */
    COVER,
    /** The image's natural size. */
    NONE;

    /** As {@code background-size} writes it. */
    public static String write(DrawableFit fit) {
        return switch (fit) {
            case FILL -> "100% 100%";
            case NONE -> "auto";
            case CONTAIN -> "contain";
            case COVER -> "cover";
        };
    }

    /** CSS's keyword forms of a background size: {@code auto}, {@code contain}, {@code cover}, {@code 100% 100%}. */
    public static final class Size extends StyleValue<DrawableFit> {

        public Size(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable DrawableFit doCompute(String raw) {
            String t = raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            return switch (t) {
                case "auto", "auto auto" -> NONE;
                case "contain" -> CONTAIN;
                case "cover" -> COVER;
                case "100% 100%" -> FILL;
                default -> null;
            };
        }
    }
}
