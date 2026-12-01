package com.crystalgui.style.selector;

/**
 * How specific a selector is: three counts in one {@code int}, so comparing two as numbers compares ids, then classes
 * and states, then types.
 *
 * <pre>{@code
 * int one = Specificity.of(0, 2, 1);                  // text.title:hover
 * Specificity.of(1, 0, 0) > Specificity.of(0, 40, 0); // true: no number of classes beats an id
 * Specificity.classes(one);                           // 2
 * }</pre>
 *
 * <p>Each count stops at 255, and never runs over into the one before it: Selectors 4 lets an implementation limit
 * them, but not carry.</p>
 */
public final class Specificity {

    private static final int MAX = 255;

    private Specificity() {
    }

    public static int of(int ids, int classes, int types) {
        return Math.min(ids, MAX) << 16 | Math.min(classes, MAX) << 8 | Math.min(types, MAX);
    }

    /** The two together, as in one selector. */
    public static int add(int a, int b) {
        return of(ids(a) + ids(b), classes(a) + classes(b), types(a) + types(b));
    }

    public static int ids(int specificity) {
        return specificity >> 16 & MAX;
    }

    /** Classes and states. */
    public static int classes(int specificity) {
        return specificity >> 8 & MAX;
    }

    /** Types and pseudo-elements. */
    public static int types(int specificity) {
        return specificity & MAX;
    }
}
