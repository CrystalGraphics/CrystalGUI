package com.crystalgui.style.property.visual.text;

/**
 * CSS-facing {@code text-align} value — horizontal alignment of text inside its content box.
 *
 * <p>A port of CSS Text 3. <b>Inherited</b>, initial {@link #LEFT} (CSS says {@code start}, which is
 * {@code left} in every writing mode this engine supports — there are none others).</p>
 *
 * <p>{@link #JUSTIFY} fills every line but a paragraph's last; {@link #JUSTIFY_ALL} that one too. Both need text
 * that wraps. A text box places its one line by {@link #leadingFraction} and never justifies.</p>
 *
 * <h3>Vertical alignment is deliberately absent</h3>
 * <p>LDLib's {@code TextElement} carries a {@code textAlignVertical} to match its horizontal one. We
 * do not need it: {@code UIText} pushes its own height to fit its content, so the element <em>is</em>
 * the height of its text and there is no spare vertical room to align within. Positioning text in a
 * taller box is the container's job, via flex {@code align-items} — which is also how the web does it.
 * The gap only appears if someone forces an explicit height onto a {@code UIText}, and CSS's answer
 * there ({@code align-content}) is a separate property, not part of {@code text-align}.</p>
 */
public enum TextAlign {
    LEFT,
    CENTER,
    RIGHT,
    START,
    END,
    JUSTIFY,
    JUSTIFY_ALL;

    /** Fraction of the leftover space to put before the text: 0, ½ or 1. */
    public float leadingFraction() {
        return switch (this) {
            case LEFT, START, JUSTIFY, JUSTIFY_ALL -> 0f;
            case CENTER -> 0.5f;
            case RIGHT, END -> 1f;
        };
    }
}
