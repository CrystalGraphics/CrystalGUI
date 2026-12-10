package com.crystalgui.style.property.visual;

/**
 * CSS {@code container-type}: whether {@code @container} rules inside an element ask about its size.
 *
 * <pre>
 *   .sidebar { container-type: inline-size; }
 *   @container (max-width: 200px) { .label { display: none; } }
 * </pre>
 *
 * <p>Unlike a browser, the element still sizes to its contents: give it a width that does not depend on what the rules
 * change.</p>
 */
public enum ContainerType {
    NORMAL, SIZE, INLINE_SIZE
}
