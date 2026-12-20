package com.crystalgui.style.animation;

/** How an effect's value combines with the one under it: {@code animation-composition}'s three words. */
public enum Composite {
    REPLACE, ADD, ACCUMULATE;

    Composition.Mode mode() {
        return Composition.Mode.values()[ordinal()];
    }

    static Composite of(Composition.Mode mode) {
        return values()[mode.ordinal()];
    }
}
