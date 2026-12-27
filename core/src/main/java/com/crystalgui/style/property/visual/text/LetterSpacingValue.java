package com.crystalgui.style.property.visual.text;

import java.util.regex.Pattern;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

/** CSS {@code letter-spacing}: {@code normal}, or a length added after each character, in pixels or {@code em}. */
public final class LetterSpacingValue extends StyleValue<Float> implements FontRelative<Float> {

    private static final Pattern PERCENT = Pattern.compile("(?<![\\w.])(-?(?:\\d+(?:\\.\\d+)?|\\.\\d+))%");

    public LetterSpacingValue(String raw) {
        super(raw);
    }

    @Override
    @Nullable
    protected Float doCompute(String raw) {
        if (raw.trim().equalsIgnoreCase("normal")) return 0f;
        if (mixed(raw)) return pixels(raw, REFERENCE_FONT_SIZE);
        CssLength length = CssLength.parse(raw);
        if (length == null) return null;
        // A percentage is of the font size, as `em` is
        if (length.unit() == CssLength.Unit.PERCENT) return length.fraction() * REFERENCE_FONT_SIZE;
        return length.unit() == CssLength.Unit.EM ? length.value() * REFERENCE_FONT_SIZE : length.value();
    }

    @Override
    public boolean isFontRelative() {
        return mixed(rawValue) || rawValue.trim().endsWith("%") || !Float.isNaN(FontRelative.multipleIn(rawValue));
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        if (mixed(rawValue)) return pixels(rawValue, fontSize);
        float multiple = rawValue.trim().endsWith("%") ? CssLength.parse(rawValue).fraction()
                : FontRelative.multipleIn(rawValue);
        return multiple * fontSize;
    }

    /** Math over units only the font size turns into pixels, as {@code calc(40% + 50px)}. */
    private static boolean mixed(String raw) {
        return raw.indexOf('(') >= 0 && (raw.indexOf('%') >= 0 || FontRelative.mentionsEm(raw));
    }

    @Nullable
    private static Float pixels(String raw, float fontSize) {
        String written = PERCENT.matcher(raw).replaceAll(match -> Float.parseFloat(match.group(1)) * fontSize / 100f + "px");
        CssLength length = CssLength.parse(CssMath.fold(FontRelative.inPixels(written, fontSize)));
        return length == null || length.unit() != CssLength.Unit.PX ? null : length.value();
    }
}
