package com.crystalgui.ui.box;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.dimension.CalcSize;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.NodeId;
import dev.vfyjxf.taffy.tree.TaffyTree;

/**
 * {@code calc-size(auto, size + 20px)}: a box whose width or height, or a limit on one, is worked out from what a keyword
 * comes to.
 *
 * <p>Layout gives the box the keyword as its width or height and measures it; after that this asks each expression what
 * the measured size comes to, pins the property to it and lays out again. Only a box something changed in is measured
 * again, so a box that is left alone keeps its pinned sizes. One axis is measured once: {@code min-*} and {@code max-*}
 * with another keyword than the size's are worked out from the size's.</p>
 *
 * <p>What a keyword came to is kept. While only the calculation moves, as in a transition to {@code height: auto}, and
 * nothing in the box changed, the box is pinned from it and laid out once.</p>
 */
final class CalcSizes {

    private final Set<Box> boxes = new LinkedHashSet<>();
    /** Pinned since it was last measured: asking again would work out the answer from the answer. */
    private final Set<Box> pinned = new HashSet<>();

    private final Map<Box, Measured> kept = new HashMap<>();

    /** What a box's keywords came to, and what that was read under. */
    private record Measured(ComputedStyle style, float width, float height, float across, float boxWidth,
                            List<NodeId> children) {
    }

    /** The properties a {@code calc-size()} may be on, compared by their keyword alone, and what only paints. */
    private static final StyleProperty<?>[] CALCULATED = calculated();

    private static StyleProperty<?>[] calculated() {
        List<StyleProperty<?>> all = new ArrayList<>(Arrays.asList(BoxTree.DRAWN_ONLY));
        Collections.addAll(all, LayoutProperties.WIDTH, LayoutProperties.MIN_WIDTH, LayoutProperties.MAX_WIDTH,
                LayoutProperties.HEIGHT, LayoutProperties.MIN_HEIGHT, LayoutProperties.MAX_HEIGHT);
        return all.toArray(new StyleProperty<?>[0]);
    }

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
        kept.remove(box);
    }

    boolean isEmpty() {
        return boxes.isEmpty();
    }

    /**
     * Before a layout: a box something changed in is given its keyword again, to be measured afresh, unless what it
     * measured before still holds.
     */
    void unpin(TaffyTree taffy) {
        for (Box box : boxes) {
            if (!taffy.isDirty(box.taffyId)) continue;
            pinned.remove(box);
            ComputedStyle style = box.node.computedStyle();
            float zoom = box.zoom();
            Measured measured = kept.get(box);
            if (measured != null && holds(taffy, box, style, measured)) {
                pinned.add(box);
                write(taffy, box, style, measured.width(), measured.height());
                continue;
            }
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
            float width = box.width(), height = box.height();
            if (write(taffy, box, style, width, height)) {
                again = true;
                // A box with no child nodes can change what it holds with nothing here to see it by
                List<NodeId> children = taffy.getChildren(box.taffyId);
                if (!children.isEmpty()) {
                    kept.put(box, new Measured(style, width, height, across(box), width, new ArrayList<>(children)));
                }
            }
        }
        return again;
    }

    /** Whether {@code box} would measure as it did: nothing in it moved, and nothing its measure was read under. */
    private static boolean holds(TaffyTree taffy, Box box, ComputedStyle style, Measured measured) {
        if (!ComputedStyle.sameExcept(measured.style(), style, CALCULATED)
                || !sameKeywords(measured.style(), style)
                || across(box) != measured.across()) {
            return false;
        }
        // Where only its height is measured, the width it wraps at is its own
        if (measured(style, LayoutProperties.WIDTH, LayoutProperties.MIN_WIDTH, LayoutProperties.MAX_WIDTH) == null
                && box.width() != measured.boxWidth()) {
            return false;
        }
        if (measured(style, LayoutProperties.WIDTH, LayoutProperties.MIN_WIDTH, LayoutProperties.MAX_WIDTH) != null
                && measured(style, LayoutProperties.HEIGHT, LayoutProperties.MIN_HEIGHT, LayoutProperties.MAX_HEIGHT) != null) {
            return false;
        }
        List<NodeId> children = taffy.getChildren(box.taffyId);
        if (!children.equals(measured.children())) return false;
        // A change anywhere below marks the child it is under
        for (NodeId child : children) {
            if (taffy.isDirty(child)) return false;
        }
        return true;
    }

    private static boolean sameKeywords(ComputedStyle a, ComputedStyle b) {
        for (int i = BoxTree.DRAWN_ONLY.length; i < CALCULATED.length; i++) {
            @SuppressWarnings("unchecked") StyleProperty<TaffyDimension> size = (StyleProperty<TaffyDimension>) CALCULATED[i];
            if (!Objects.equals(keyword(a.get(size)), keyword(b.get(size)))) return false;
        }
        return true;
    }

    private static TaffyDimension keyword(TaffyDimension size) {
        return CalcSize.measures(size) ? ((CalcSize) size.getCalcExpression()).basis() : size;
    }

    private static float across(Box box) {
        Box in = box.placedIn();
        if (in == null) return Float.NaN;
        boolean absolute = box.node.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE;
        return absolute ? in.clientWidth() : in.contentBoxWidth();
    }

    /** Pins {@code box} to what its calculations make of {@code width} and {@code height}. True where one was written. */
    private boolean write(TaffyTree taffy, Box box, ComputedStyle style, float width, float height) {
        float zoom = box.zoom();
        boolean wrote = false;
        Box in = box.placedIn();
        boolean absolute = style.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE;
        float across = across(box);
        // A height that follows its contents is no size to take a percentage of
        float down = in == null ? Float.NaN : absolute ? in.clientHeight()
                : in.placedIn() != null && in.node.computedStyle().get(LayoutProperties.HEIGHT).isAuto() ? 0f
                : in.contentBoxHeight();
        if (measured(style, LayoutProperties.WIDTH, LayoutProperties.MIN_WIDTH, LayoutProperties.MAX_WIDTH) != null) {
            TaffyDimension min = style.get(LayoutProperties.MIN_WIDTH), max = style.get(LayoutProperties.MAX_WIDTH);
            TaffyDimension size = style.get(LayoutProperties.WIDTH);
            box.bridge.setWidth(CalcSize.measures(size) ? pin(size, width, across, zoom) : ZoomedLengths.of(size, zoom));
            // A browser's `auto` minimum is nothing to add to
            if (CalcSize.measures(min)) box.bridge.setMinWidth(pin(min, auto(min) ? 0f : width, across, zoom));
            if (CalcSize.measures(max)) box.bridge.setMaxWidth(pin(max, width, across, zoom));
            wrote = true;
        }
        if (measured(style, LayoutProperties.HEIGHT, LayoutProperties.MIN_HEIGHT, LayoutProperties.MAX_HEIGHT) != null) {
            TaffyDimension min = style.get(LayoutProperties.MIN_HEIGHT), max = style.get(LayoutProperties.MAX_HEIGHT);
            TaffyDimension size = style.get(LayoutProperties.HEIGHT);
            box.bridge.setHeight(CalcSize.measures(size) ? pin(size, height, down, zoom) : ZoomedLengths.of(size, zoom));
            if (CalcSize.measures(min)) box.bridge.setMinHeight(pin(min, auto(min) ? 0f : height, down, zoom));
            if (CalcSize.measures(max)) box.bridge.setMaxHeight(pin(max, height, down, zoom));
            wrote = true;
        }
        if (wrote) taffy.markDirty(box.taffyId);
        return wrote;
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
