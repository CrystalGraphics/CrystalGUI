package com.crystalgui.ui.service;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.ReadingFlow;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.FlexWrap;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A container's children in the order they are read, after Blink's {@code ReadingFlowContainer}: by
 * {@code reading-order}, then by {@code reading-flow}'s order. Read from the boxes of the last layout.
 */
final class ReadingSequence {

    private ReadingSequence() {
    }

    /** {@code node}'s composed children, reordered where it has a {@code reading-flow}. */
    static Iterable<UIElement> of(UIElement node) {
        ReadingFlow flow = node.computedStyle().get(StylePropertyRegistry.READING_FLOW);
        if (flow == ReadingFlow.NORMAL) return node.composedChildren();
        List<UIElement> children = new ArrayList<>();
        for (UIElement child : node.composedChildren()) children.add(child);
        place(node, flow, children);
        children.sort(Comparator.comparingInt(c -> c.computedStyle().get(StylePropertyRegistry.READING_ORDER)));
        return children;
    }

    private static void place(UIElement node, ReadingFlow flow, List<UIElement> children) {
        TaffyDisplay display = node.computedStyle().get(LayoutProperties.DISPLAY);
        boolean grid = flow == ReadingFlow.GRID_ROWS || flow == ReadingFlow.GRID_COLUMNS || flow == ReadingFlow.GRID_ORDER;
        boolean flex = flow == ReadingFlow.FLEX_VISUAL || flow == ReadingFlow.FLEX_FLOW;
        if (grid && display != TaffyDisplay.GRID || flex && display != TaffyDisplay.FLEX) return;
        if (flow == ReadingFlow.SOURCE_ORDER) return;
        if (flow == ReadingFlow.GRID_ORDER) {
            children.sort(Comparator.comparingInt(c -> c.computedStyle().get(StylePropertyRegistry.ORDER)));
            return;
        }
        boolean linesAreColumns = flow == ReadingFlow.GRID_COLUMNS;
        boolean backwards = false, linesBackwards = false;
        if (flex) {
            FlexDirection direction = node.computedStyle().get(LayoutProperties.FLEX_DIRECTION);
            linesAreColumns = direction == FlexDirection.COLUMN || direction == FlexDirection.COLUMN_REVERSE;
            if (flow == ReadingFlow.FLEX_FLOW) {
                backwards = direction == FlexDirection.ROW_REVERSE || direction == FlexDirection.COLUMN_REVERSE;
                linesBackwards = node.computedStyle().get(LayoutProperties.FLEX_WRAP) == FlexWrap.WRAP_REVERSE;
            }
        }
        byPlace(node, children, linesAreColumns, backwards, linesBackwards);
    }

    /** Line by line: a new line starts where an item begins past everything already in this one. */
    private static void byPlace(UIElement node, List<UIElement> children, boolean linesAreColumns, boolean backwards,
                                boolean linesBackwards) {
        Box container = node.box();
        if (container == null) return;
        record Item(UIElement element, float main, float cross, float end) {
        }
        List<Item> items = new ArrayList<>();
        List<UIElement> unplaced = new ArrayList<>();
        for (UIElement child : children) {
            Box box = child.box();
            if (box == null) {
                unplaced.add(child);
                continue;
            }
            Vector2f at = Box.originIn(box, container);
            float main = linesAreColumns ? at.y : at.x, cross = linesAreColumns ? at.x : at.y;
            float size = linesAreColumns ? box.width() : box.height();
            items.add(new Item(child, main, cross, cross + size));
        }
        items.sort(Comparator.comparingDouble(Item::cross));
        List<List<Item>> lines = new ArrayList<>();
        float end = Float.NEGATIVE_INFINITY;
        for (Item item : items) {
            if (item.cross() >= end - 0.5f) lines.add(new ArrayList<>());
            lines.get(lines.size() - 1).add(item);
            end = Math.max(end, item.end());
        }
        children.clear();
        for (int i = 0; i < lines.size(); i++) {
            List<Item> line = lines.get(linesBackwards ? lines.size() - 1 - i : i);
            line.sort(Comparator.comparingDouble(Item::main));
            for (int j = 0; j < line.size(); j++) children.add(line.get(backwards ? line.size() - 1 - j : j).element());
        }
        children.addAll(unplaced);
    }
}
