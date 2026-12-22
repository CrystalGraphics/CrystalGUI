package com.crystalgui.style.property.visual;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.image.ImageValue;

/**
 * {@code -webkit-box-reflect: <direction> <offset>? <mask>?}: a mirror image of the element beside it, as Chromium
 * draws one.
 *
 * <pre>{@code
 * // strong beside the cover, fading away from it
 * .cover { -webkit-box-reflect: below 4px linear-gradient(transparent 60%, rgba(255, 255, 255, 0.35)); }
 * }</pre>
 *
 * <ul>
 *   <li>{@code direction} is {@code above}, {@code below}, {@code left} or {@code right}; {@code offset} the gap
 *       (a length, or a percentage of the element's size along it).</li>
 *   <li>The mask fades the reflection. It is placed on the element and flipped with it: under {@code below}, a
 *       gradient's bottom is the reflection's nearest edge. A gradient is drawn; any other image is read and the
 *       reflection is drawn unmasked.</li>
 *   <li>It does not take space, so it reaches out of its box like a shadow does, and an ancestor that clips it clips it.</li>
 * </ul>
 */
public record BoxReflect(@Nullable Direction direction, LengthPercent offset, CgUiImage mask) {

    public enum Direction {
        ABOVE, BELOW, LEFT, RIGHT
    }

    public static final BoxReflect NONE = new BoxReflect(null, LengthPercent.ZERO, CgUiImage.NONE);

    public static final StyleProperty<BoxReflect> PROPERTY = StylePropertyRegistry.create(
            "-webkit-box-reflect", BoxReflect.class, NONE, raw -> StyleValue.of(raw, parse(raw)))
            .setWriter(BoxReflect::css);

    public boolean isNone() {
        return direction == null;
    }

    /** {@code none}, or a direction with an optional offset and mask; null where it does not read. */
    @Nullable
    public static BoxReflect parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("none")) return NONE;
        List<String> words = CssParsingUtil.splitTopLevelSpaces(text);
        if (words.isEmpty()) return null;
        Direction direction;
        try {
            direction = Direction.valueOf(words.get(0).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException no) {
            return null;
        }
        int next = 1;
        LengthPercent offset = LengthPercent.ZERO;
        if (next < words.size()) {
            LengthPercent length = LengthPercent.parse(words.get(next));
            if (length != null) {
                offset = length;
                next++;
            }
        }
        CgUiImage mask = CgUiImage.NONE;
        if (next < words.size()) {
            mask = ImageValue.parse(String.join(" ", words.subList(next, words.size())));
            if (mask == null) return null;
        }
        return new BoxReflect(direction, offset, mask);
    }

    private String css() {
        if (direction == null) return "none";
        String out = direction.name().toLowerCase(Locale.ROOT) + " " + offset;
        return mask == CgUiImage.NONE ? out : out + " " + StylePropertyRegistry.MASK_IMAGE.write(mask);
    }

    /** Forces the class, so its property registers. */
    public static void init() {
    }
}
