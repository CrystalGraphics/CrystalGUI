package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssMath;
import dev.vfyjxf.taffy.style.CalcExpression;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

/**
 * CSS {@code font-size}: a length, a percentage, {@code xx-small} to {@code xxx-large}, {@code larger} or
 * {@code smaller}.
 *
 * <pre>
 *   font-size: 20px;
 *   font-size: large;     18px, as a browser's
 *   font-size: 1.5em;     half again the size around it; 150% is the same
 *   font-size: larger;    1.2 times the size around it
 *   font-size: 10;        dropped with a warning: a length needs its unit
 * </pre>
 *
 * <p>Unlike an {@code em} anywhere else, one here is of the size the element inherits.</p>
 */
public final class FontSizeValue extends StyleValue<Float> implements FontRelative<Float> {

    private static final Map<String, Float> KEYWORDS = Map.of("xx-small", 9f, "x-small", 10f, "small", 13f,
            "medium", 16f, "large", 18f, "x-large", 24f, "xx-large", 32f, "xxx-large", 48f, "math", Float.NaN);

    /** Chromium's keyword sizes where the family is {@code monospace} alone, of 13px, beside the ones above. */
    private static final float[][] MONOSPACE = {{9f, 9f}, {10f, 10f}, {13f, 12f}, {16f, 13f}, {18f, 16f}, {24f, 20f},
            {32f, 26f}, {48f, 39f}};

    /**
     * The keyword's size where the family is {@code monospace} alone, for a keyword of {@code pixels} elsewhere:
     * {@code monospace(16f)}, which is {@code medium}, is 13.
     */
    public static float monospace(float pixels) {
        for (float[] each : MONOSPACE) {
            if (each[0] == pixels) return each[1];
        }
        return pixels;
    }

    /** The size the keyword written comes to, or NaN where no keyword of a size of its own is. */
    public float keyword() {
        Float pixels = KEYWORDS.get(rawValue.trim().toLowerCase(Locale.ROOT));
        return pixels == null ? Float.NaN : pixels;
    }

    /** How many of the inherited size this is, or NaN for a size of its own. */
    private final float multiple;

    public FontSizeValue(String raw) {
        super(raw);
        this.multiple = multipleOf(raw.trim().toLowerCase(Locale.ROOT));
    }

    private static float multipleOf(String text) {
        if (text.equals("larger")) return 1.2f;
        if (text.equals("smaller")) return 1f / 1.2f;
        // `math` is the inherited size outside MathML
        if (text.equals("math")) return 1f;
        CssLength length = CssLength.parse(text);
        if (length == null || length.value() < 0f) return Float.NaN;
        if (length.unit() == CssLength.Unit.EM) return length.value();
        return length.unit() == CssLength.Unit.PERCENT ? length.fraction() : Float.NaN;
    }

    @Override
    public boolean isFontRelative() {
        return !Float.isNaN(multiple) || isMath() && (rawValue.indexOf('%') >= 0 || FontRelative.mentionsEm(rawValue));
    }

    /** A {@code calc()} left after folding: percentages and pixels, or {@code em}, which wait for the element. */
    private boolean isMath() {
        return rawValue.indexOf('(') >= 0;
    }

    /** {@code calc()}'s pixels where a percentage and an {@code em} are of {@code inherited}, never below 0. */
    @Nullable
    private Float mathPixels(float inherited) {
        String inPixels = FontRelative.inPixels(rawValue.trim(), inherited);
        CssLength length = CssLength.parse(inPixels);
        if (length != null) {
            return Math.max(0f, length.unit() == CssLength.Unit.PERCENT ? length.fraction() * inherited : length.value());
        }
        CalcExpression mixed = CssMath.mixed(inPixels);
        return mixed == null ? null : Math.max(0f, mixed.resolve(inherited));
    }

    /** @param inherited the size around the element */
    @Override
    public Float resolveAgainst(float inherited) {
        return isMath() ? mathPixels(inherited) : multiple * inherited;
    }

    @Override
    protected @Nullable Float doCompute(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (isMath()) return mathPixels(REFERENCE_FONT_SIZE);
        if (isFontRelative()) return multiple * REFERENCE_FONT_SIZE;
        Float keyword = KEYWORDS.get(text);
        if (keyword != null) return keyword;
        CssLength length = CssLength.parse(raw);
        return length != null && length.unit() == CssLength.Unit.PX && length.value() >= 0f ? length.value() : null;
    }
}
