package com.crystalgui.style.property.visual.lanes;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;

/**
 * The properties of grid lanes layout (CSS Grid 3, masonry): items of a grid placed in the shortest lane, so uneven
 * items pack without the gaps a row-aligned grid leaves.
 *
 * <pre>{@code
 * .wall { display: grid-lanes; grid-template-columns: repeat(4, 1fr); gap: 8px; }
 * .wall { grid-lanes: repeat(4, 1fr) column fill-reverse; fit-tolerance: 0; }
 * }</pre>
 */
public final class GridLanes {

    private GridLanes() {
    }

    /** Whether {@code style} is a grid lanes container's. */
    public static boolean lanes(ComputedStyle style) {
        return style.get(DISPLAY).on();
    }

    /** Whether the lanes are columns: {@code grid-lanes-direction}, else whichever template is set (columns if both). */
    public static boolean columns(ComputedStyle style) {
        GridLanesDirection direction = style.get(DIRECTION);
        if (direction.axis() != GridLanesDirection.Axis.NORMAL) return direction.axis() == GridLanesDirection.Axis.COLUMN;
        // `none` is a template set to nothing: the other axis is the lanes
        boolean columns = !style.get(LayoutProperties.GRID_TEMPLATE_COLUMNS).components().isEmpty();
        boolean rows = !style.get(LayoutProperties.GRID_TEMPLATE_ROWS).components().isEmpty();
        return columns || !rows;
    }

    /** Loads the class: the registry calls it, so these names register with every other property. */
    public static void register() {
    }

    /** What {@code display} said, beside its layout value, which is {@code grid}. */
    public static final StyleProperty<LanesDisplay> DISPLAY =
            StylePropertyRegistry.create("lanes-display", LanesDisplay.class, LanesDisplay.NONE)
                    .setAuthoredThrough("display");
    public static final StyleProperty<FitTolerance> FIT_TOLERANCE = StylePropertyRegistry.create("fit-tolerance",
            FitTolerance.class, FitTolerance.NORMAL, raw -> StyleValue.of(raw, FitTolerance.parse(raw)));
    public static final StyleProperty<GridLanesDirection> DIRECTION = StylePropertyRegistry.create("grid-lanes-direction",
            GridLanesDirection.class, GridLanesDirection.NORMAL, raw -> StyleValue.of(raw, GridLanesDirection.parse(raw)));
    public static final StyleProperty<LanesPack> PACK =
            StylePropertyRegistry.create("grid-lanes-pack", LanesPack.class, LanesPack.NORMAL);
    public static final StyleProperty<MaxContentSizing> MAX_CONTENT_SIZING =
            StylePropertyRegistry.create("max-content-sizing", MaxContentSizing.class, MaxContentSizing.AUTO);
}
