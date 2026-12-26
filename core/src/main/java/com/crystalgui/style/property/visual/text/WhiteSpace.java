package com.crystalgui.style.property.visual.text;

/**
 * Whether lines wrap: the half of CSS {@code white-space} this property holds. The other half is
 * {@code white-space-collapse}; {@link WhiteSpaceShorthand} is what a sheet's {@code white-space} writes.
 *
 * <p><b>Inherited</b>, initial {@link #NORMAL}. {@code text-overflow: ellipsis} needs {@link #NOWRAP}: text that
 * wraps never overflows sideways.</p>
 */
public enum WhiteSpace {
    /** Wraps at the content box, as everything did before this property existed. */
    NORMAL,
    /** One line, however long. Overflows the box unless {@code text-overflow} truncates it. */
    NOWRAP,
    /** CSS {@code pre}: spaces and line breaks as written, and no wrapping. */
    PRE,
    /** CSS {@code pre-wrap}: spaces and line breaks as written, wrapping. */
    PRE_WRAP;

    // What is kept is white-space-collapse's, so `pre` wraps as `nowrap` does and `pre-wrap` as `normal` does
    public boolean wraps() {
        return this == NORMAL || this == PRE_WRAP;
    }
}
