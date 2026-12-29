package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code text-combine-upright}: a short run of a vertical line, such as a day number, set across it in one square.
 *
 * <pre>{@code
 * date { writing-mode: vertical-rl; }
 * date num { text-combine-upright: all; }   // "12" stands upright, both digits in one character's room
 * }</pre>
 *
 * <p>Only {@code vertical-rl} and {@code vertical-lr} combine. Text wider than one em is narrowed to fit.</p>
 */
public enum TextCombineUpright {
    NONE,
    ALL
}
