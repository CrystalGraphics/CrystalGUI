package com.crystalgui.style.property.visual.text;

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
        return !Float.isNaN(multiple);
    }

    /** @param inherited the size around the element */
    @Override
    public Float resolveAgainst(float inherited) {
        return multiple * inherited;
    }

    @Override
    protected @Nullable Float doCompute(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (isFontRelative()) return multiple * REFERENCE_FONT_SIZE;
        Float keyword = KEYWORDS.get(text);
        if (keyword != null) return keyword;
        CssLength length = CssLength.parse(raw);
        return length != null && length.unit() == CssLength.Unit.PX && length.value() >= 0f ? length.value() : null;
    }
}
