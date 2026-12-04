package com.crystalgui.style.property.visual.border.image;

import java.util.List;
import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import com.crystalgraphics.api.paint.brush.CgTiling;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;

/**
 * CSS {@code border-image-repeat}: how the top and bottom edges, then the left and right, cover their length. The
 * middle follows both.
 *
 * <pre>{@code
 * border-image-repeat: stretch;        // the initial
 * border-image-repeat: round space;    // across: whole tiles, resized; down: whole tiles, spaced out
 * }</pre>
 *
 * @param horizontal {@code STRETCH}, {@code REPEAT}, {@code ROUND} or {@code SPACE}
 * @param vertical   as {@code horizontal}
 */
public record BorderImageRepeat(CgTiling horizontal, CgTiling vertical) {

    public static final BorderImageRepeat INITIAL = new BorderImageRepeat(CgTiling.STRETCH, CgTiling.STRETCH);

    /** One keyword for both axes, or two; null for anything else. */
    @Nullable
    public static BorderImageRepeat parse(String raw) {
        List<String> tokens = CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT));
        if (tokens.isEmpty() || tokens.size() > 2) return null;
        CgTiling horizontal = keyword(tokens.get(0)), vertical = keyword(tokens.get(tokens.size() - 1));
        return horizontal == null || vertical == null ? null : new BorderImageRepeat(horizontal, vertical);
    }

    @Nullable
    static CgTiling keyword(String token) {
        return switch (token) {
            case "stretch" -> CgTiling.STRETCH;
            case "repeat" -> CgTiling.REPEAT;
            case "round" -> CgTiling.ROUND;
            case "space" -> CgTiling.SPACE;
            default -> null;
        };
    }

    public String write() {
        return horizontal.name().toLowerCase(Locale.ROOT) + " " + vertical.name().toLowerCase(Locale.ROOT);
    }

    public static final class Value extends StyleValue<BorderImageRepeat> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable BorderImageRepeat doCompute(String raw) {
            return BorderImageRepeat.parse(raw);
        }
    }
}
