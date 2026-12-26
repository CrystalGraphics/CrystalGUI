package com.crystalgui.ui.box;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.dimension.CalcSize;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.tree.TaffyTree;

/**
 * {@code calc-size(auto, size + 20px)}: a box whose width or height is worked out from what a keyword comes to.
 *
 * <p>Layout gives the box the expression's keyword and measures it; after that this asks the expression what the measured
 * size comes to, pins the box to it and lays out again. Only a box something changed in is measured again, so a box
 * that is left alone keeps its pinned size.</p>
 */
final class CalcSizes {

    private final Set<Box> boxes = new LinkedHashSet<>();
    /** Pinned since it was last measured: asking again would work out the answer from the answer. */
    private final Set<Box> pinned = new HashSet<>();

    /** As a box's style is applied. */
    void styled(Box box, ComputedStyle style) {
        if (CalcSize.is(style.get(LayoutProperties.WIDTH)) || CalcSize.is(style.get(LayoutProperties.HEIGHT))) boxes.add(box);
        else removed(box);
    }

    void removed(Box box) {
        boxes.remove(box);
        pinned.remove(box);
    }

    boolean isEmpty() {
        return boxes.isEmpty();
    }

    /** Before a layout: a box something changed in is given its keyword again, to be measured afresh. */
    void unpin(TaffyTree taffy) {
        for (Box box : boxes) {
            if (!taffy.isDirty(box.taffyId)) continue;
            pinned.remove(box);
            ComputedStyle style = box.node.computedStyle();
            if (CalcSize.is(style.get(LayoutProperties.WIDTH))) {
                box.bridge.setWidth(ZoomedLengths.of(style.get(LayoutProperties.WIDTH), box.zoom()));
            }
            if (CalcSize.is(style.get(LayoutProperties.HEIGHT))) {
                box.bridge.setHeight(ZoomedLengths.of(style.get(LayoutProperties.HEIGHT), box.zoom()));
            }
        }
    }

    /** After a layout. True where a size was written and another layout is needed. */
    boolean apply(TaffyTree taffy) {
        boolean again = false;
        for (Box box : boxes) {
            if (!pinned.add(box)) continue;
            ComputedStyle style = box.node.computedStyle();
            float zoom = box.zoom();
            TaffyDimension width = style.get(LayoutProperties.WIDTH), height = style.get(LayoutProperties.HEIGHT);
            if (CalcSize.is(width)) {
                float target = ((CalcSize) width.getCalcExpression()).resolve(box.width());
                box.bridge.setWidth(TaffyDimension.length(Math.max(0f, target) * zoom));
                again = true;
            }
            if (CalcSize.is(height)) {
                float target = ((CalcSize) height.getCalcExpression()).resolve(box.height());
                box.bridge.setHeight(TaffyDimension.length(Math.max(0f, target) * zoom));
                again = true;
            }
            if (again) taffy.markDirty(box.taffyId);
        }
        return again;
    }
}
