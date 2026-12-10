package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgraphics.api.paint.effect.CgContour;
import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.color.ColorValue;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Ours: the computed {@code satin} property, Photoshop's Satin on text and pictures.
 *
 * <pre>{@code
 * satin: 19deg 11px 14px;                                  /* black multiplied at 50% *{@literal /}
 * satin: 120deg 8px 6px white 70% screen contour(ring) invert;
 * }</pre>
 *
 * <ul>
 *   <li>First the angle the two copies part along, counterclockwise from the right, how far, and how soft.</li>
 *   <li>Then any of a colour, an opacity in percent, a blend mode, {@code contour()} and {@code invert}.</li>
 *   <li>{@code none} is {@link #NONE}.</li>
 * </ul>
 */
public record Satin(float angle, float distance, float size, int argb, float opacity, @Nullable PaintBlend blend,
                    @Nullable CgContour contour, boolean invert) {

    public static final Satin NONE = new Satin(0f, 0f, 0f, 0, 0f, null, null, false);

    public boolean isNone() {
        return blend == null;
    }

    /**
     * Between two satins, for a transition. The numbers and colour move, and {@code none} fades into a satin. Where
     * the two differ in blend mode, curve or {@code invert}, the first fades out and the second fades in.
     */
    public static Satin interpolate(Satin from, Satin to, float t) {
        if (from.equals(to)) return to;
        if (from.isNone()) from = to.faded(0f);
        if (to.isNone()) to = from.faded(0f);
        float clamped = Math.min(1f, Math.max(0f, t));
        if (!from.blend.equals(to.blend) || !Objects.equals(from.contour, to.contour) || from.invert != to.invert) {
            return clamped < 0.5f ? from.faded(1f - 2f * clamped) : to.faded(2f * clamped - 1f);
        }
        return new Satin(from.angle + (to.angle - from.angle) * t, from.distance + (to.distance - from.distance) * t,
                Math.max(0f, from.size + (to.size - from.size) * t),
                CgColor.lerpArgbPremultiplied(from.argb, to.argb, clamped),
                from.opacity + (to.opacity - from.opacity) * clamped, from.blend, from.contour, from.invert);
    }

    private Satin faded(float strength) {
        return new Satin(angle, distance, size, argb, opacity * strength, blend, contour, invert);
    }

    /** Null where {@code raw} is no satin. */
    @Nullable
    public static Satin parse(String raw) {
        if (raw.trim().equalsIgnoreCase("none")) return NONE;
        List<String> tokens = CssParsingUtil.splitComponents(raw.trim());
        if (tokens.size() < 3) return null;
        Float angle = CssAngle.parseDegrees(tokens.get(0));
        CssLength distance = CssLength.parse(tokens.get(1)), size = CssLength.parse(tokens.get(2));
        if (angle == null || !pixels(distance) || !pixels(size) || size.value() < 0f) return null;
        int argb = 0xFF000000;
        float opacity = 0.5f;
        PaintBlend blend = PaintBlend.parse("multiply");
        CgContour contour = null;
        boolean invert = false;
        for (int i = 3; i < tokens.size(); i++) {
            String token = tokens.get(i).toLowerCase(Locale.ROOT);
            Integer colour = ColorValue.parseCssColor(token);
            if (colour != null) {
                argb = colour;
            } else if (PaintBlend.parse(token) != null) {
                blend = PaintBlend.parse(token);
            } else if (token.equals("invert")) {
                invert = true;
            } else if (token.startsWith("contour(") && token.endsWith(")")) {
                if ((contour = CgContour.parse(token.substring(8, token.length() - 1))) == null) return null;
            } else if (token.endsWith("%")) {
                try {
                    opacity = Float.parseFloat(token.substring(0, token.length() - 1)) / 100f;
                } catch (NumberFormatException e) {
                    return null;
                }
                if (!(opacity >= 0f && opacity <= 1f)) return null;
            } else {
                return null;
            }
        }
        return new Satin(angle, distance.value(), size.value(), argb, opacity, blend, contour, invert);
    }

    private static boolean pixels(@Nullable CssLength length) {
        return length != null && length.unit() == CssLength.Unit.PX;
    }

    private static String number(float v) {
        return v == (long) v ? String.valueOf((long) v) : String.valueOf(v);
    }

    @Override
    public String toString() {
        if (isNone()) return "none";
        return number(angle) + "deg " + number(distance) + "px " + number(size) + "px " + CgColor.toHex(argb) + " "
                + number(opacity * 100f) + "% " + blend.css()
                + (contour == null ? "" : " contour(" + contour.text() + ")") + (invert ? " invert" : "");
    }
}
