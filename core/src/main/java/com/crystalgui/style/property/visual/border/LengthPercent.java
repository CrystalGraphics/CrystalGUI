package com.crystalgui.style.property.visual.border;

import java.util.Objects;
import dev.vfyjxf.taffy.style.CalcExpression;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssLength;
import javax.annotation.Nullable;

/**
 * A plain length-or-percentage scalar — {@code border-radius}'s per-axis unit, deliberately not
 * Taffy's {@link dev.vfyjxf.taffy.style.LengthPercentageAuto}: corner radius isn't a layout
 * quantity Taffy resolves, so percentages here are resolved manually against the element's own
 * already-computed width/height at paint/hit-test time, not by Taffy during layout.
 */
public final class LengthPercent {
    public static final LengthPercent ZERO = px(0f);

    public final boolean percent;
    public final float value;
    /** A {@code calc()} of percentages and pixels, which {@link #resolve} works out; null for either alone. */
    @Nullable
    private final CalcExpression mixed;

    private LengthPercent(boolean percent, float value) {
        this.percent = percent;
        this.value = value;
        this.mixed = null;
    }

    private LengthPercent(CalcExpression mixed) {
        this.percent = false;
        // Its pixels, for a reader that has no size to give
        this.value = mixed.resolve(0f);
        this.mixed = mixed;
    }

    public static LengthPercent px(float pixels) {
        return new LengthPercent(false, pixels);
    }

    /** @param fraction 0.0-1.0, e.g. 0.5 for {@code 50%}. */
    public static LengthPercent percent(float fraction) {
        return new LengthPercent(true, fraction);
    }

    /** @param axisSize the element's own width (for a horizontal radius) or height (vertical). */
    public float resolve(float axisSize) {
        if (mixed != null) return mixed.resolve(axisSize);
        return percent ? value * axisSize : value;
    }

    /** {@code 12px}, {@code 50%} or a bare {@code 0}; null for anything else. */
    public static @Nullable LengthPercent parse(String rawValue) {
        CssLength length = CssLength.parse(rawValue);
        if (length == null) {
            CalcExpression mixed = CssMath.mixed(rawValue);
            return mixed == null ? null : new LengthPercent(mixed);
        }
        if (length.unit() == CssLength.Unit.EM) return null;
        return length.unit() == CssLength.Unit.PERCENT ? percent(length.fraction()) : px(length.value());
    }

    /**
     * {@link #parse}, and a plain number as pixels: SVG's stroke lengths, which CSS lets be written without a unit.
     *
     * <pre>{@code
     * LengthPercent.parseOrNumber("calc(1 - 0.25)");      // 0.75px
     * }</pre>
     */
    public static @Nullable LengthPercent parseOrNumber(String rawValue) {
        LengthPercent length = parse(rawValue);
        if (length != null) return length;
        try {
            float number = Float.parseFloat(CssMath.fold(rawValue.trim()));
            return Float.isFinite(number) ? px(number) : null;
        } catch (NumberFormatException word) {
            return null;
        }
    }

    /**
     * Value equality, and it is load-bearing rather than a convenience.
     *
     * <p>{@code ElementStyle.resolveOne} decides whether a computed value actually changed with
     * {@code Objects.equals}. Without this, every re-resolve of a {@code border-radius} or
     * {@code transform-origin} looked like a change and fired the property's listeners — which for
     * {@code transform-origin} means invalidating a whole subtree's matrices on every style pass.</p>
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LengthPercent other)) return false;
        return percent == other.percent && Float.compare(value, other.value) == 0 && Objects.equals(mixed, other.mixed);
    }

    @Override
    public int hashCode() {
        return 31 * Boolean.hashCode(percent) + Float.hashCode(value);
    }

    @Override
    public String toString() {
        if (mixed != null) return mixed.toString();
        return percent ? (value * 100f) + "%" : value + "px";
    }
}
