package com.crystalgui.style.transition;

/**
 * {@code interpolate-size}: whether a size can transition to or from a keyword such as {@code auto}.
 *
 * <pre>{@code
 * :root { interpolate-size: allow-keywords; }
 * .drawer { height: 0; transition: height 200ms; }
 * .drawer.open { height: auto; }      // grows to the height its contents need
 * }</pre>
 */
public enum InterpolateSize {
    /** A size changes to or from a keyword at once. */
    NUMERIC_ONLY,
    /** {@code auto}, {@code min-content}, {@code max-content} and {@code fit-content} take part in a transition. */
    ALLOW_KEYWORDS
}
