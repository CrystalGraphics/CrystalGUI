package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.border.LengthPercent;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * CSS {@code text-indent: <length-percentage> && hanging? && each-line?}.
 *
 * <pre>{@code
 * text-indent: 2em;                the first line starts two characters in
 * text-indent: 2em hanging;        every line but the first does
 * text-indent: 10% each-line;      the first line, and the first after each newline
 * }</pre>
 *
 * @param amount a percentage is of the text's own width
 */
public record TextIndent(LengthPercent amount, boolean hanging, boolean eachLine) {

    public static final TextIndent NONE = new TextIndent(LengthPercent.ZERO, false, false);

    @Nullable
    public static TextIndent parse(String raw) {
        LengthPercent amount = null;
        boolean hanging = false, eachLine = false;
        for (String word : CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT))) {
            if (word.equals("hanging") && !hanging) {
                hanging = true;
            } else if (word.equals("each-line") && !eachLine) {
                eachLine = true;
            } else if (amount == null && (amount = LengthPercent.parse(word)) != null) {
                continue;
            } else {
                return null;
            }
        }
        return amount == null ? null : new TextIndent(amount, hanging, eachLine);
    }

    @Override
    public String toString() {
        return amount + (hanging ? " hanging" : "") + (eachLine ? " each-line" : "");
    }

    /** Partway between two indents. One that adds or drops {@code hanging} or {@code each-line} changes halfway. */
    public static TextIndent interpolate(TextIndent from, TextIndent to, float t) {
        if (from.hanging != to.hanging || from.eachLine != to.eachLine) return t < 0.5f ? from : to;
        return new TextIndent(LengthPercent.lerp(from.amount, to.amount, t), from.hanging, from.eachLine);
    }
}
