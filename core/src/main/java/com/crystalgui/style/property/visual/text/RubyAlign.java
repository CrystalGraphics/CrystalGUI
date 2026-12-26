package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code ruby-align}: where the narrower of a ruby column's base and annotation sits.
 *
 * <p>{@code SPACE_AROUND} and {@code SPACE_BETWEEN} spread CJK letters and spaces across the wider, the first with
 * half a gap left at each end. A word of Latin letters has nowhere to stretch, so it is centred.</p>
 */
public enum RubyAlign {
    SPACE_AROUND, START, CENTER, SPACE_BETWEEN
}
