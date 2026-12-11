package com.crystalgui.style.property.layout;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;

import dev.vfyjxf.taffy.style.FlexDirection;

/**
 * The old {@code -webkit-box} model's two properties that have no flexbox twin of their own. {@code display:
 * -webkit-box} is {@code display: flex} with a row direction ({@code DeclarationParser} writes both), and the rest of
 * the old names are aliases ({@code PropertyAliases}): {@code -webkit-box-align} is {@code align-items},
 * {@code -webkit-box-pack} {@code justify-content}, {@code -webkit-box-flex} {@code flex-grow} and
 * {@code -webkit-box-ordinal-group} {@code order}.
 *
 * <pre>{@code
 * .row   { display: -webkit-box; -webkit-box-pack: justify; }                          // a flex row, spaced out
 * .stack { display: -webkit-box; -webkit-box-orient: vertical; -webkit-box-direction: reverse; }   // column-reverse
 * }</pre>
 *
 * Direction and orientation make one flex direction between them, so they are read together, and only when one is set
 * ({@link #flexDirection}).
 */
public final class LegacyBoxProperties {

    /** {@code -webkit-box-orient}: the axis the children run along. */
    public enum Orient {
        HORIZONTAL, VERTICAL, INLINE_AXIS, BLOCK_AXIS
    }

    /** {@code -webkit-box-direction}: whether they run from the start or the end of that axis. */
    public enum Direction {
        NORMAL, REVERSE
    }

    public static final StyleProperty<Orient> WEBKIT_BOX_ORIENT =
            StylePropertyRegistry.create("-webkit-box-orient", Orient.class, Orient.HORIZONTAL);
    public static final StyleProperty<Direction> WEBKIT_BOX_DIRECTION =
            StylePropertyRegistry.create("-webkit-box-direction", Direction.class, Direction.NORMAL);

    private LegacyBoxProperties() {
    }

    /** Forces the class, so its properties register. */
    public static void init() {
    }

    /** The flex direction the two give, in the web's terms: a horizontal axis is a row, a vertical one a column. */
    public static FlexDirection flexDirection(Orient orient, Direction direction) {
        boolean column = orient == Orient.VERTICAL || orient == Orient.BLOCK_AXIS;
        boolean reverse = direction == Direction.REVERSE;
        return column ? reverse ? FlexDirection.COLUMN_REVERSE : FlexDirection.COLUMN
                : reverse ? FlexDirection.ROW_REVERSE : FlexDirection.ROW;
    }
}
