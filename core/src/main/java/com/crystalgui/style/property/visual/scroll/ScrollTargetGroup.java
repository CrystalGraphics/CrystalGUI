package com.crystalgui.style.property.visual.scroll;

/**
 * CSS {@code scroll-target-group}: whether an element's links, those with an {@code href} of {@code #id}, are scroll
 * markers, as a table of contents is.
 *
 * <pre>{@code
 * .contents                      { scroll-target-group: auto; }
 * .contents text:target-current  { color: gold; }
 * }</pre>
 */
public enum ScrollTargetGroup {
    NONE,
    AUTO
}
