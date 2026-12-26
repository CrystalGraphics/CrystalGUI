package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import dev.vfyjxf.taffy.style.CalcExpression;
import org.jetbrains.annotations.Nullable;

/**
 * {@code text-decoration-thickness} and {@code text-underline-offset}: a length, a percentage of the font size, or
 * {@code auto} (and for the thickness, {@code from-font}), held as {@code NaN}, for the font's own.
 */
public final class DecorationLengthValue extends StyleValue<Float> implements FontRelative<Float> {

    private final boolean fromFont;

    /** @param fromFont whether {@code from-font} is a value, as it is for the thickness alone */
    public DecorationLengthValue(String raw, boolean fromFont) {
        super(raw);
        this.fromFont = fromFont;
    }

    @Override
    @Nullable
    protected Float doCompute(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("auto") || fromFont && text.equalsIgnoreCase("from-font")) return Float.NaN;
        return pixels(text, REFERENCE_FONT_SIZE);
    }

    @Override
    public boolean isFontRelative() {
        return rawValue.indexOf('%') >= 0 || FontRelative.mentionsEm(rawValue);
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        Float pixels = pixels(rawValue.trim(), fontSize);
        return pixels == null ? Float.NaN : pixels;
    }

    /** A percentage is of the font size, as {@code em} is, alone or inside a {@code calc()}. */
    @Nullable
    private static Float pixels(String text, float fontSize) {
        String inPixels = FontRelative.inPixels(text, fontSize);
        CssLength length = CssLength.parse(inPixels);
        if (length != null) return length.unit() == CssLength.Unit.PERCENT ? length.fraction() * fontSize : length.value();
        CalcExpression mixed = CssMath.mixed(inPixels);
        return mixed == null ? null : mixed.resolve(fontSize);
    }
}
