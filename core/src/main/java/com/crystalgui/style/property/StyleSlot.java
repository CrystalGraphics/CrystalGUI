package com.crystalgui.style.property;

import com.crystalgui.style.property.visual.color.StyleColor;
import org.jetbrains.annotations.Nullable;

import com.crystalgui.style.StyleOrigin;

/**
 * One candidate value for one property, with everything the cascade compares.
 *
 * <p>{@code context} is which tree its rule came from, compared straight after the origin. 0 is the element's own tree,
 * and what Java sets. A tree further out is above 0, as a {@code ::part()} rule's is, and one further in is below it:
 * the trees of the slots the element is in, then its own shadow tree. The higher one wins. For {@code !important} the
 * inner one does, so there it is negated ({@link #context}).</p>
 *
 * <p>{@code proximity} is CSS Cascade 6's scoping proximity: how many hops the element is from the
 * root of the scope its rule came from, ranked <b>between specificity and order of appearance</b>
 * — a closer scope wins, and only among candidates of equal specificity. An unscoped candidate is
 * {@link #UNSCOPED}, which every scoped one beats; the old engine, which scopes nothing, orders
 * exactly as it did before the field existed.</p>
 *
 * <p>An {@code unset} candidate competes as any other and has no value: when it wins, the property takes its inherited
 * or initial value, as CSS's {@code unset} does. A {@code var()} that comes to nothing makes one.</p>
 */
public record StyleSlot<T> (
        StyleProperty<T> property,
        StyleOrigin origin,
        int context,
        int specificity,
        int proximity,
        long sourceOrder,
        T value,
        boolean unset,
        /** {@code INHERIT} or {@code REVERT} for an unset candidate written as one, else null. */
        @Nullable CssWide wide,
        /**
         * A {@code color()} or {@code lab()} colour as written, which the int in {@code value} cannot say, for an
         * animation to blend from; {@link StyleColor#CURRENT} for a {@code currentcolor} resolved into it. Null everywhere else.
         */
        @Nullable StyleColor exact
) {
    /** Not from a scoped sheet: loses proximity to anything that is. */
    public static final int UNSCOPED = Integer.MAX_VALUE;

    public static <T> StyleSlot<T> of(StyleProperty<T> property, StyleOrigin origin, int specificity, long sourceOrder, T value) {
        return new StyleSlot<>(property, origin, 0, specificity, UNSCOPED, sourceOrder, value, false, null, null);
    }

    public static <T> StyleSlot<T> of(StyleProperty<T> property, StyleOrigin origin, int context, int specificity,
                                      int proximity, long sourceOrder, T value) {
        return new StyleSlot<>(property, origin, context, specificity, proximity, sourceOrder, value, false, null, null);
    }

    /** A candidate that wins as one with a value would, and then leaves the property unset. */
    public static <T> StyleSlot<T> unset(StyleProperty<T> property, StyleOrigin origin, int context, int specificity,
                                         int proximity, long sourceOrder) {
        return new StyleSlot<>(property, origin, context, specificity, proximity, sourceOrder, null, true, null, null);
    }

    /** This candidate, in the same place in the cascade, holding {@code value}. */
    public StyleSlot<T> withValue(T value) {
        return new StyleSlot<>(property, origin, context, specificity, proximity, sourceOrder, value, false, null, null);
    }

    /** This candidate, keeping {@code exact} beside its value. */
    public StyleSlot<T> exactly(@Nullable StyleColor exact) {
        return exact == null ? this : new StyleSlot<>(property, origin, context, specificity, proximity, sourceOrder, value,
                unset, wide, exact);
    }

    /** This candidate as one written {@code initial}, holding {@code value}. */
    public StyleSlot<T> written(T value, CssWide keyword) {
        return new StyleSlot<>(property, origin, context, specificity, proximity, sourceOrder, value, false, keyword, null);
    }

    /** This unset candidate as one written {@code inherit} or {@code revert}. */
    public StyleSlot<T> written(CssWide keyword) {
        return new StyleSlot<>(property, origin, context, specificity, proximity, sourceOrder, null, true, keyword, null);
    }

    /** Whether it has neither a value nor {@link #unset}: one that must never compete. */
    public boolean isEmpty() {
        return value == null && !unset;
    }

    /** Same property, origin, specificity and order — the "same declaration" test a replace uses. */
    public boolean typeEquals(StyleSlot<?> slot) {
        return slot.property == this.property &&
                slot.origin == this.origin &&
                slot.specificity == this.specificity &&
                slot.sourceOrder == this.sourceOrder;
    }

    public static int compare(StyleSlot<?> a, StyleSlot<?> b) {
        return a.compareTo(b);
    }

    /** Origin, then context (whose tree the rule is in), then specificity, then scope proximity (closer wins), then order of appearance. */
    public int compareTo(StyleSlot<?> o) {
        var c = Integer.compare(this.origin.priority, o.origin.priority);
        if (c != 0) return c;
        c = Integer.compare(this.context, o.context);
        if (c != 0) return c;
        c = Integer.compare(this.specificity, o.specificity);
        if (c != 0) return c;
        c = Integer.compare(o.proximity, this.proximity);
        if (c != 0) return c;
        return Long.compare(this.sourceOrder, o.sourceOrder);
    }
}
