package com.crystalgui.style.property.visual.paint;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.color.StyleColorProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS Fill and Stroke 3's {@code stroke-color}: {@code <color>#}, one stroke layer each, the first on top.
 *
 * <pre>{@code
 * .stacked { stroke-width: 4px, 8px, 12px, 16px; stroke-color: white, #20D0F0, #2060E0, #5020A0; }
 * .marker  { stroke-color: currentcolor; }
 * }</pre>
 *
 * <ul>
 *   <li>Initially {@code transparent}: no stroke until a colour or {@code stroke-image} is given.</li>
 *   <li>Two lists of one length mix colour by colour in a transition; lists of different lengths swap at halfway.</li>
 * </ul>
 */
public record StrokeColorList(List<StyleColor> colors) {

    /** {@code transparent}, the initial value. */
    public static final StrokeColorList TRANSPARENT = new StrokeColorList(List.of(StyleColor.of(0)));

    public StrokeColorList {
        if (colors.isEmpty()) throw new IllegalArgumentException("a colour list needs a colour");
        colors = List.copyOf(colors);
    }

    /** One colour. */
    public static StrokeColorList of(StyleColor color) {
        return new StrokeColorList(List.of(color));
    }

    public String css() {
        List<String> out = new ArrayList<>(colors.size());
        StyleColorProperty writer = WRITER;
        for (StyleColor c : colors) out.add(writer.write(c));
        return String.join(", ", out);
    }

    public static StrokeColorList interpolate(StrokeColorList from, StrokeColorList to, float t) {
        if (from.colors.size() != to.colors.size()) return t < 0.5f ? from : to;
        List<StyleColor> out = new ArrayList<>(from.colors.size());
        for (int i = 0; i < from.colors.size(); i++) out.add(StyleColor.lerp(from.colors.get(i), to.colors.get(i), t));
        return new StrokeColorList(out);
    }

    private static final StyleColorProperty WRITER = new StyleColorProperty("stroke-color", StyleColor.of(0));

    /** Parses {@code <color>#}, {@code currentcolor} included; anything else is refused. */
    public static final class Value extends StyleValue<StrokeColorList> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected StrokeColorList doCompute(String raw) {
            List<StyleColor> out = new ArrayList<>();
            for (String part : CssParsingUtil.splitTopLevelCommas(raw.trim())) {
                StyleColor c = new StyleColorProperty.Value(part.trim()).compute();
                if (c == null) throw new IllegalArgumentException("not a colour: " + part.trim());
                out.add(c);
            }
            return new StrokeColorList(out);
        }
    }
}
