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
     * A {@code calc-size()} against a length or another of its basis: both as {@code calc-size(basis, ...)}, their
     * calculations mixed, as CSS Values 5 interpolates them. So {@code 0px} to {@code calc-size(auto, size)} is
     * {@code calc-size(auto, size * 0.5)} halfway, which layout resolves against the contents it measures. The basis's
     * own word is {@code calc-size(word, size)}, so {@code auto} to {@code calc-size(auto, size * 2)} mixes too.
     */
    @Nullable
    private static TaffyDimension mixSizes(TaffyDimension from, TaffyDimension to, float p) {
        CalcSize a = CalcSize.is(from) ? (CalcSize) from.getCalcExpression() : null;
        CalcSize b = CalcSize.is(to) ? (CalcSize) to.getCalcExpression() : null;
        if (a == null && b == null) return null;
        TaffyDimension basis = a != null ? a.basis() : b.basis();
        if (a == null && !from.isLength() && !from.equals(basis) || b == null && !to.isLength() && !to.equals(basis)) return null;
        if (a != null && b != null && !a.basis().equals(b.basis())) return null;
        CalcExpression fromSize = a != null ? a.expression() : plain(from);
        CalcExpression toSize = b != null ? b.expression() : plain(to);
        String fromText = a != null ? inner(a) : written(from);
        String toText = b != null ? inner(b) : written(to);
        float q = 1f - p;
        String text = String.format(Locale.ROOT, "calc-size(%s, (%s) * %.5f + (%s) * %.5f)", basisText(a != null ? a : b), fromText, q,
                toText, p);
        return TaffyDimension.calc(new CalcSize(text, basis,
                size -> fromSize.resolve(size) * q + toSize.resolve(size) * p));
    }

    /** A length, or the basis's word, as an expression of the basis size. */
    private static CalcExpression plain(TaffyDimension end) {
        if (!end.isLength()) return size -> size;
        float pixels = end.getValue();
        return size -> pixels;
    }

    private static String written(TaffyDimension end) {
        return end.isLength() ? px(end.getValue()) : "size";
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