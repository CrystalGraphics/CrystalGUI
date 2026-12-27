package com.crystalgui.style.property.layout;

import com.crystalgui.style.property.layout.dimension.CalcSize;
import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A layout length part of the way between two others, as CSS blends them: two of one unit stay in it, and pixels
 * against a percentage or a {@code calc()} become a {@code calc()} that layout works out. Null where an end is no
 * length, such as {@code auto}.
 *
 * <pre>{@code
 * LengthMix.of(LengthPercentage.length(10), LengthPercentage.percent(0.2f), 0.5f);  // calc(5.0000px + 10.0000%)
 * }</pre>
 *
 * <p>A blend of a blend is no deeper than one, so a transition interrupted over and over costs the same.</p>
 */
public final class LengthMix {

    private LengthMix() {
    }

    @Nullable
    public static LengthPercentage of(@Nullable LengthPercentage from, @Nullable LengthPercentage to, float t) {
        if (from == null || to == null) return null;
        Sum a = sum(from.isLength(), from.isPercent(), from.getValue(), from.isCalc() ? from.getCalcExpression() : null);
        Sum b = sum(to.isLength(), to.isPercent(), to.getValue(), to.isCalc() ? to.getCalcExpression() : null);
        if (a == null || b == null) return null;
        Sum mixed = a.mix(b, t);
        Boolean percent = mixed.unit(a, b);
        if (percent == null) return LengthPercentage.calc(mixed);
        return percent ? LengthPercentage.percent(mixed.percent) : LengthPercentage.length(mixed.pixels);
    }

    /** The two added, as {@code animation-composition} does: {@code 100px} and {@code 10%} make a {@code calc()}. */
    @Nullable
    public static LengthPercentage plus(@Nullable LengthPercentage one, @Nullable LengthPercentage other) {
        // Twice the halfway point
        LengthPercentage half = of(one, other, 0.5f);
        return half == null ? null : of(LengthPercentage.length(0f), half, 2f);
    }

    /** As {@link #plus(LengthPercentage, LengthPercentage)}; null where either is {@code auto}. */
    @Nullable
    public static LengthPercentageAuto plus(LengthPercentageAuto one, LengthPercentageAuto other) {
        if (one.isAuto() || other.isAuto()) return null;
        LengthPercentageAuto half = of(one, other, 0.5f);
        return half == null ? null : of(LengthPercentageAuto.length(0f), half, 2f);
    }

    /** As {@link #plus(LengthPercentage, LengthPercentage)}; null where either is a keyword. */
    @Nullable
    public static TaffyDimension plus(TaffyDimension one, TaffyDimension other) {
        if (!(one.isLength() || one.isPercent() || one.isCalc()) || !(other.isLength() || other.isPercent() || other.isCalc())) {
            return null;
        }
        TaffyDimension half = of(one, other, 0.5f);
        return half == null ? null : of(TaffyDimension.length(0f), half, 2f);
    }

    @Nullable
    public static LengthPercentageAuto of(LengthPercentageAuto from, LengthPercentageAuto to, float t) {
        Sum a = sum(from.isLength(), from.isPercent(), from.getValue(), from.isCalc() ? from.getCalcExpression() : null);
        Sum b = sum(to.isLength(), to.isPercent(), to.getValue(), to.isCalc() ? to.getCalcExpression() : null);
        if (a == null || b == null) return null;
        Sum mixed = a.mix(b, t);
        Boolean percent = mixed.unit(a, b);
        if (percent == null) return LengthPercentageAuto.calc(mixed);
        return percent ? LengthPercentageAuto.percent(mixed.percent) : LengthPercentageAuto.length(mixed.pixels);
    }

    /** A {@code calc-size()} to be measured is not mixed here: its basis has to agree first. */
    @Nullable
    public static TaffyDimension of(TaffyDimension from, TaffyDimension to, float t) {
        Sum a = sum(from.isLength(), from.isPercent(), from.getValue(), from.isCalc() ? from.getCalcExpression() : null);
        Sum b = sum(to.isLength(), to.isPercent(), to.getValue(), to.isCalc() ? to.getCalcExpression() : null);
        if (a == null || b == null) return null;
        Sum mixed = a.mix(b, t);
        Boolean percent = mixed.unit(a, b);
        if (percent == null) return TaffyDimension.calc(mixed);
        return percent ? TaffyDimension.percent(mixed.percent) : TaffyDimension.length(mixed.pixels);
    }

    @Nullable
    private static Sum sum(boolean length, boolean percent, float value, @Nullable CalcExpression expression) {
        if (length) return new Sum(value, 0f, List.of());
        if (percent) return new Sum(0f, value, List.of());
        if (expression instanceof Sum blended) return blended;
        // A calc-size() to be measured is a size, not a length
        if (expression == null || expression instanceof CalcSize size && size.measured()) return null;
        return new Sum(0f, 0f, List.of(new Part(expression, 1f)));
    }

    /** A {@code calc()} that is no plain number of pixels and percent, and how much of it there is. */
    private record Part(CalcExpression expression, float share) {
    }

    /** Some pixels, some percent (as a fraction), and shares of each real {@code calc()}. */
    private record Sum(float pixels, float percent, List<Part> parts) implements CalcExpression {

        Sum mix(Sum to, float t) {
            List<Part> mixed = List.of();
            if (!parts.isEmpty() || !to.parts.isEmpty()) {
                mixed = new ArrayList<>(parts.size() + to.parts.size());
                add(mixed, parts, 1f - t);
                add(mixed, to.parts, t);
            }
            return new Sum(pixels + (to.pixels - pixels) * t, percent + (to.percent - percent) * t, mixed);
        }

        private static void add(List<Part> out, List<Part> parts, float by) {
            next:
            for (Part part : parts) {
                for (int i = 0; i < out.size(); i++) {
                    if (out.get(i).expression() != part.expression()) continue;
                    out.set(i, new Part(part.expression(), out.get(i).share() + part.share() * by));
                    continue next;
                }
                out.add(new Part(part.expression(), part.share() * by));
            }
        }

        /** Whether this is one plain number, a zero end being of either unit; true for percent, null for neither. */
        @Nullable
        Boolean unit(Sum from, Sum to) {
            if (!parts.isEmpty()) return null;
            if (pixels != 0f) return percent == 0f ? false : null;
            if (percent != 0f) return true;
            return from.percent != 0f || to.percent != 0f;
        }

        @Override
        public float resolve(float basis) {
            float out = pixels + percent * basis;
            for (Part part : parts) out += part.expression().resolve(basis) * part.share();
            return out;
        }

        @Override
        public String toString() {
            StringBuilder out = new StringBuilder(String.format(Locale.ROOT, "calc(%.4fpx + %.4f%%", pixels, percent * 100f));
            for (Part part : parts) {
                out.append(String.format(Locale.ROOT, " + (%s) * %.5f", part.expression(), part.share()));
            }
            return out.append(')').toString();
        }
    }
}
