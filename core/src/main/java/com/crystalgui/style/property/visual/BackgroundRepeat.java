package com.crystalgui.style.property.visual;

/**
 * CSS {@code background-repeat} and {@code mask-repeat}: whether an image smaller than the area is drawn again across it.
 *
 * <pre>
 *   background-repeat: repeat;      both ways, the initial
 *   background-repeat: repeat-x;    across only
 *   background-repeat: no-repeat;   once
 * </pre>
 */
public enum BackgroundRepeat {
    REPEAT, REPEAT_X, REPEAT_Y, NO_REPEAT;

    public boolean across() {
        return this == REPEAT || this == REPEAT_X;
    }

    public boolean down() {
        return this == REPEAT || this == REPEAT_Y;
    }
}
