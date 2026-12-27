package com.crystalgui.style.property.layout;

/**
 * CSS's {@code writing-mode}: which way lines run, and which way they stack.
 *
 * <pre>{@code
 * element.computedStyle().get(LayoutProperties.WRITING_MODE) == WritingMode.VERTICAL_RL
 * }</pre>
 *
 * <p>Logical names, such as {@code margin-inline-start}, follow it. A vertical box is laid out turned on its side and
 * its text drawn turned with it; {@code Box} stays physical.</p>
 */
public enum WritingMode {
    HORIZONTAL_TB,
    VERTICAL_RL,
    VERTICAL_LR,
    SIDEWAYS_RL,
    SIDEWAYS_LR;

    public boolean isVertical() {
        return this != HORIZONTAL_TB;
    }
}
