package com.crystalgui.style.property.layout.dimension;

import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.TaffyDimension;
import javax.annotation.Nullable;

/**
 * {@code calc-size(auto, size + 20px)}: a size worked out from what a keyword comes to, which a box tree measures.
 *
 * <pre>{@code
 * .drawer { height: calc-size(auto, size + 20px); }     // as tall as its contents, and 20px more
 * .panel  { width: calc-size(fit-content, size * 2 + 10%); }
 * .drawer { height: calc-size(any, 50px); }             // 50px, which still blends with a keyword
 * }</pre>
 *
 * <p>With a keyword {@link #basis}, layout gives the box that keyword; after it, the box tree asks the
 * {@link #calculation} what the measured size comes to and pins it. With none, as for {@code any} or a basis that is
 * already a length or a percentage, there is nothing to measure and layout reads it as a {@code calc()}. A percentage is
 * of the containing block either way.</p>
 *
 * @param text        as written
 * @param basis       {@code auto}, {@code min-content}, {@code max-content}, {@code fit-content}, {@code stretch},
 *                    {@code content} or a percentage; null for {@code any} and a length, which agree with every basis
 * @param calculation what the size comes to
 * @param spread      how many times {@code size} stands in it once nested ones are written out; past
 *                    {@link #BLENDS} a blend flips halfway, as a browser's limit on expansion has it
 */
public record CalcSize(String text, @Nullable TaffyDimension basis, Calculation calculation, int spread)
        implements CalcExpression {

    /** The most {@link #spread} a {@code calc-size()} can have and still be blended. */
    public static final int BLENDS = 1 << 16;

    /** A {@code calc-size()}'s second argument: {@code size} is the basis, a percentage is of {@code container}. */
    @FunctionalInterface
    public interface Calculation {
        float resolve(float size, float container);
    }

    /** As a {@code calc()} that layout works out: {@code container} is what a percentage is of. */
    @Override
    public float resolve(float container) {
        return calculation.resolve(0f, container);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CalcSize that && that.text.equals(text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }

    @Override
    public String toString() {
        return text;
    }

    /** Whether {@code size} is a {@code calc-size()}. */
    public static boolean is(TaffyDimension size) {
        return size != null && size.isCalc() && size.getCalcExpression() instanceof CalcSize;
    }

    /** Whether {@code size} is one whose keyword has to be measured. */
    public static boolean measures(TaffyDimension size) {
        return is(size) && ((CalcSize) size.getCalcExpression()).measured();
    }

    /** Whether the basis is a keyword, which a box tree measures. */
    public boolean measured() {
        return basis != null && !basis.isPercent() && !basis.isCalc();
    }
}
