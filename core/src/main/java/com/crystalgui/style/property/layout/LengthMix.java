package com.crystalgui.style.property.layout;

import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;

import javax.annotation.Nullable;

import java.util.Locale;

/**
 * A layout length part of the way between two others, as CSS blends them: two of one unit stay in it, and pixels
 * against a percentage or a {@code calc()} become a {@code calc()} that layout works out. Null where an end is no
 * length, such as {@code auto}.
 *
 * <pre>{@code
 * LengthMix.of(LengthPercentage.length(10), LengthPercentage.percent(0.2f), 0.5f);  // calc((10px) * 0.5 + (20%) * 0.5)
 * }</pre>
 */
public final class LengthMix {

    private LengthMix() {
    }

    @Nullable
    public static LengthPercentage of(@Nullable LengthPercentage from, @Nullable LengthPercentage to, float t) {
        if (from == null || to == null) return null;
        Term a = term(from.isLength(), from.isPercent(), from.getValue(), from.isCalc() ? from.getCalcExpression() : null);
        Term b = term(to.isLength(), to.isPercent(), to.getValue(), to.isCalc() ? to.getCalcExpression() : null);
        if (a == null || b == null) return null;
        Boolean percent = unit(a, b);
        if (percent != null) {
            float value = a.value + (b.value - a.value) * t;
            return percent ? LengthPercentage.percent(value) : LengthPercentage.length(value);
        }
        return LengthPercentage.calc(new Mixed(a, b, t));
    }

    @Nullable
    public static LengthPercentageAuto of(LengthPercentageAuto from, LengthPercentageAuto to, float t) {
        Term a = term(from.isLength(), from.isPercent(), from.getValue(), from.isCalc() ? from.getCalcExpression() : null);
        Term b = term(to.isLength(), to.isPercent(), to.getValue(), to.isCalc() ? to.getCalcExpression() : null);
        if (a == null || b == null) return null;
        Boolean percent = unit(a, b);
        if (percent != null) {
            float value = a.value + (b.value - a.value) * t;
            return percent ? LengthPercentageAuto.percent(value) : LengthPercentageAuto.length(value);
        }
        return LengthPercentageAuto.calc(new Mixed(a, b, t));
    }

    /** A {@code calc-size()} is not mixed here: its basis has to agree first. */
    @Nullable
    public static TaffyDimension of(TaffyDimension from, TaffyDimension to, float t) {
        Term a = term(from.isLength(), from.isPercent(), from.getValue(), from.isCalc() ? from.getCalcExpression() : null);
        Term b = term(to.isLength(), to.isPercent(), to.getValue(), to.isCalc() ? to.getCalcExpression() : null);
        if (a == null || b == null) return null;
        Boolean percent = unit(a, b);
        if (percent != null) {
            float value = a.value + (b.value - a.value) * t;
            return percent ? TaffyDimension.percent(value) : TaffyDimension.length(value);
        }
        return TaffyDimension.calc(new Mixed(a, b, t));
    }

    /** One end: a number in a unit, or an expression. */
    private record Term(boolean percent, float value, @Nullable CalcExpression expression) {

        float resolve(float basis) {
            if (expression != null) return expression.resolve(basis);
            return percent ? value * basis : value;
        }

        @Override
        public String toString() {
            if (expression != null) return expression.toString();
            return String.format(Locale.ROOT, percent ? "%.4f%%" : "%.4fpx", percent ? value * 100f : value);
        }
    }

    @Nullable
    private static Term term(boolean length, boolean percent, float value, @Nullable CalcExpression expression) {
        if (length || percent) return new Term(percent, value, null);
        // calc-size() is a size, not a length
        if (expression == null || expression.toString().startsWith("calc-size")) return null;
        return new Term(false, 0f, expression);
    }

    /** Whether both ends are plain numbers of one unit (a zero being of either), and if so whether it is percent. */
    @Nullable
    private static Boolean unit(Term a, Term b) {
        if (a.expression != null || b.expression != null) return null;
        if (a.percent == b.percent) return a.percent;
        if (a.value == 0f) return b.percent;
        if (b.value == 0f) return a.percent;
        return null;
    }

    private record Mixed(Term a, Term b, float t) implements CalcExpression {
        @Override
        public float resolve(float basis) {
            return a.resolve(basis) * (1f - t) + b.resolve(basis) * t;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "calc((%s) * %.5f + (%s) * %.5f)", a, 1f - t, b, t);
        }
    }
}
