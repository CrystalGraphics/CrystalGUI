package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssMath;
import dev.vfyjxf.taffy.style.CalcExpression;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * CSS {@code line-height: normal | <number> | <length> | <percentage>}.
 *
 * <p>The computed value is one {@code Float} in three forms: {@link #NORMAL} (NaN), a multiplier of the font size
 * (zero or more), or a height in pixels kept negative. A multiplier is inherited as written, so each element
 * multiplies its own font size; {@code px}, {@code %} and {@code em} compute to pixels, which children inherit.
 * Read it with {@link #pixels}:</p>
 *
 * <pre>{@code
 * float height = LineHeightValue.pixels(general.lineHeight(), general.fontSize());
 * if (Float.isNaN(height)) height = font.getLayoutMetrics().getLineHeight();   // normal
 * }</pre>
 *
 * <p>Nothing here needs a font: {@code normal} is turned into pixels by whoever draws the text.</p>
 */
public class LineHeightValue extends StyleValue<Float> implements FontRelative<Float> {

    /** CSS's {@code normal}: derive the line box from the font. */
    public static final float NORMAL = Float.NaN;

    /** A length in pixels; NaN for every other form. */
    private final float length;
    /** The multiple of the font size a {@code %} or {@code em} asks for; NaN for every other form. */
    private final float ofFont;

    public LineHeightValue(String rawValue) {
        super(rawValue);
        String trimmed = rawValue.trim();
        CssLength parsed = CssLength.parse(trimmed);
        length = parsed != null && parsed.unit() == CssLength.Unit.PX && parsed.value() >= 0f
                && !trimmed.matches("[+-]?[\\d.eE+-]+") ? parsed.value() : Float.NaN;
        float times = Float.NaN;
        if (trimmed.endsWith("%")) {
            times = number(trimmed.substring(0, trimmed.length() - 1)) / 100f;
        } else if (!Float.isNaN(FontRelative.multipleIn(trimmed))) {
            times = FontRelative.multipleIn(trimmed);
        }
        ofFont = times >= 0f ? times : Float.NaN;
    }

    /** Whether {@code lineHeight} is CSS's {@code normal}. */
    public static boolean isNormal(float lineHeight) {
        return Float.isNaN(lineHeight);
    }

    /** The height of a line box in pixels, for a computed {@code line-height}; NaN for {@code normal}. */
    public static float pixels(float lineHeight, float fontSize) {
        return lineHeight < 0f ? -lineHeight : lineHeight * fontSize;
    }

    private static float number(String text) {
        try {
            return Float.parseFloat(text);
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }

    @Override
    protected @Nullable Float doCompute(String rawValue) {
        String trimmed = rawValue.trim();
        if (trimmed.equalsIgnoreCase("normal")) return NORMAL;
        if (isFontRelative()) return resolveAgainst(REFERENCE_FONT_SIZE);
        float times = number(trimmed);
        return times >= 0f ? times : null;
    }

    @Override
    public boolean isFontRelative() {
        return !Float.isNaN(length) || !Float.isNaN(ofFont) || isMath();
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        if (isMath()) return math(fontSize);
        return -(Float.isNaN(length) ? ofFont * fontSize : length);
    }

    /** A {@code calc()} left after folding: percentages and pixels, or {@code em}, which wait for the font size. */
    private boolean isMath() {
        return rawValue.indexOf('(') >= 0;
    }

    /** {@code calc()}'s height, kept negative as a length's is; its percentages and {@code em} are of {@code fontSize}. */
    @Nullable
    private Float math(float fontSize) {
        String inPixels = FontRelative.inPixels(rawValue.trim(), fontSize);
        CssLength read = CssLength.parse(inPixels);
        if (read != null) {
            return -Math.max(0f, read.unit() == CssLength.Unit.PERCENT ? read.fraction() * fontSize : read.value());
        }
        CalcExpression mixed = CssMath.mixed(inPixels);
        return mixed == null ? null : -Math.max(0f, mixed.resolve(fontSize));
    }
}
