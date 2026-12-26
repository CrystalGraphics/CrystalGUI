package com.crystalgui.ui.box;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.lanes.GridLanes;
import com.crystalgui.style.property.visual.lanes.MaxContentSizing;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyDimension.Type;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.TaffyTree;

/**
 * {@code max-content-sizing: shrink-to-fit}: a box sized by {@code fit-content} or {@code max-content} is as wide as
 * the widest line its text wrapped to, not as wide as the room it was given.
 *
 * <pre>{@code
 * .tip { max-content-sizing: shrink-to-fit; width: fit-content; max-width: 320px; text-wrap: balance; }
 * }</pre>
 *
 * <p>After a layout wraps the text at the room it got, the box is given the widest line (a text's trailing space
 * excluded, nested boxes added up the way their container flows), and laid out again: the lines stay as they were.
 * Chromium's explainer (explainers-by-googlers/css-shrink-to-fit) defines it as the widest line of the layout at the
 * fit-content size, which is the same number; this reads it after the layout instead of laying out twice inside the
 * measure. Only a box whose {@code width} is {@code fit-content} or {@code max-content} is changed: one that fills its
 * container has no max-content size to shrink.</p>
 */
final class ShrinkToFit {

    private final Set<Box> boxes = new LinkedHashSet<>();

    /** As a box's style is applied. */
    void styled(Box box, ComputedStyle style) {
        TaffyDimension width = style.get(LayoutProperties.WIDTH);
        boolean on = style.get(GridLanes.MAX_CONTENT_SIZING) == MaxContentSizing.SHRINK_TO_FIT && width != null
                && (width.getType() == Type.FIT_CONTENT || width.getType() == Type.MAX_CONTENT);
        if (on) boxes.add(box);
        else boxes.remove(box);
    }

    void removed(Box box) {
        boxes.remove(box);
    }

    boolean isEmpty() {
        return boxes.isEmpty();
    }

    /** Before a layout: a box something changed in is sized by its style again, to be measured afresh. */
    void unpin(TaffyTree taffy) {
        for (Box box : boxes) {
            if (!taffy.isDirty(box.taffyId)) continue;
            box.bridge.setWidth(ZoomedLengths.of(box.node.computedStyle().get(LayoutProperties.WIDTH), box.zoom()));
        }
    }

    /** After a layout. True where a width was written and another layout is needed. */
    boolean apply(TaffyTree taffy) {
        boolean again = false;
        for (Box box : boxes) {
            float tight = tight(box);
            if (!(tight < box.width() - 0.5f)) continue;
            box.bridge.setWidth(TaffyDimension.length(tight * box.zoom()));
            taffy.markDirty(box.taffyId);
            again = true;
        }
        return again;
    }

    /** The narrowest border-box width, in CSS pixels, that keeps {@code box}'s lines as they are. */
    private static float tight(Box box) {
        float edges = box.width() - box.contentBoxWidth();
        if (box.node instanceof UIText text) return text.widestLine(box.contentBoxWidth()) + edges;
        float zoom = box.zoom();
        boolean row = rowFlow(box);
        float gap = box.columnGapPx(box.node.computedStyle(), box.width() * zoom) / zoom;
        float most = 0f, sum = 0f;
        int counted = 0;
        for (Box child : box.hosted) {
            if (child.hostOverride != null) continue;
            if (child.node.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE) continue;
            float across = tight(child) + (child.margin.left + child.margin.right) / zoom;
            most = Math.max(most, across);
            sum += across;
            counted++;
        }
        if (counted == 0) return box.width();
        return (row ? sum + gap * (counted - 1) : most) + edges;
    }

    private static boolean rowFlow(Box box) {
        FlexDirection direction = box.node.computedStyle().get(LayoutProperties.FLEX_DIRECTION);
        return direction == FlexDirection.ROW || direction == FlexDirection.ROW_REVERSE;
    }
}
