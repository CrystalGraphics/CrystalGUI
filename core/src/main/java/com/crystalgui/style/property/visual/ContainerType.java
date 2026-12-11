package com.crystalgui.style.property.visual;

/**
 * CSS {@code container-type}: whether {@code @container} rules inside an element ask about its size.
 *
 * <pre>
 *   .sidebar { container-type: inline-size; }
 *   @container (max-width: 200px) { .label { display: none; } }
 * </pre>
 *
 * <p>{@code scroll-state} makes it a container for {@code scroll-state()} queries instead, which ask whether it can
 * scroll, last scrolled, is stuck or snapped: {@code @container scroll-state(scrollable: bottom) { ... }}.</p>
 *
 * <p>Unlike a browser, the element still sizes to its contents: give it a width that does not depend on what the rules
 * change.</p>
 */
public enum ContainerType {
    NORMAL, SIZE, INLINE_SIZE,
    /** What {@code @container scroll-state(...)} asks about: how far it scrolls, whether it is stuck or snapped. */
    SCROLL_STATE
}
