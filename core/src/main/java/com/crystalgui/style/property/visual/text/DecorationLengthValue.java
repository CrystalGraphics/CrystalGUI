package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code text-decoration-thickness} and {@code text-underline-offset}: a length, a percentage of the font size, or
 * {@code auto}, held as {@code NaN}. {@code from-font} is {@code NaN} too; the thickness holds its own as -1.
 */
public final class DecorationLengthValue extends StyleValue<Float> implements FontRelative<Float> {

    private static final Pattern PERCENT = Pattern.compile("(\\d*\\.?\\d+)%");

    public DecorationLengthValue(String raw) {
        super(percentAsEm(raw));
    }

    /** A percentage here is of the font size, which is what {@code em} counts. */
    private static String percentAsEm(String raw) {
        if (raw.indexOf('%') < 0) return raw;
        Matcher percent = PERCENT.matcher(raw);
        StringBuffer out = new StringBuffer();
        while (percent.find()) {
            percent.appendReplacement(out, new BigDecimal(percent.group(1)).movePointLeft(2).toPlainString() + "em");
        }
        return percent.appendTail(out).toString();
    }

    @Override
    @Nullable
    protected Float doCompute(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("auto") || text.equalsIgnoreCase("from-font")) return Float.NaN;
        return pixels(text, REFERENCE_FONT_SIZE);
    }

    @Nullable
    private static Float pixels(String text, float fontSize) {
        // Folded again, as a calc() mixing units is one length once its em and percentages are pixels
        CssLength length = CssLength.parse(FontRelative.mentionsEm(text)
                ? CssMath.fold(FontRelative.inPixels(text, fontSize)) : text);
        return length == null || length.unit() == CssLength.Unit.PERCENT ? null : length.value();
    }

    @Override
    public boolean isFontRelative() {
        return FontRelative.mentionsEm(rawValue);
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        return pixels(rawValue.trim(), fontSize);
    }
}
