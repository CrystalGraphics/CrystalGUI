package com.crystalgui.ui.box;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.dimension.CalcSize;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.TaffyTree;

/**
 * {@code calc-size(auto, size + 20px)}: a box whose width or height, or a limit on one, is worked out from what a keyword
 * comes to.
 *
 * <p>Layout gives the box the keyword as its width or height and measures it; after that this asks each expression what
 * the measured size comes to, pins the property to it and lays out again. Only a box something changed in is measured
 * again, so a box that is left alone keeps its pinned sizes. One axis is measured once: {@code min-*} and {@code max-*}
 * with another keyword than the size's are worked out from the size's.</p>
 */
final class CalcSizes {

    private final Set<Box> boxes = new LinkedHashSet<>();
    /** Pinned since it was last measured: asking again would work out the answer from the answer. */
    private final Set<Box> pinned = new HashSet<>();

    /** As a box's style is applied. */
    void styled(Box box, ComputedStyle style) {
        if (measured(style, LayoutProperties.WIDTH, LayoutProperties.MIN_WIDTH, LayoutProperties.MAX_WIDTH) != null
                || measured(style, LayoutProperties.HEIGHT, LayoutProperties.MIN_HEIGHT, LayoutProperties.MAX_HEIGHT) != null) {
            boxes.add(box);
        } else {
            removed(box);
        }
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
            float zoom = box.zoom();
            CalcSize width = measured(style, LayoutProperties.WIDTH, LayoutProperties.MIN_WIDTH, LayoutProperties.MAX_WIDTH);
            if (width != null) {
                box.bridge.setWidth(ZoomedLengths.of(width.basis(), zoom));
                if (CalcSize.measures(style.get(LayoutProperties.MIN_WIDTH))) box.bridge.setMinWidth(TaffyDimension.length(0f));
                if (CalcSize.measures(style.get(LayoutProperties.MAX_WIDTH))) box.bridge.setMaxWidth(TaffyDimension.auto());
            }
            CalcSize height = measured(style, LayoutProperties.HEIGHT, LayoutProperties.MIN_HEIGHT, LayoutProperties.MAX_HEIGHT);
            if (height != null) {
                box.bridge.setHeight(ZoomedLengths.of(height.basis(), zoom));
                if (CalcSize.measures(style.get(LayoutProperties.MIN_HEIGHT))) box.bridge.setMinHeight(TaffyDimension.length(0f));
                if (CalcSize.measures(style.get(LayoutProperties.MAX_HEIGHT))) box.bridge.setMaxHeight(TaffyDimension.auto());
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
            boolean wrote = false;
            Box in = box.placedIn();
            boolean absolute = style.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE;
            float across = in == null ? Float.NaN : absolute ? in.clientWidth() : in.contentBoxWidth();
            // A height that follows its contents is no size to take a percentage of
            float down = in == null ? Float.NaN : absolute ? in.clientHeight()
                    : in.placedIn() != null && in.node.computedStyle().get(LayoutProperties.HEIGHT).isAuto() ? 0f
                    : in.contentBoxHeight();
            if (measured(style, LayoutProperties.WIDTH, LayoutProperties.MIN_WIDTH, LayoutProperties.MAX_WIDTH) != null) {
                float basis = box.width();
                TaffyDimension min = style.get(LayoutProperties.MIN_WIDTH), max = style.get(LayoutProperties.MAX_WIDTH);
                TaffyDimension width = style.get(LayoutProperties.WIDTH);
                box.bridge.setWidth(CalcSize.measures(width) ? pin(width, basis, across, zoom) : ZoomedLengths.of(width, zoom));
                // A browser's `auto` minimum is nothing to add to
                if (CalcSize.measures(min)) box.bridge.setMinWidth(pin(min, auto(min) ? 0f : basis, across, zoom));
                if (CalcSize.measures(max)) box.bridge.setMaxWidth(pin(max, basis, across, zoom));
                wrote = true;
            }
            if (measured(style, LayoutProperties.HEIGHT, LayoutProperties.MIN_HEIGHT, LayoutProperties.MAX_HEIGHT) != null) {
                float basis = box.height();
                TaffyDimension min = style.get(LayoutProperties.MIN_HEIGHT), max = style.get(LayoutProperties.MAX_HEIGHT);
                TaffyDimension height = style.get(LayoutProperties.HEIGHT);
                box.bridge.setHeight(CalcSize.measures(height) ? pin(height, basis, down, zoom) : ZoomedLengths.of(height, zoom));
                if (CalcSize.measures(min)) box.bridge.setMinHeight(pin(min, auto(min) ? 0f : basis, down, zoom));
                if (CalcSize.measures(max)) box.bridge.setMaxHeight(pin(max, basis, down, zoom));
                wrote = true;
            }
            if (wrote) {
                taffy.markDirty(box.taffyId);
                again = true;
            }
        }
        return again;
    }

    /** The {@code calc-size()} whose keyword an axis is measured at: the size's, else a limit's; null where none is one. */
    private static CalcSize measured(ComputedStyle style, StyleProperty<TaffyDimension> size,
                                     StyleProperty<TaffyDimension> min, StyleProperty<TaffyDimension> max) {
        TaffyDimension each = style.get(size);
        if (!CalcSize.measures(each)) each = style.get(min);
        if (!CalcSize.measures(each)) each = style.get(max);
        return CalcSize.measures(each) ? (CalcSize) each.getCalcExpression() : null;
    }

    private static boolean auto(TaffyDimension size) {
        return ((CalcSize) size.getCalcExpression()).basis().isAuto();
    }

    private static TaffyDimension pin(TaffyDimension size, float basis, float container, float zoom) {
        return TaffyDimension.length(Math.max(0f, ((CalcSize) size.getCalcExpression()).calculation().resolve(basis, container)) * zoom);
    }
}
