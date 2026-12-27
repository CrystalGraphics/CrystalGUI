package com.crystalgui.style.property.visual.border;

import java.math.BigDecimal;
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

    /** Whether it is a sum or a {@code calc()} of pixels and a percentage: {@code value} is only its pixel part. */
    public boolean isCalc() {
        return mixed != null;
    }

    /** @param axisSize the element's own width (for a horizontal radius) or height (vertical). */
    public float resolve(float axisSize) {
        if (mixed != null) return mixed.resolve(axisSize);
        return percent ? value * axisSize : value;
    }

    /**
     * The length {@code t} of the way from {@code from} to {@code to}, as a browser mixes them: two of one unit stay in it,
     * and a length with a percentage, or a {@code calc()}, becomes a sum that {@link #resolve} works out.
     *
     * <pre>{@code
     * LengthPercent.lerp(px(0f), percent(1f), 0.25f);     // 25%: zero is zero in either unit
     * LengthPercent.lerp(px(20f), percent(1f), 0.5f);     // 10px + 50%
     * }</pre>
     */
    public static LengthPercent lerp(LengthPercent from, LengthPercent to, float t) {
        if (t == 0f || from.equals(to)) return from;
        if (t == 1f) return to;
        if (from.mixed == null && to.mixed == null) {
            boolean fromZero = from.value == 0f, toZero = to.value == 0f;
            if (from.percent == to.percent || fromZero || toZero) {
                float value = from.value + (to.value - from.value) * t;
                return (fromZero ? to.percent : from.percent) ? percent(value) : px(value);
            }
        }
        return new LengthPercent(new Blend(from, 1f - t, to, t));
    }

    /** This and {@code other} together: {@code 10px} and {@code 50%} are {@code calc(10px + 50%)}. */
    public LengthPercent plus(LengthPercent other) {
        if (sameUnit(other)) return percent ? percent(value + other.value) : px(value + other.value);
        return new LengthPercent(new Blend(this, 1f, other, 1f));
    }

    /** This less {@code other}: {@code 100%} less {@code 10px} is {@code calc(100% - 10px)}. */
    public LengthPercent minus(LengthPercent other) {
        // A fraction rounded, so 100% less 80% is the 20% that was written
        if (sameUnit(other)) return percent ? percent(Math.round((value - other.value) * 1e6) / 1e6f) : px(value - other.value);
        if (other.mixed == null && other.value == 0f) return this;
        return new LengthPercent(new Blend(this, 1f, other, -1f));
    }

    /** Whether both are plain numbers of one unit, so arithmetic on {@link #value} is arithmetic on them. */
    public boolean sameUnit(LengthPercent other) {
        return mixed == null && other.mixed == null && percent == other.percent;
    }

    /** {@code calc(a * share + b * otherShare)}. */
    private record Blend(LengthPercent a, float share, LengthPercent b, float otherShare) implements CalcExpression {
        @Override
        public float resolve(float basis) {
            return a.resolve(basis) * share + b.resolve(basis) * otherShare;
        }

        @Override
        public String toString() {
            // A straight line in the basis is one share and one length, as CSS writes a sum
            float pixels = resolve(0f), share100 = resolve(100f) - pixels;
            if (Math.abs(pixels + share100 * 10f - resolve(1000f)) < 0.01f) {
                return "calc(" + plain(share100) + "% " + (pixels < 0f ? "- " : "+ ") + plain(Math.abs(pixels)) + "px)";
            }
            return "calc((" + a + ") * " + share + " + (" + b + ") * " + otherShare + ")";
        }

        private static String plain(float number) {
            return new BigDecimal(Math.round(number * 10000d)).movePointLeft(4).stripTrailingZeros().toPlainString();
        }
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
