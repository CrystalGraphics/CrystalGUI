package com.crystalgui.style.property.visual.lanes;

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
