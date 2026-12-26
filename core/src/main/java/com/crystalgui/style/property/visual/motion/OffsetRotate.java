package com.crystalgui.style.property.visual.motion;

import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * CSS {@code offset-rotate: [auto | reverse] || <angle>}.
 *
 * <pre>{@code
 * offset-rotate: auto;           facing along the path
 * offset-rotate: reverse;        facing back
 * offset-rotate: auto 90deg;     a quarter turn from the path
 * offset-rotate: 0deg;           upright whatever the path does
 * }</pre>
 *
 * @param auto    whether the path's direction is added
 * @param degrees clockwise
 */
public record OffsetRotate(boolean auto, float degrees) {

    public static final OffsetRotate AUTO = new OffsetRotate(true, 0f);

    @Nullable
    public static OffsetRotate parse(String raw) {
        boolean auto = false;
        Float degrees = null;
        float turn = 0f;
        for (String word : CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT))) {
            if (word.equals("auto") || word.equals("reverse")) {
                if (auto) return null;
                auto = true;
                if (word.equals("reverse")) turn = 180f;
            } else {
                if (degrees != null || !word.matches(".*[a-z]")) return null;
                degrees = CssAngle.parseDegrees(word);
                if (degrees == null) return null;
            }
        }
        if (!auto && degrees == null) return null;
        return new OffsetRotate(auto, turn + (degrees == null ? 0f : degrees));
    }

    /** Part way to {@code to}: angles blend, a change of {@code auto} does not. */
    public static OffsetRotate lerp(OffsetRotate from, OffsetRotate to, float t) {
        if (from.auto != to.auto) return t < 0.5f ? from : to;
        return new OffsetRotate(from.auto, from.degrees + (to.degrees - from.degrees) * t);
    }

    @Override
    public String toString() {
        if (!auto) return degrees + "deg";
        return degrees == 0f ? "auto" : "auto " + degrees + "deg";
    }
}
