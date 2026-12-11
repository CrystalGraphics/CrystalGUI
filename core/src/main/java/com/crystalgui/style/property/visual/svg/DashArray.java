package com.crystalgui.style.property.visual.svg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.border.LengthPercent;

/**
 * {@code stroke-dasharray}: {@code none}, or on and off lengths that repeat along a stroke, as pixels, percentages of
 * the viewport's diagonal, or bare numbers.
 *
 * <pre>{@code
 * stroke-dasharray: 8 4;          // 8 on, 4 off
 * stroke-dasharray: 5%, 2%, 1%;   // an odd count repeats once, as SVG does
 * }</pre>
 *
 * @param items the lengths; empty for a solid stroke
 */
public record DashArray(List<LengthPercent> items) {

    public static final DashArray NONE = new DashArray(List.of());

    /** What {@code raw} says, or null: a negative length, or a word that is none. */
    @Nullable
    public static DashArray parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("none")) return NONE;
        List<LengthPercent> out = new ArrayList<>();
        for (String word : CssParsingUtil.splitTopLevelSpaces(text.replace(",", " "))) {
            if (word.isBlank()) continue;
            // A bare number is user units, which are pixels
            LengthPercent length = word.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)") ? LengthPercent.px(Float.parseFloat(word))
                    : LengthPercent.parse(word.toLowerCase(Locale.ROOT));
            if (length == null || length.value < 0f) return null;
            out.add(length);
        }
        return out.isEmpty() ? null : new DashArray(List.copyOf(out));
    }

    /**
     * The pattern in pixels for a stroke of a shape whose viewport diagonal is {@code diagonal} long, doubled where odd, or
     * empty where it draws nothing different from solid (no items, or every one zero).
     */
    public float[] resolve(float diagonal) {
        float total = 0f;
        float[] one = new float[items.size()];
        for (int i = 0; i < one.length; i++) {
            one[i] = items.get(i).resolve(diagonal);
            total += one[i];
        }
        if (one.length == 0 || total <= 0f) return new float[0];
        if (one.length % 2 == 0) return one;
        float[] twice = new float[one.length * 2];
        System.arraycopy(one, 0, twice, 0, one.length);
        System.arraycopy(one, 0, twice, one.length, one.length);
        return twice;
    }

    public String css() {
        if (items.isEmpty()) return "none";
        StringBuilder out = new StringBuilder();
        for (LengthPercent item : items) {
            if (!out.isEmpty()) out.append(' ');
            out.append(item.percent ? item.value * 100f + "%" : item.value + "px");
        }
        return out.toString();
    }
}
