package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssMath;
import dev.vfyjxf.taffy.style.CalcExpression;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * CSS {@code line-height: normal | <number>}.
 *
 * <p>{@code normal} — the CSS initial value — computes to {@link Float#NaN}, the sentinel meaning "take
 * the line box from the font's own metrics rather than from a multiple of {@code font-size}". Anything
 * else is a unitless multiplier, as in CSS.</p>
 *
 * <p>The sentinel keeps the property a plain {@code Float}, which is why it is worth the small
 * awkwardness: {@code Float} already has a codec, so inline {@code line-height} still crosses the wire,
 * and the existing float interpolator still applies to two numeric endpoints. A dedicated
 * {@code normal | <number>} union type would have neither until a codec was written for it. The
 * {@code NaN}-as-keyword idiom is already established here by {@code AutoFloatProperty}, which uses it
 * for {@code flex} and {@code aspect-ratio}.</p>
 *
 * <p><b>Resolving the sentinel needs a font, so it must not happen here.</b> {@link #doCompute} runs
 * during cascade resolution, which a dedicated server performs with no CrystalGraphics on the classpath
 * at all — see {@code TextField.paintOverlay}, the one place that turns {@code NaN} into pixels.</p>
 */
public class LineHeightValue extends StyleValue<Float> implements FontRelative<Float> {

    /** CSS's {@code normal}: derive the line box from the font. */
    public static final float NORMAL = Float.NaN;

    /** A length in pixels, which becomes a multiple of the element's font size; NaN for every other form. */
    private final float pixels;

    public LineHeightValue(String rawValue) {
        super(rawValue);
        CssLength length = CssLength.parse(rawValue.trim());
        pixels = length != null && length.unit() == CssLength.Unit.PX && length.value() >= 0f
                && !rawValue.trim().matches("[+-]?[\\d.eE+-]+") ? length.value() : Float.NaN;
    }

    /** Whether {@code lineHeight} is CSS's {@code normal} rather than a multiplier. */
    public static boolean isNormal(float lineHeight) {
        return Float.isNaN(lineHeight);
    }

    @Override
    protected @Nullable Float doCompute(String rawValue) {
        String trimmed = rawValue.trim();
        if (trimmed.equalsIgnoreCase("normal")) return NORMAL;
        if (!Float.isNaN(pixels)) return pixels / REFERENCE_FONT_SIZE;
        if (isMath()) return math(REFERENCE_FONT_SIZE);
        // `150%` and `1.5em` are one and a half of the font size, as the bare number is
        float scale = 1f;
        if (trimmed.endsWith("%")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
            scale = 0.01f;
        } else if (!Float.isNaN(FontRelative.multipleIn(trimmed))) {
            trimmed = trimmed.substring(0, trimmed.length() - 2);
        }
        try {
            float times = Float.parseFloat(trimmed) * scale;
            return times >= 0f ? times : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public boolean isFontRelative() {
        return !Float.isNaN(pixels) || isMath();
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        if (isMath()) return math(fontSize);
        return fontSize > 0f ? pixels / fontSize : 0f;
    }

    /** A {@code calc()} left after folding: percentages and pixels, or {@code em}, which wait for the font size. */
    private boolean isMath() {
        return rawValue.indexOf('(') >= 0;
    }

    /** {@code calc()} as a multiple of {@code fontSize}, which its percentages and {@code em} are of; never below 0. */
    @Nullable
    private Float math(float fontSize) {
        if (fontSize <= 0f) return 0f;
        String inPixels = FontRelative.inPixels(rawValue.trim(), fontSize);
        CssLength length = CssLength.parse(inPixels);
        Float height = null;
        if (length != null) {
            height = length.unit() == CssLength.Unit.PERCENT ? length.fraction() * fontSize : length.value();
        } else {
            CalcExpression mixed = CssMath.mixed(inPixels);
            if (mixed != null) height = mixed.resolve(fontSize);
        }
        return height == null ? null : Math.max(0f, height / fontSize);
    }
}
