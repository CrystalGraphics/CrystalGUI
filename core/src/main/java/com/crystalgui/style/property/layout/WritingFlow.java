package com.crystalgui.style.property.layout;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.style.property.visual.border.CornerShapeProperties;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.crystalgui.style.property.StylePropertyRegistry.*;
import static com.crystalgui.style.property.layout.LayoutProperties.*;

/**
 * Which way an element's lines run: what turns a logical declaration into the physical property it sets there.
 *
 * <p>A logical name is read as the property it sets left to right in horizontal text, and {@link #turn} moves that to
 * the one it sets here:</p>
 *
 * <pre>{@code
 * // margin-inline-start, read as margin-left
 * new WritingFlow(WritingMode.VERTICAL_RL, false).turn(LayoutProperties.MARGIN_LEFT);   // margin-top
 * new WritingFlow(WritingMode.HORIZONTAL_TB, true).turn(LayoutProperties.MARGIN_LEFT);  // margin-right
 * }</pre>
 */
public record WritingFlow(WritingMode mode, boolean rtl) {

    public static final WritingFlow HORIZONTAL = new WritingFlow(WritingMode.HORIZONTAL_TB, false);

    private static final Pattern LOGICAL = Pattern.compile("(^|-)(block|inline)(-|$)|-(start|end)-(start|end)-");

    /** Whether a declaration of this name sets a side or a size by the writing mode rather than by the screen. */
    public static boolean isLogical(String name) {
        return !name.startsWith("--") && LOGICAL.matcher(name).find();
    }

    // Sides clockwise from the top, as CSS lists them
    private static final int UP = 0, EAST = 1, DOWN = 2, WEST = 3;

    /** A value no flow moves: horizontal text, left to right. */
    public boolean isHorizontal() {
        return mode == WritingMode.HORIZONTAL_TB && !rtl;
    }

    /** The property set here by a logical declaration that sets {@code property} in horizontal text, left to right. */
    @SuppressWarnings("unchecked")
    public <T> StyleProperty<T> turn(StyleProperty<T> property) {
        if (isHorizontal()) return property;
        Sides sides = Tables.SIDES.get(property);
        if (sides != null) return (StyleProperty<T>) sides.of.get(side(sides.at));
        Sides corner = Tables.CORNERS.get(property);
        if (corner != null) return (StyleProperty<T>) corner.of.get(corner(corner.at));
        StyleProperty<?> other = mode.isVertical() ? Tables.SIZES.get(property) : null;
        return other == null ? property : (StyleProperty<T>) other;
    }

    /** Where the side that is {@code at} in horizontal left-to-right text is here. */
    private int side(int at) {
        boolean vertical = mode.isVertical();
        int blockStart = !vertical ? UP : mode == WritingMode.VERTICAL_RL || mode == WritingMode.SIDEWAYS_RL ? EAST : WEST;
        int inlineStart = !vertical ? WEST : mode == WritingMode.SIDEWAYS_LR ? DOWN : UP;
        if (rtl) inlineStart = (inlineStart + 2) % 4;
        return switch (at) {
            case UP -> blockStart;
            case DOWN -> (blockStart + 2) % 4;
            case WEST -> inlineStart;
            default -> (inlineStart + 2) % 4;
        };
    }

    /** As {@link #side}, for corners clockwise from the top left: each is where its two sides meet. */
    private int corner(int at) {
        int a = side(at == 0 || at == 1 ? UP : DOWN), b = side(at == 0 || at == 3 ? WEST : EAST);
        int vertical = a == UP || a == DOWN ? a : b, horizontal = vertical == a ? b : a;
        if (vertical == UP) return horizontal == WEST ? 0 : 1;
        return horizontal == EAST ? 2 : 3;
    }

    /** One family of four, and which of them a property is. */
    private record Sides(List<StyleProperty<?>> of, int at) {}

    // Held apart so that naming this class doesn't initialise every property
    private static final class Tables {
        // Threads: filled once by the static initialiser
        static final Map<StyleProperty<?>, Sides> SIDES = new IdentityHashMap<>();
        // Threads: filled once by the static initialiser
        static final Map<StyleProperty<?>, Sides> CORNERS = new IdentityHashMap<>();
        // Threads: filled once by the static initialiser
        static final Map<StyleProperty<?>, StyleProperty<?>> SIZES = new IdentityHashMap<>();

        static {
            sides(MARGIN_TOP, MARGIN_RIGHT, MARGIN_BOTTOM, MARGIN_LEFT);
            sides(PADDING_TOP, PADDING_RIGHT, PADDING_BOTTOM, PADDING_LEFT);
            sides(TOP, RIGHT, BOTTOM, LEFT);
            sides(BORDER_TOP, BORDER_RIGHT, BORDER_BOTTOM, BORDER_LEFT);
            sides(BORDER_TOP_STYLE, BORDER_RIGHT_STYLE, BORDER_BOTTOM_STYLE, BORDER_LEFT_STYLE);
            sides(BORDER_TOP_COLOR, BORDER_RIGHT_COLOR, BORDER_BOTTOM_COLOR, BORDER_LEFT_COLOR);
            sides(SCROLL_MARGIN_TOP, SCROLL_MARGIN_RIGHT, SCROLL_MARGIN_BOTTOM, SCROLL_MARGIN_LEFT);
            sides(SCROLL_PADDING_TOP, SCROLL_PADDING_RIGHT, SCROLL_PADDING_BOTTOM, SCROLL_PADDING_LEFT);
            corners(BorderRadiusProperties.TOP_LEFT_X, BorderRadiusProperties.TOP_RIGHT_X, BorderRadiusProperties.BOTTOM_RIGHT_X, BorderRadiusProperties.BOTTOM_LEFT_X);
            corners(BorderRadiusProperties.TOP_LEFT_Y, BorderRadiusProperties.TOP_RIGHT_Y, BorderRadiusProperties.BOTTOM_RIGHT_Y, BorderRadiusProperties.BOTTOM_LEFT_Y);
            corners(CornerShapeProperties.TOP_LEFT, CornerShapeProperties.TOP_RIGHT, CornerShapeProperties.BOTTOM_RIGHT, CornerShapeProperties.BOTTOM_LEFT);
            size(WIDTH, HEIGHT);
            size(MIN_WIDTH, MIN_HEIGHT);
            size(MAX_WIDTH, MAX_HEIGHT);
            size(OVERFLOW_X, OVERFLOW_Y);
            size(OVERSCROLL_BEHAVIOR_X, OVERSCROLL_BEHAVIOR_Y);
        }

        private static void sides(StyleProperty<?>... four) {
            family(SIDES, four);
        }

        private static void corners(StyleProperty<?>... four) {
            family(CORNERS, four);
        }

        private static void family(Map<StyleProperty<?>, Sides> into, StyleProperty<?>... four) {
            List<StyleProperty<?>> all = List.of(four);
            for (int i = 0; i < four.length; i++) into.put(four[i], new Sides(all, i));
        }

        private static void size(StyleProperty<?> width, StyleProperty<?> height) {
            SIZES.put(width, height);
            SIZES.put(height, width);
        }
    }
}
