package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgraphics.api.paint.effect.CgBevel;
import com.crystalgraphics.api.paint.effect.CgContour;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.color.ColorValue;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Ours: the computed {@code bevel} property, Photoshop's Bevel &amp; Emboss on text and pictures.
 *
 * <pre>{@code
 * bevel: inner 6px;                                   /* raised, rounded, lit from light-angle *{@literal /}
 * bevel: emboss 8px chisel down soften(2px);
 * bevel: inner 5px 200% gloss(ring) highlight(#FFF0C0 screen) shadow(#402000 80% multiply);
 * }</pre>
 *
 * <ul>
 *   <li>{@code <style> <size>} first: {@code inner}, {@code outer}, {@code emboss}, {@code pillow} or
 *       {@code stroke}. The rest in any order: a depth in percent, {@code smooth} or {@code chisel}, {@code up} or
 *       {@code down}, {@code soften()}, {@code gloss()}, {@code profile()}, {@code highlight()}, {@code shadow()}.</li>
 *   <li>{@code highlight()} and {@code shadow()} each take a colour, an opacity in percent and a blend mode.</li>
 *   <li>{@code none} is {@link #NONE}.</li>
 * </ul>
 */
public record Bevel(CgBevel.Style style, float size, boolean sizeEm, float depth, boolean smooth, boolean up,
                    float soften, @Nullable CgContour gloss, @Nullable CgContour profile, Side highlight, Side shadow) {

    /** One side's colour, opacity and blend mode. */
    public record Side(int argb, float opacity, PaintBlend blend) {
    }

    /** Photoshop's: white screened and black multiplied, each at 75%. */
    public static final Side HIGHLIGHT = new Side(0xFFFFFFFF, 0.75f, PaintBlend.parse("screen"));
    public static final Side SHADOW = new Side(0xFF000000, 0.75f, PaintBlend.parse("multiply"));

    /** {@code none}. */
    public static final Bevel NONE = new Bevel(null, 0f, false, 0f, true, true, 0f, null, null, HIGHLIGHT, SHADOW);

    public boolean isNone() {
        return style == null;
    }

    /** The engine's bevel, its sizes in pixels at {@code fontSize}. */
    public CgBevel engine(float fontSize) {
        return new CgBevel(style, smooth, depth, Math.max(0.01f, sizeEm ? size * fontSize : size), up, soften, gloss,
                profile);
    }

    /** Null where {@code raw} is no bevel. */
    @Nullable
    public static Bevel parse(String raw) {
        List<String> tokens = CssParsingUtil.splitComponents(raw.trim());
        if (raw.trim().equalsIgnoreCase("none")) return NONE;
        if (tokens.size() < 2) return null;
        CgBevel.Style style = null;
        for (CgBevel.Style s : CgBevel.Style.values()) if (s.id().equalsIgnoreCase(tokens.get(0))) style = s;
        CssLength size = CssLength.parse(tokens.get(1));
        if (style == null || size == null || size.unit() == CssLength.Unit.PERCENT || !(size.value() > 0f)) return null;
        float depth = 1f, soften = 0f;
        boolean smooth = true, up = true;
        CgContour gloss = null, profile = null;
        Side highlight = HIGHLIGHT, shadow = SHADOW;
        for (int i = 2; i < tokens.size(); i++) {
            String token = tokens.get(i).toLowerCase(Locale.ROOT);
            String inside = token.endsWith(")") ? token.substring(token.indexOf('(') + 1, token.length() - 1).trim() : null;
            if (token.equals("smooth") || token.equals("chisel")) {
                smooth = token.equals("smooth");
            } else if (token.equals("up") || token.equals("down")) {
                up = token.equals("up");
            } else if (token.endsWith("%")) {
                Float value = fraction(token);
                if (value == null || value > 10f) return null;
                depth = value;
            } else if (inside == null) {
                return null;
            } else if (token.startsWith("soften(")) {
                CssLength length = CssLength.parse(inside);
                if (length == null || length.unit() != CssLength.Unit.PX || length.value() < 0f) return null;
                soften = length.value();
            } else if (token.startsWith("gloss(")) {
                if ((gloss = CgContour.parse(inside)) == null) return null;
            } else if (token.startsWith("profile(")) {
                if ((profile = CgContour.parse(inside)) == null) return null;
            } else if (token.startsWith("highlight(")) {
                if ((highlight = side(inside, highlight)) == null) return null;
            } else if (token.startsWith("shadow(")) {
                if ((shadow = side(inside, shadow)) == null) return null;
            } else {
                return null;
            }
        }
        return new Bevel(style, size.value(), size.unit() == CssLength.Unit.EM, depth, smooth, up, soften, gloss,
                profile, highlight, shadow);
    }

    @Nullable
    private static Side side(String inside, Side from) {
        int argb = from.argb();
        float opacity = from.opacity();
        PaintBlend blend = from.blend();
        for (String token : CssParsingUtil.splitComponents(inside)) {
            Integer colour = ColorValue.parseCssColor(token);
            if (colour != null) {
                argb = colour;
            } else if (PaintBlend.parse(token) != null) {
                blend = PaintBlend.parse(token);
            } else {
                Float value = token.endsWith("%") ? fraction(token) : null;
                if (value == null || value > 1f) return null;
                opacity = value;
            }
        }
        return new Side(argb, opacity, blend);
    }

    @Nullable
    private static Float fraction(String percent) {
        try {
            float value = Float.parseFloat(percent.substring(0, percent.length() - 1)) / 100f;
            return value >= 0f ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String number(float v) {
        return v == (long) v ? String.valueOf((long) v) : String.valueOf(v);
    }

    private static String write(Side side) {
        return CgColor.toHex(side.argb()) + " " + number(side.opacity() * 100f) + "% " + side.blend().css();
    }

    @Override
    public String toString() {
        if (isNone()) return "none";
        StringBuilder out = new StringBuilder(style.id()).append(' ').append(number(size)).append(sizeEm ? "em" : "px");
        if (depth != 1f) out.append(' ').append(number(depth * 100f)).append('%');
        if (!smooth) out.append(" chisel");
        if (!up) out.append(" down");
        if (soften != 0f) out.append(" soften(").append(number(soften)).append("px)");
        if (gloss != null) out.append(" gloss(").append(gloss.text()).append(')');
        if (profile != null) out.append(" profile(").append(profile.text()).append(')');
        if (!highlight.equals(HIGHLIGHT)) out.append(" highlight(").append(write(highlight)).append(')');
        if (!shadow.equals(SHADOW)) out.append(" shadow(").append(write(shadow)).append(')');
        return out.toString();
    }
}
