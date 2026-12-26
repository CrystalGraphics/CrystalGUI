package com.crystalgui.style.property.layout.dimension;

import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.TaffyDimension;

/**
 * {@code calc-size(auto, size + 20px)}: a size worked out from what a keyword comes to, which a box tree measures.
 *
 * <pre>{@code
 * .drawer { height: calc-size(auto, size + 20px); }     // as tall as its contents, and 20px more
 * .panel  { width: calc-size(fit-content, size * 2); }
 * }</pre>
 *
 * <p>Layout gives the box its {@link #basis} keyword; after it, the box tree asks {@link #resolve} what that size comes to
 * and pins it. {@code size} is written as {@code 100%} inside, so it is an expression of the basis size.</p>
 *
 * @param text       as written
 * @param basis      {@code auto}, {@code min-content}, {@code max-content}, {@code fit-content} or {@code stretch}
 * @param expression what the size comes to, a percentage in it being of the basis size
 */
public record CalcSize(String text, TaffyDimension basis, CalcExpression expression) implements CalcExpression {

    /** What the size comes to when the basis is {@code size} pixels. */
    @Override
    public float resolve(float size) {
        return expression.resolve(size);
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
}
