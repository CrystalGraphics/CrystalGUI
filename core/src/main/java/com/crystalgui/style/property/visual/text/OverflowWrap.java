package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code overflow-wrap}: what happens to a word wider than a whole line. The initial value here is
 * {@code break-word}, not CSS's {@code normal}.
 *
 * <pre>
 *   overflow-wrap: break-word;   split it (anywhere does the same)
 *   overflow-wrap: normal;       leave it whole, past the edge
 * </pre>
 */
public enum OverflowWrap {
    NORMAL, BREAK_WORD, ANYWHERE
}
