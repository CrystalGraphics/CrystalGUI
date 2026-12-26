package com.crystalgui.style.property.layout.dimension;

import com.crystalgui.style.property.StyleProperty;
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

    private TaffyDimension interpolate(TaffyDimension from, TaffyDimension to, float interpolation) {
        // Only interpolate if both values are the same numeric type (LENGTH or PERCENT)
        if (from.isLength() && to.isLength()) {
            // Interpolate lengths
            float interpolated = from.getValue() + (to.getValue() - from.getValue()) * interpolation;
            return TaffyDimension.length(interpolated);
        } else if (from.isPercent() && to.isPercent()) {
            // Interpolate percentages
            float interpolated = from.getValue() + (to.getValue() - from.getValue()) * interpolation;
            return TaffyDimension.percent(interpolated);
        }

        TaffyDimension sized = mixSizes(from, to, interpolation);
        if (sized != null) return sized;
        // For different types or auto, use binary snap
        return interpolation < 0.5f ? from : to;
    }

    /**
     * A {@code calc-size()} against a length or another of its basis: both as {@code calc-size(basis, ...)}, their
     * calculations mixed, as CSS Values 5 interpolates them. So {@code 0px} to {@code calc-size(auto, size)} is
     * {@code calc-size(auto, size * 0.5)} halfway, which layout resolves against the contents it measures.
     */
    @Nullable
    private static TaffyDimension mixSizes(TaffyDimension from, TaffyDimension to, float p) {
        CalcSize a = CalcSize.is(from) ? (CalcSize) from.getCalcExpression() : null;
        CalcSize b = CalcSize.is(to) ? (CalcSize) to.getCalcExpression() : null;
        if (a == null && b == null) return null;
        if (a == null && !from.isLength() || b == null && !to.isLength()) return null;
        TaffyDimension basis = a != null ? a.basis() : b.basis();
        if (a != null && b != null && !a.basis().equals(b.basis())) return null;
        CalcExpression fromSize = a != null ? a.expression() : constant(from.getValue());
        CalcExpression toSize = b != null ? b.expression() : constant(to.getValue());
        String fromText = a != null ? inner(a) : px(from.getValue());
        String toText = b != null ? inner(b) : px(to.getValue());
        float q = 1f - p;
        String text = String.format(Locale.ROOT, "calc-size(%s, (%s) * %.5f + (%s) * %.5f)", basisText(a != null ? a : b), fromText, q,
                toText, p);
        return TaffyDimension.calc(new CalcSize(text, basis,
                size -> fromSize.resolve(size) * q + toSize.resolve(size) * p));
    }

    private static CalcExpression constant(float pixels) {
        return size -> pixels;
    }

    /** What follows the basis in {@code calc-size(basis, ...)}. */
    private static String inner(CalcSize size) {
        String text = size.text();
        int comma = text.indexOf(',');
        return comma < 0 ? text : text.substring(comma + 1, text.length() - 1).trim();
    }

    /** The basis as written: {@code auto} in {@code calc-size(auto, size)}. */
    private static String basisText(CalcSize size) {
        String text = size.text();
        int open = text.indexOf('('), comma = text.indexOf(',');
        return open < 0 || comma < open ? "auto" : text.substring(open + 1, comma).trim();
    }

    private static String px(float value) {
        return String.format(Locale.ROOT, "%.3fpx", value);
    }
}