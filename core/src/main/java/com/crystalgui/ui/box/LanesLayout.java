package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.length.LPSize;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.lanes.FitTolerance;
import com.crystalgui.style.property.visual.lanes.GridLanes;
import com.crystalgui.style.property.visual.lanes.GridLanesDirection;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.TaffyTree;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CSS grid lanes (masonry): a grid whose items each go into the shortest lane, so items of different heights pack with
 * no row-aligned gaps.
 *
 * <p>The container is an ordinary grid to Taffy, which sizes its lanes (its tracks, read through
 * {@link TaffyTree#watchTracks}). After that layout each item is given its lane's thickness, laid out again, and then
 * placed where the lane it chooses ends: the lane at least as short as every other within {@code fit-tolerance}, the
 * first of those after the lane the last item went to. The container is given the height (or width) of the fullest lane.
 * Runs after layout like {@link ColumnLayout}, and costs a check where there is none.</p>
 *
 * <p>Not done: an item spanning lanes, or placed in one with {@code grid-column}, is placed as one lane's; and
 * {@code grid-lanes-pack: dense} places as {@code normal} does, which differs only with spanning items.</p>
 */
final class LanesLayout {

    private final Set<Box> containers = new LinkedHashSet<>();

    /** The thickness each lane's items were last given, and the length of the fullest lane. */
    private static final class State {
        float length = Float.NaN;
    }

    private final java.util.Map<Box, State> states = new java.util.HashMap<>();

    static boolean lanes(ComputedStyle style) {
        return style.get(GridLanes.DISPLAY).on();
    }

    /** As a box's style is applied. */
    void styled(Box box, ComputedStyle style) {
        if (lanes(style)) {
            containers.add(box);
            states.computeIfAbsent(box, b -> new State()).length = Float.NaN;
            // Items keep the length the content gives them: the lane is what sets the other
            box.bridge.setAlignItems(columns(style) ? AlignItems.START : AlignItems.AUTO);
            box.bridge.setJustifyItems(columns(style) ? AlignItems.AUTO : AlignItems.START);
            // Items fill the lanes' own direction, so only the template's tracks are lanes and the rest are items' extent
            box.bridge.setGridAutoFlow(columns(style) ? dev.vfyjxf.taffy.style.GridAutoFlow.ROW : dev.vfyjxf.taffy.style.GridAutoFlow.COLUMN);
        } else if (containers.remove(box)) {
            states.remove(box);
        }
    }

    boolean isEmpty() {
        return containers.isEmpty();
    }

    void removed(Box box) {
        containers.remove(box);
        states.remove(box);
    }

    /** Whether the lanes are columns: {@code grid-lanes-direction}, else whichever template is set (columns if both). */
    static boolean columns(ComputedStyle style) {
        GridLanesDirection direction = style.get(GridLanes.DIRECTION);
        if (direction.axis() != GridLanesDirection.Axis.NORMAL) return direction.axis() == GridLanesDirection.Axis.COLUMN;
        // `none` is a template set to nothing: the other axis is the lanes
        boolean columns = !style.get(LayoutProperties.GRID_TEMPLATE_COLUMNS).components().isEmpty();
        boolean rows = !style.get(LayoutProperties.GRID_TEMPLATE_ROWS).components().isEmpty();
        return columns || !rows;
    }

    /** Places every container's items. True where another layout pass is needed. */
    boolean apply(TaffyTree taffy) {
        boolean again = false;
        for (Box box : containers) again |= apply(taffy, box);
        return again;
    }

    private boolean apply(TaffyTree taffy, Box box) {
        ComputedStyle style = box.node.computedStyle();
        TaffyTree.GridTracks tracks = taffy.gridTracks(box.taffyId);
        if (tracks == null) return false;
        boolean columns = columns(style);
        float[] start = columns ? tracks.columnStart() : tracks.rowStart();
        float[] size = columns ? tracks.columnSize() : tracks.rowSize();
        GridLanesDirection direction = style.get(GridLanes.DIRECTION);
        List<Box> items = new ArrayList<>();
        for (Box child : box.hosted) {
            if (child.hostOverride != null) continue;
            if (child.node.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE) continue;
            items.add(child);
        }
        // A track list holds one more start than size: where the last track ends
        int n = size.length;
        if (n == 0) return false;

        float[] fill = new float[n];
        float zoom = box.zoom();
        float font = style.get(StylePropertyRegistry.FONT_SIZE) * zoom;
        float contentLength = columns ? box.width : box.height;
        float tolerance = style.get(GridLanes.FIT_TOLERANCE).pixels(font, contentLength);
        float gap = alongGap(style, box, columns);
        float origin = columns ? box.border.top + box.padding.top : box.border.left + box.padding.left;
        for (int i = 0; i < n; i++) fill[i] = origin;
        int[] laneOf = new int[items.size()];
        int[] order = new int[n];
        for (int i = 0; i < n; i++) order[i] = direction.trackReverse() ? n - 1 - i : i;
        int last = -1;
        // Each item as thick as the lane it is going to, and laid out again if that moved
        boolean again = false;
        for (int k = 0; k < items.size(); k++) {
            Box child = items.get(k);
            last = choose(fill, size, order, tolerance, last);
            int lane = order[last];
            laneOf[k] = lane;
            TaffyDimension thickness = child.node.computedStyle().get(columns ? LayoutProperties.WIDTH : LayoutProperties.HEIGHT);
            float want = size[lane] - (columns ? child.margin.left + child.margin.right : child.margin.top + child.margin.bottom);
            float have = columns ? child.width : child.height;
            if (thickness.isAuto() && want > 0f && Math.abs(have - want) > 0.01f) {
                if (columns) child.bridge.setWidth(TaffyDimension.length(want));
                else child.bridge.setHeight(TaffyDimension.length(want));
                taffy.markDirty(child.taffyId);
                again = true;
            }
            fill[lane] += outer(child, columns) + gap;
        }
        if (again) return true;

        // Placed: each item where its lane had filled to
        java.util.Arrays.fill(fill, origin);
        float fullest = origin;
        float[] at = new float[items.size()];
        for (int k = 0; k < items.size(); k++) {
            int lane = laneOf[k];
            at[k] = fill[lane];
            fill[lane] += outer(items.get(k), columns) + gap;
            fullest = Math.max(fullest, fill[lane] - gap);
        }
        float end = columns ? box.padding.bottom + box.border.bottom : box.padding.right + box.border.right;
        float total = fullest + end;
        for (int k = 0; k < items.size(); k++) {
            Box child = items.get(k);
            int lane = laneOf[k];
            float outerStart = direction.fillReverse() ? origin + (fullest - origin) - (at[k] - origin) - outer(child, columns) : at[k];
            float along = outerStart + (columns ? child.margin.top : child.margin.left);
            float across = start[lane] + (columns ? child.margin.left : child.margin.top);
            if (columns) move(child, across, along);
            else move(child, along, across);
        }
        State state = states.get(box);
        TaffyDimension length = style.get(columns ? LayoutProperties.HEIGHT : LayoutProperties.WIDTH);
        if (length.isAuto() && (state == null || Float.isNaN(state.length) || Math.abs(total - state.length) > 0.01f)) {
            if (columns) box.bridge.setHeight(TaffyDimension.length(total));
            else box.bridge.setWidth(TaffyDimension.length(total));
            if (state != null) state.length = total;
            taffy.markDirty(box.taffyId);
            return true;
        }
        return false;
    }

    /** The gap between items along a lane, in device pixels: {@code row-gap}, else the one {@code gap} gave. */
    private static float alongGap(ComputedStyle style, Box box, boolean columns) {
        StyleProperty<LengthPercentageAuto> own = columns ? LayoutProperties.ROW_GAP : LayoutProperties.COLUMN_GAP;
        float basis = columns ? box.height : box.width;
        // isSet: the longhands start at zero, which must not hide `gap`
        if (style.isSet(own)) return style.get(own).resolveOrZero(basis) * (style.get(own).isPercent() ? 1f : box.zoom());
        LPSize gap = style.get(LayoutProperties.GAP);
        dev.vfyjxf.taffy.style.LengthPercentage part = columns ? gap.size().height : gap.size().width;
        return part.resolveOrZero(basis) * (part.isPercent() ? 1f : box.zoom());
    }

    /** The extent of {@code child} along its lane with its margins. */
    private static float outer(Box child, boolean columns) {
        return columns ? child.margin.top + child.height + child.margin.bottom
                : child.margin.left + child.width + child.margin.right;
    }

    /**
     * Where in {@code order} the next item goes: any lane no more than {@code tolerance} longer than the shortest ties for
     * it, and of those the first after position {@code last} wins, wrapping, so ties move forward.
     */
    private static int choose(float[] fill, float[] size, int[] order, float tolerance, int last) {
        int n = fill.length;
        float shortest = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) if (size[i] > 0f) shortest = Math.min(shortest, fill[i]);
        for (int step = 1; step <= n; step++) {
            int at = Math.floorMod(last + step, n);
            int lane = order[at];
            if (size[lane] > 0f && fill[lane] <= shortest + tolerance) return at;
        }
        return 0;
    }

    private static void move(Box child, float x, float y) {
        if (x != child.x || y != child.y) {
            child.x = x;
            child.y = y;
            child.tree().transformsChanged(child);
        }
    }
}
