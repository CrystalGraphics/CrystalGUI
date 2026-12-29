package com.crystalgui.style.property.visual.filter;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgui.style.property.FontRelative;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * The value of CSS {@code filter}: functions applied in order, each to the last one's result. Immutable.
 *
 * <pre>{@code
 * element.generalStyle(g -> g.filter(FilterList.of(FilterFunction.grayscale(1f), FilterFunction.brightness(0.6f))));
 * element.generalStyle(g -> g.filter(FilterList.parse("grayscale(1) brightness(0.6)")));       // the same
 * element.generalStyle(g -> g.filter(FilterList.NONE));
 * element.generalStyle(g -> g.filter(FilterList.parse("grayscale(1) material(mymod:glitch, _Amount 1)")));
 * }</pre>
 *
 * <ul>
 *   <li>Lengths are CSS pixels. {@link #parse} takes an {@code em} at the reference font size; in a stylesheet it is the
 *       element's own.</li>
 *   <li>Only {@link #NONE} is {@code none}. A function that changes nothing, such as {@code blur(0)}, still makes the
 *       element a stacking context.</li>
 * </ul>
 */
public final class FilterList {

    /** {@code none}. */
    public static final FilterList NONE = new FilterList(new FilterFunction[0]);

    private final FilterFunction[] functions;

    private FilterList(FilterFunction[] functions) {
        this.functions = functions;
    }

    public static FilterList of(FilterFunction... functions) {
        return functions.length == 0 ? NONE : new FilterList(functions.clone());
    }

    /** {@code raw} as a stylesheet writes it, or null when it is not a filter. */
    @Nullable
    public static FilterList parse(String raw) {
        FilterParser.Parsed parsed = FilterParser.parse(raw);
        return parsed == null ? null : parsed.resolve(FontRelative.REFERENCE_FONT_SIZE);
    }

    public int size() {
        return functions.length;
    }

    public FilterFunction get(int index) {
        return functions[index];
    }

    /** Whether it is {@code none}. */
    public boolean isNone() {
        return functions.length == 0;
    }

    /**
     * Whether a material in it has not loaded yet: {@link #toCg} leaves it out, so what keeps that filter asks again
     * and repaints.
     */
    public boolean isLoading() {
        for (FilterFunction function : functions) if (function.isLoading()) return true;
        return false;
    }

    /**
     * As {@link #toCg(int)}, a {@code url(#id)} drawn as {@code references} answers it: what an {@code svg} makes of
     * its {@code filter} elements.
     */
    public CgFilter toCg(int currentArgb, java.util.function.Function<String, CgFilter> references) {
        CgFilter filter = CgFilter.NONE;
        for (FilterFunction function : functions) {
            String id = function.referenceId();
            filter = filter.then(id == null ? function.toCg(currentArgb) : references.apply(id));
        }
        return filter;
    }

    /** Whether any function is a {@code url(#id)}. */
    public boolean hasReference() {
        for (FilterFunction function : functions) if (function.referenceId() != null) return true;
        return false;
    }

    /** As CrystalGraphics draws it, {@code currentcolor} being {@code currentArgb}. A new filter each call: keep it. */
    public CgFilter toCg(int currentArgb) {
        CgFilter filter = CgFilter.NONE;
        for (FilterFunction function : functions) filter = filter.then(function.toCg(currentArgb));
        return filter;
    }

    /**
     * Filter Effects' interpolation: functions paired by place, the shorter list's missing ones taken as functions that
     * change nothing, and the whole list discrete where a pair is of two kinds. A material pairs with a material, or
     * with nothing where the other list is shorter: one material's arguments blend, anything else cross-fades.
     *
     * <p>Ported from Blink's {@code CSSFilterListInterpolationType::MaybeMergeSingles} and {@code InterpolableFilter}
     * (BSD-3-Clause, see THIRD-PARTY.md).</p>
     */
    public static FilterList interpolate(FilterList from, FilterList to, float t) {
        int length = Math.max(from.size(), to.size());
        if (length == 0) return NONE;
        FilterFunction[] out = new FilterFunction[length];
        for (int i = 0; i < length; i++) {
            FilterFunction material = i < from.size() && from.get(i).kind() == FilterFunction.Kind.MATERIAL ? from.get(i)
                    : i < to.size() && to.get(i).kind() == FilterFunction.Kind.MATERIAL ? to.get(i) : null;
            if (material != null) {
                if (i < from.size() && from.get(i).kind() != FilterFunction.Kind.MATERIAL
                        || i < to.size() && to.get(i).kind() != FilterFunction.Kind.MATERIAL) {
                    return t < 0.5f ? from : to;
                }
                // A cross-fade has nothing past either end for an easing to overshoot into
                if (t <= 0f) return from;
                if (t >= 1f) return to;
                // A material fades in from nothing, where a CSS image swaps with `none`
                CgUiImage one = i < from.size() ? from.get(i).material() : CgUiImage.NONE;
                CgUiImage other = i < to.size() ? to.get(i).material() : CgUiImage.NONE;
                out[i] = FilterFunction.material(one == CgUiImage.NONE || other == CgUiImage.NONE
                        ? new CgUiImage.CrossFade(one, other, t) : CgUiImage.interpolate(one, other, t));
                continue;
            }
            FilterFunction a = i < from.size() ? from.get(i) : FilterFunction.neutralLike(to.get(i));
            FilterFunction b = i < to.size() ? to.get(i) : FilterFunction.neutralLike(a);
            // A `url()` filter has no identity to blend from, so a list without its pair changes halfway
            boolean unpaired = a.kind() == FilterFunction.Kind.REFERENCE && (i >= from.size() || i >= to.size());
            if (a.kind() != b.kind() || unpaired) return t < 0.5f ? from : to;
            out[i] = FilterFunction.lerp(a, b, t);
        }
        return new FilterList(out);
    }

    /** {@code under} then {@code over}: what {@code animation-composition: add} makes of two lists. */
    public static FilterList concat(FilterList under, FilterList over) {
        FilterFunction[] out = Arrays.copyOf(under.functions, under.functions.length + over.functions.length);
        System.arraycopy(over.functions, 0, out, under.functions.length, over.functions.length);
        return out.length == 0 ? NONE : new FilterList(out);
    }

    /**
     * Two lists as {@code animation-composition: accumulate} has them: each pair of one kind becomes one function,
     * and what is left over, or does not pair, follows.
     */
    public static FilterList accumulate(FilterList under, FilterList over) {
        FilterFunction[] out = new FilterFunction[Math.max(under.functions.length, over.functions.length)];
        for (int i = 0; i < out.length; i++) {
            if (i >= under.functions.length) {
                out[i] = over.functions[i];
            } else if (i >= over.functions.length) {
                out[i] = under.functions[i];
            } else if (under.functions[i].accumulatesWith(over.functions[i])) {
                out[i] = FilterFunction.accumulate(under.functions[i], over.functions[i]);
            } else {
                return over;
            }
        }
        return out.length == 0 ? NONE : new FilterList(out);
    }

    /** Whether each function has its like in the other, as far as both go. */
    public boolean accumulatesWith(FilterList other) {
        for (int i = 0; i < Math.min(functions.length, other.functions.length); i++) {
            if (!functions[i].accumulatesWith(other.functions[i])) return false;
        }
        return true;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof FilterList other && Arrays.equals(functions, other.functions));
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(functions);
    }

    /** As a stylesheet writes it. */
    @Override
    public String toString() {
        return FilterParser.write(this);
    }
}
