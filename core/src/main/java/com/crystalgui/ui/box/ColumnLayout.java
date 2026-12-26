package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.column.ColumnBreak;
import com.crystalgui.style.property.visual.column.ColumnFill;
import com.crystalgui.style.property.visual.column.ColumnSpan;
import dev.vfyjxf.taffy.style.BoxSizing;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.TaffyTree;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CSS multi-column layout over whole children: each child element goes into a column unbroken, the columns balanced
 * unless {@code column-fill: auto} fills them in turn. Nothing is split between columns, so {@code orphans},
 * {@code widows} and {@code box-decoration-break} have nothing to say.
 *
 * <p>Runs after layout: the container's right padding makes its children lay out at one column's width, they are then
 * moved into place, and the container is given the height of the tallest column. Where either of those changes what
 * was laid out, the caller lays out once more.</p>
 */
final class ColumnLayout {

    private final Set<Box> containers = new LinkedHashSet<>();

    static boolean columned(ComputedStyle style) {
        return style.get(StylePropertyRegistry.COLUMN_COUNT) > 0 || style.get(StylePropertyRegistry.COLUMN_WIDTH).value() >= 0f;
    }

    /** As a box's style is applied, which also drops what was pinned on it. */
    void styled(Box box, ComputedStyle style) {
        if (columned(style)) {
            containers.add(box);
        } else if (containers.remove(box)) {
            box.columns = null;
        } else {
            return;
        }
        if (box.columns != null) box.columns.padding = box.columns.height = Float.NaN;
    }

    boolean isEmpty() {
        return containers.isEmpty();
    }

    void removed(Box box) {
        containers.remove(box);
    }

    /** What one container was last given, and where its rules go. */
    static final class State {
        /** The right padding added to make a column's width, and the height written; NaN for not yet. */
        float padding = Float.NaN, height = Float.NaN;
        /** Each rule's {@code x, top, bottom}, in the box's pixels. */
        float[] rules = new float[0];
    }

    /** Places every container's children. True where another layout pass is needed. */
    boolean apply(TaffyTree taffy) {
        boolean again = false;
        for (Box box : containers) again |= apply(taffy, box);
        return again;
    }

    /** How many columns, how wide and how far apart, in {@code width} device pixels. */
    record Geometry(int count, float width, float gap) {
    }

    static Geometry geometry(Box box, float width) {
        ComputedStyle style = box.node.computedStyle();
        float font = style.get(StylePropertyRegistry.FONT_SIZE) * box.zoom();
        float gap = style.isSet(LayoutProperties.COLUMN_GAP) || style.isSet(LayoutProperties.GAP)
                ? Math.max(0f, box.columnGapPx(style, width)) : font;
        int count = style.get(StylePropertyRegistry.COLUMN_COUNT);
        CssLength wanted = style.get(StylePropertyRegistry.COLUMN_WIDTH);
        if (wanted.value() >= 0f) {
            float ideal = wanted.unit() == CssLength.Unit.EM ? wanted.value() * font : wanted.value() * box.zoom();
            int fit = Math.max(1, (int) ((width + gap) / (Math.max(1f, ideal) + gap)));
            count = count > 0 ? Math.min(count, fit) : fit;
        }
        count = Math.max(1, count);
        return new Geometry(count, Math.max(0f, (width - gap * (count - 1)) / count), gap);
    }

    private boolean apply(TaffyTree taffy, Box box) {
        ComputedStyle style = box.node.computedStyle();
        State state = box.columns == null ? box.columns = new State() : box.columns;
        float added = Float.isNaN(state.padding) ? 0f : state.padding;
        float left = box.border.left + box.padding.left;
        float width = box.width - left - box.border.right - (box.padding.right - added);
        if (!(width > 0f)) return false;

        // Text alone is dealt out line by line, by its run
        if (box.inlineRuns != null && box.inline.flowsColumns(box)) {
            box.inline.rules(box, state);
            return false;
        }
        Geometry columns = geometry(box, width);
        float gap = columns.gap(), column = columns.width();
        int count = columns.count();

        boolean content = box.bridge.style.boxSizing == BoxSizing.CONTENT_BOX;
        if (content) borderBox(box, added);

        boolean again = false;
        float padding = width - column;
        if (content || Math.abs(padding - added) > 0.01f || Float.isNaN(state.padding)) {
            float base = box.padding.right - added;
            box.bridge.setPaddingRight(LengthPercentageAuto.length(base + padding));
            state.padding = padding;
            taffy.markDirty(box.taffyId);
            return true;        // the children are at the wrong width: measure them again first
        }

        // Runs of children between spanners, each balanced on its own
        float top = box.border.top + box.padding.top, y = top;
        List<Box> run = new ArrayList<>();
        List<float[]> rules = new ArrayList<>();
        float limit = style.get(StylePropertyRegistry.COLUMN_FILL) == ColumnFill.AUTO && !style.get(LayoutProperties.HEIGHT).isAuto()
                ? box.height - box.border.top - box.border.bottom - box.padding.top - box.padding.bottom : 0f;
        for (Box child : box.hosted) {
            ComputedStyle of = child.node.computedStyle();
            if (child.hostOverride != null || of.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE) continue;
            if (of.get(StylePropertyRegistry.COLUMN_SPAN) == ColumnSpan.ALL) {
                y = lay(box, run, count, column, gap, left, y, limit, rules);
                run.clear();
                if (Math.abs(child.width - (width - child.margin.left - child.margin.right)) > 0.01f) {
                    child.bridge.setWidth(TaffyDimension.length(width - child.margin.left - child.margin.right));
                    taffy.markDirty(child.taffyId);
                    again = true;
                }
                move(child, left + child.margin.left, y + child.margin.top);
                y += child.margin.top + child.height + child.margin.bottom;
                continue;
            }
            run.add(child);
        }
        y = lay(box, run, count, column, gap, left, y, limit, rules);

        state.rules = new float[rules.size() * 3];
        for (int i = 0; i < rules.size(); i++) System.arraycopy(rules.get(i), 0, state.rules, i * 3, 3);
        if (style.get(LayoutProperties.HEIGHT).isAuto()) {
            float height = y + box.padding.bottom + box.border.bottom;
            if (Float.isNaN(state.height) || Math.abs(height - state.height) > 0.01f) {
                box.bridge.setHeight(TaffyDimension.length(height));
                state.height = height;
                taffy.markDirty(box.taffyId);
                again = true;
            }
        }
        return again;
    }

