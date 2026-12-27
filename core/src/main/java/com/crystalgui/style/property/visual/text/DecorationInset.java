package com.crystalgui.style.property.visual.text;

import java.util.List;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * CSS {@code text-decoration-inset: <length-percentage>{1,2} | auto}: how much shorter than its text a line is at its start and
 * end. {@code auto} leaves a small gap, so two underlined words side by side read apart.
 *
 * <pre>{@code
 * a:link { text-decoration: underline; text-decoration-inset: 10% 2px; }   // percentages are of the box's width
 * }</pre>
 */
public record DecorationInset(LengthPercent start, LengthPercent end, boolean auto) {

    public static final DecorationInset NONE = new DecorationInset(LengthPercent.px(0f), LengthPercent.px(0f), false);

    @Nullable
    public static DecorationInset parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("auto")) return new DecorationInset(LengthPercent.px(1f), LengthPercent.px(1f), true);
        List<String> words = CssParsingUtil.splitTopLevelSpaces(text);
        if (words.isEmpty() || words.size() > 2) return null;
        LengthPercent start = LengthPercent.parse(words.get(0));
        LengthPercent end = words.size() == 2 ? LengthPercent.parse(words.get(1)) : start;
        return start == null || end == null ? null : new DecorationInset(start, end, false);
    }

    /** Partway between two insets; {@code auto} counts as the 1px it is drawn as. */
    public static DecorationInset interpolate(DecorationInset from, DecorationInset to, float t) {
        if (from.equals(to)) return from;
        // Under a blend `auto` is its 1px at the ends too
        if (t == 0f && !from.auto) return from;
        if (t == 1f && !to.auto) return to;
        return new DecorationInset(LengthPercent.lerp(from.start, to.start, t), LengthPercent.lerp(from.end, to.end, t), false);
    }

    @Override
    public String toString() {
        return auto ? "auto" : start.equals(end) ? start.toString() : start + " " + end;
    }
}
