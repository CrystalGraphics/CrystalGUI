package com.crystalgui.style.property.visual.paint;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.text.FontRelativeLengthValue;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS Fill and Stroke 3's {@code stroke-width}: {@code <length-percentage>#}, one width per stroke layer, repeated
 * when there are more layers than widths.
 *
 * <pre>{@code
 * .stacked { stroke-width: 4px, 8px, 12px, 16px; }
 * .title   { stroke-width: 0.05em; }          // a twentieth of the font size
 * .title   { stroke-width: 5%; }              // the same: on text a percentage is of the font size
 * }</pre>
 *
 * <ul>
 *   <li>A percentage is of the font size, not of the viewport as the spec has it:
 *       on text, a stroke that scales with the letters is what a percentage is for.</li>
 *   <li>A plain number is pixels, as SVG lets it be written.</li>
 *   <li>Negative widths are refused; a zero width draws no stroke for its layer.</li>
 * </ul>
 */
public record StrokeWidthList(List<LengthPercent> widths) {

    /** {@code 1px}, the initial value. */
    public static final StrokeWidthList ONE = new StrokeWidthList(List.of(LengthPercent.px(1f)));

    public StrokeWidthList {
        if (widths.isEmpty()) throw new IllegalArgumentException("a width list needs a width");
        widths = List.copyOf(widths);
    }

    /** One width. */
    public static StrokeWidthList of(LengthPercent width) {
        return new StrokeWidthList(List.of(width));
    }

    /** The width of layer {@code i}, the list repeated. */
    public LengthPercent at(int i) {
        return widths.get(i % widths.size());
    }

    public String css() {
        List<String> out = new ArrayList<>(widths.size());
        for (LengthPercent w : widths) out.add(w.toString());
        return String.join(", ", out);
    }

    public static StrokeWidthList interpolate(StrokeWidthList from, StrokeWidthList to, float t) {
        if (from.widths.size() != to.widths.size()) return t < 0.5f ? from : to;
        List<LengthPercent> out = new ArrayList<>(from.widths.size());
        for (int i = 0; i < from.widths.size(); i++) {
            LengthPercent a = from.widths.get(i), b = to.widths.get(i);
            if (a.percent != b.percent) return t < 0.5f ? from : to;
            float v = a.value + (b.value - a.value) * t;
            out.add(a.percent ? LengthPercent.percent(v) : LengthPercent.px(v));
        }
        return new StrokeWidthList(out);
    }

    /** Parses {@code <length-percentage>#}, {@code em} included. */
    public static final class Value extends StyleValue<StrokeWidthList> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected StrokeWidthList doCompute(String raw) {
            List<LengthPercent> out = new ArrayList<>();
            for (String part : CssParsingUtil.splitTopLevelCommas(raw.trim())) {
                LengthPercent w = new FontRelativeLengthValue(part.trim()).compute();
                if (w == null) w = LengthPercent.parseOrNumber(part);
                if (w == null || w.value < 0f) throw new IllegalArgumentException("not a stroke width: " + part.trim());
                out.add(w);
            }
            return new StrokeWidthList(out);
        }
    }
}
