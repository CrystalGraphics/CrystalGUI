package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code text-wrap-style}: how wrapped lines are shared out.
 *
 * <pre>
 *   h1 { text-wrap: balance; }     // lines of about the same length, for up to six
 * </pre>
 */
public enum TextWrapStyle {
    AUTO, BALANCE,
    /** Read, and wraps as {@code auto}. */
    STABLE,
    /** Read, and wraps as {@code auto}. */
    PRETTY
}