    /**
     * The same box as {@code border-box}: the padding added for a column's width would widen a {@code content-box} one.
     * A percentage size then counts its padding and border in.
     */
    private static void borderBox(Box box, float added) {
        TaffyDimension width = box.bridge.style.size.width, height = box.bridge.style.size.height;
        box.bridge.setBoxSizing(BoxSizing.BORDER_BOX);
        if (width.getType() == TaffyDimension.Type.LENGTH) {
            box.bridge.setWidth(TaffyDimension.length(width.getValue()
                    + box.border.left + box.border.right + box.padding.left + box.padding.right - added));
        }
        if (height.getType() == TaffyDimension.Type.LENGTH) {
            box.bridge.setHeight(TaffyDimension.length(height.getValue()
                    + box.border.top + box.border.bottom + box.padding.top + box.padding.bottom));
        }
    }

    /** Puts one run of children into columns from {@code top}, and answers where the next thing starts. */
    private static float lay(Box box, List<Box> run, int count, float column, float gap, float left, float top,
                             float limit, List<float[]> rules) {
        if (run.isEmpty()) return top;
        float tallest = 0f, total = 0f;
        for (Box child : run) {
            float outer = child.margin.top + child.height + child.margin.bottom;
            tallest = Math.max(tallest, outer);
            total += outer;
        }
        // The shortest height the run takes in `count` columns, or the box's own height with `column-fill: auto`
        float height = limit;
        if (!(height > 0f)) {
            float low = tallest, high = total;
            for (int i = 0; i < 24 && high - low > 0.5f; i++) {
                float middle = (low + high) / 2f;
                if (columnsAt(run, middle) <= count) high = middle;
                else low = middle;
            }
            height = high;
        }
        int at = 0;
        float down = 0f, lowest = 0f;
        for (Box child : run) {
            float outer = child.margin.top + child.height + child.margin.bottom;
            ColumnBreak before = child.node.computedStyle().get(StylePropertyRegistry.BREAK_BEFORE);
            if (down > 0f && (down + outer > height + 0.5f || before.forces())) {
                at++;
                down = 0f;
            }
            move(child, left + at * (column + gap) + child.margin.left, top + down + child.margin.top);
            down += outer;
            lowest = Math.max(lowest, down);
            if (child.node.computedStyle().get(StylePropertyRegistry.BREAK_AFTER).forces()) {
                at++;
                down = 0f;
            }
        }
        for (int i = 1; i <= Math.min(at, count - 1); i++) {
            rules.add(new float[] {left + i * (column + gap) - gap / 2f, top, top + lowest});
        }
        return top + lowest;
    }

    private static int columnsAt(List<Box> run, float height) {
        int columns = 1;
        float down = 0f;
        for (Box child : run) {
            float outer = child.margin.top + child.height + child.margin.bottom;
            if (down > 0f && (down + outer > height + 0.5f
                    || child.node.computedStyle().get(StylePropertyRegistry.BREAK_BEFORE).forces())) {
                columns++;
                down = 0f;
            }
            down += outer;
            if (child.node.computedStyle().get(StylePropertyRegistry.BREAK_AFTER).forces()) {
                columns++;
                down = 0f;
            }
        }
        return columns;
    }

    private static void move(Box child, float x, float y) {
        if (x != child.x || y != child.y) {
            child.x = x;
            child.y = y;
            child.tree().transformsChanged(child);
        }
    }
}
