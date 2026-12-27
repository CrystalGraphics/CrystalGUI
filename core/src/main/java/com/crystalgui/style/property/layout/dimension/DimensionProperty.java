package com.crystalgui.style.property.layout.dimension;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LengthMix;
import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.TaffyDimension;
import java.util.Locale;
import javax.annotation.Nullable;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class DimensionProperty extends StyleProperty<TaffyDimension> {
    public DimensionProperty(String name, TaffyDimension initialValue) {
        super(name, TaffyDimension.class, initialValue, DimensionValue::new);
        setAllowTransition(true);
        setInterpolator(this::interpolate);
    }

    @Override
    public String write(TaffyDimension value) {
        // Its own toString() keeps none of a calc()
        return value.isCalc() ? value.getCalcExpression().toString() : super.write(value);
    }

    private TaffyDimension interpolate(TaffyDimension from, TaffyDimension to, float interpolation) {
        TaffyDimension sized = mixSizes(from, to, interpolation);
        if (sized != null) return sized;
        TaffyDimension mixed = LengthMix.of(from, to, interpolation);
        // `auto` and the sizing keywords have nothing between them and a length
        return mixed != null ? mixed : interpolation < 0.5f ? from : to;
    }

    /**
     * A {@code calc-size()} against a length, a percentage or another whose basis agrees: both as
     * {@code calc-size(basis, ...)}, their calculations mixed, as CSS Values 5 interpolates them. So {@code 0px} to
     * {@code calc-size(auto, size)} is {@code calc-size(auto, size * 0.5)} halfway, which layout resolves against the
     * contents it measures. The basis's own word is {@code calc-size(word, size)}, so {@code auto} to
     * {@code calc-size(auto, size * 2)} mixes too. {@code any} and a definite basis agree with every other.
     */
    @Nullable
    private static TaffyDimension mixSizes(TaffyDimension from, TaffyDimension to, float p) {
        CalcSize a = CalcSize.is(from) ? (CalcSize) from.getCalcExpression() : null;
        CalcSize b = CalcSize.is(to) ? (CalcSize) to.getCalcExpression() : null;
        if (a == null && b == null) return null;
        if (a != null && a.spread() > CalcSize.BLENDS || b != null && b.spread() > CalcSize.BLENDS) return null;
        TaffyDimension first = a != null ? a.basis() : null, second = b != null ? b.basis() : null;
        if (first != null && second != null && !first.equals(second) && !(proportional(first) && proportional(second))) return null;
        TaffyDimension basis = first != null ? first : second;
        if (a == null && !definite(from) && !from.equals(basis) || b == null && !definite(to) && !to.equals(basis)) return null;
        CalcSize.Calculation fromSize = a != null ? a.calculation() : plain(from);
        CalcSize.Calculation toSize = b != null ? b.calculation() : plain(to);
        String fromText = a != null ? inner(a) : written(from);
        String toText = b != null ? inner(b) : written(to);
        String word = basis == null ? "any" : proportional(basis) ? written(basis)
                : basis.getType().name().toLowerCase(Locale.ROOT).replace('_', '-');
        float q = 1f - p;
        String text = String.format(Locale.ROOT, "calc-size(%s, (%s) * %.5f + (%s) * %.5f)", word, fromText, q, toText, p);
        int spread = Math.max(a != null ? a.spread() : 1, b != null ? b.spread() : 1);
        return TaffyDimension.calc(new CalcSize(text, basis,
                (size, container) -> fromSize.resolve(size, container) * q + toSize.resolve(size, container) * p, spread));
    }

    private static boolean proportional(TaffyDimension basis) {
        return basis.isPercent() || basis.isCalc();
    }

    private static boolean definite(TaffyDimension size) {
        return size.isLength() || size.isPercent() || size.isCalc();
    }

    /** A length, a percentage, a {@code calc()} or the basis's word, as a calculation. */
    private static CalcSize.Calculation plain(TaffyDimension end) {
        if (!definite(end)) return (size, container) -> size;
        if (end.isCalc()) {
            CalcExpression expression = end.getCalcExpression();
            return (size, container) -> expression.resolve(container);
        }
        float value = end.getValue();
        return end.isPercent() ? (size, container) -> value * container : (size, container) -> value;
    }

    private static String written(TaffyDimension end) {
        if (end.isLength()) return px(end.getValue());
        if (end.isPercent()) return String.format(Locale.ROOT, "%.4f%%", end.getValue() * 100f);
        return end.isCalc() ? end.getCalcExpression().toString() : "size";
    }

    /** What follows the basis in {@code calc-size(basis, ...)}. */
    private static String inner(CalcSize size) {
        String text = size.text();
        int comma = text.indexOf(',');
        return comma < 0 ? text : text.substring(comma + 1, text.length() - 1).trim();
    }

    private static String px(float value) {
        return String.format(Locale.ROOT, "%.3fpx", value);
    }
}