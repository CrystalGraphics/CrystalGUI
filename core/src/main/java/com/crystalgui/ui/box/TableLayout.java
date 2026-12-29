package com.crystalgui.ui.box;

import dev.vfyjxf.taffy.style.TableStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.WebkitAxisProperties;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.table.BorderCollapse;
import com.crystalgui.style.property.visual.table.BorderSpacing;
import com.crystalgui.style.property.visual.table.CaptionSide;
import com.crystalgui.style.property.visual.table.EmptyCells;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.visual.table.TableSizing;
import com.crystalgui.style.property.visual.text.VerticalAlign;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.tree.TaffyTree;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CSS tables over the flex layout: a table is a column of rows and a row a row of cells; this pass gives every cell of
 * a column one width.
 *
 * <p>Cells are first laid at their content's width ({@link #unpin}, before layout, for a table something changed in),
 * then each column takes its widest and the caller lays out again. No cell spans two columns or rows, and a row
 * outside a table gets no anonymous one.</p>
 */
final class TableLayout {

    private final Set<Box> tables = new LinkedHashSet<>();
    /** Cells of taffy's tables with {@code empty-cells: hide}, hidden while they hold nothing. */
    private final Set<Box> hiding = new LinkedHashSet<>();

    static TableDisplay roleOf(Box box) {
        return box.node.computedStyle().get(StylePropertyRegistry.TABLE_DISPLAY);
    }

    /** What a table part's style asks of the flex layout, written over what was just applied. */
    void styled(Box box, ComputedStyle style) {
        TableDisplay role = style.get(StylePropertyRegistry.TABLE_DISPLAY);
        // The web layout's tables are taffy's
        if (box.bridge.style.webLayout) {
            tables.remove(box);
            if (role == TableDisplay.CELL && style.get(StylePropertyRegistry.EMPTY_CELLS) == EmptyCells.HIDE
                    && style.get(StylePropertyRegistry.BORDER_COLLAPSE) != BorderCollapse.COLLAPSE) {
                hiding.add(box);
            } else if (hiding.remove(box)) {
                hide(box, false);
            }
            return;
        }
        if (role == TableDisplay.CELL) align(box);
        // Whatever its other rules say, a table and its row groups stack their rows
        if (role == TableDisplay.TABLE || role == TableDisplay.INLINE_TABLE || role == TableDisplay.ROW_GROUP
                || role == TableDisplay.HEADER_GROUP || role == TableDisplay.FOOTER_GROUP) {
            box.bridge.setFlexDirection(FlexDirection.COLUMN);
        }
        if (role == TableDisplay.TABLE || role == TableDisplay.INLINE_TABLE) {
            tables.add(box);
            return;
        }
        tables.remove(box);
        if (role == TableDisplay.ROW) {
            // Whatever its other rules say, a table row's cells stand side by side at its height
            box.bridge.setFlexDirection(FlexDirection.ROW);
            box.bridge.setAlignItems(AlignItems.STRETCH);
            for (Box cell : cells(box)) align(cell);
        }
    }

    /** What taffy's table computer reads of a part, or null for a box that is none. */
    static TableStyle web(ComputedStyle style, TableDisplay role) {
        TableStyle.Part part = switch (role) {
            case TABLE, INLINE_TABLE -> TableStyle.Part.TABLE;
            case HEADER_GROUP -> TableStyle.Part.HEADER_GROUP;
            case ROW_GROUP -> TableStyle.Part.ROW_GROUP;
            case FOOTER_GROUP -> TableStyle.Part.FOOTER_GROUP;
            case ROW -> TableStyle.Part.ROW;
            case CELL -> TableStyle.Part.CELL;
            case CAPTION -> TableStyle.Part.CAPTION;
            case COLUMN -> TableStyle.Part.COLUMN;
            default -> null;
        };
        if (part == null) return null;
        float zoom = style.effectiveZoom(), font = style.get(StylePropertyRegistry.FONT_SIZE) * zoom;
        return new TableStyle(part, style.get(StylePropertyRegistry.TABLE_LAYOUT) == TableSizing.FIXED,
                style.get(StylePropertyRegistry.BORDER_COLLAPSE) == BorderCollapse.COLLAPSE,
                spacing(style, true, font, zoom), spacing(style, false, font, zoom),
                style.get(StylePropertyRegistry.CAPTION_SIDE) == CaptionSide.BOTTOM,
                style.get(StylePropertyRegistry.VISIBILITY) == Visibility.COLLAPSE,
                VerticalAlign.BASELINE.equals(style.get(StylePropertyRegistry.VERTICAL_ALIGN)));
    }

    /** {@code border-spacing} on one axis, which the old one-axis name replaces. */
    private static float spacing(ComputedStyle style, boolean across, float font, float zoom) {
        StyleProperty<CssLength> own = across ? WebkitAxisProperties.WEBKIT_BORDER_HORIZONTAL_SPACING
                : WebkitAxisProperties.WEBKIT_BORDER_VERTICAL_SPACING;
        BorderSpacing both = style.get(StylePropertyRegistry.BORDER_SPACING);
        return px(style.isSet(own) ? style.get(own) : across ? both.x() : both.y(), font, zoom);
    }

    /** {@code vertical-align} on a cell, or on its row: where what the cell holds sits in the row's height. */
    private static void align(Box cell) {
        ComputedStyle style = cell.node.computedStyle();
        VerticalAlign align = style.get(StylePropertyRegistry.VERTICAL_ALIGN);
        Box row = cell.host();
        if (align.equals(VerticalAlign.BASELINE) && row != null) {
            align = row.node.computedStyle().get(StylePropertyRegistry.VERTICAL_ALIGN);
        }
        String keyword = align.keyword();
        if (keyword == null || !keyword.equals("middle") && !keyword.equals("bottom") && !keyword.equals("top")) return;
        FlexDirection direction = style.get(LayoutProperties.FLEX_DIRECTION);
        if (style.isSet(LayoutProperties.FLEX_DIRECTION)
                && (direction == FlexDirection.ROW || direction == FlexDirection.ROW_REVERSE)) {
            cell.bridge.setAlignItems(keyword.equals("middle") ? AlignItems.CENTER
                    : keyword.equals("bottom") ? AlignItems.FLEX_END : AlignItems.FLEX_START);
        } else {
            cell.bridge.setJustifyContent(keyword.equals("middle") ? AlignContent.CENTER
                    : keyword.equals("bottom") ? AlignContent.FLEX_END : AlignContent.FLEX_START);
        }
    }

    boolean isEmpty() {
        return tables.isEmpty() && hiding.isEmpty();
    }

    void removed(Box box) {
        tables.remove(box);
        hiding.remove(box);
    }

    private static void hide(Box cell, boolean hidden) {
        if (cell.layoutHidden == hidden) return;
        cell.layoutHidden = hidden;
        cell.tree().transformsChanged(cell);
    }

    /** Before layout: a table something changed in measures its cells again. */
    void unpin(TaffyTree taffy) {
        for (Box table : tables) {
            if (!taffy.isDirty(table.taffyId)) continue;
            for (Box row : rows(table)) {
                for (Box cell : cells(row)) {
                    ComputedStyle style = cell.node.computedStyle();
                    cell.bridge.setWidth(style.isSet(LayoutProperties.WIDTH)
                            ? ZoomedLengths.of(style.get(LayoutProperties.WIDTH), cell.zoom) : TaffyDimension.auto());
                    taffy.markDirty(cell.taffyId);
                }
            }
        }
    }

    /** After layout. True where another pass is needed. */
    boolean apply(TaffyTree taffy) {
        boolean again = false;
        for (Box table : tables) again |= apply(taffy, table);
        for (Box cell : hiding) hide(cell, cell.hosted.isEmpty());
        return again;
    }

    private boolean apply(TaffyTree taffy, Box table) {
        ComputedStyle style = table.node.computedStyle();
        List<Box> rows = rows(table);
        boolean collapse = style.get(StylePropertyRegistry.BORDER_COLLAPSE) == BorderCollapse.COLLAPSE;
        float font = style.get(StylePropertyRegistry.FONT_SIZE) * table.zoom();
        float sx = collapse ? 0f : spacing(style, true, font, table.zoom());
        float sy = collapse ? 0f : spacing(style, false, font, table.zoom());

        int columns = 0;
        for (Box row : rows) columns = Math.max(columns, cells(row).size());
        float[] widths = new float[columns];
        float inner = table.width - table.border.left - table.border.right - table.padding.left - table.padding.right;
        boolean sized = !style.get(LayoutProperties.WIDTH).isAuto();
        float available = inner;
        Box host = table.host();
        if (!sized && host != null) {
            available = host.width - host.border.left - host.border.right - host.padding.left - host.padding.right;
        }
        available -= sx * (columns + 1);

        if (sized && style.get(StylePropertyRegistry.TABLE_LAYOUT) == TableSizing.FIXED) {
            // The first row's own widths; the rest share what is left, whatever their content
            Arrays.fill(widths, Float.NaN);
            float taken = 0f;
            int open = columns;
            List<Box> first = rows.isEmpty() ? List.of() : cells(rows.get(0));
            for (int i = 0; i < first.size(); i++) {
                if (!first.get(i).node.computedStyle().isSet(LayoutProperties.WIDTH)) continue;
                widths[i] = first.get(i).width;
                taken += widths[i];
                open--;
            }
            for (int i = 0; i < columns; i++) {
                if (Float.isNaN(widths[i])) widths[i] = Math.max(0f, (available - taken) / Math.max(1, open));
            }
        } else {
            float sum = 0f;
            for (Box row : rows) {
                List<Box> cells = cells(row);
                for (int i = 0; i < cells.size(); i++) widths[i] = Math.max(widths[i], cells.get(i).width);
            }
            for (float width : widths) sum += width;
            // A table with its own width shares it out by what each column wanted; one without never overflows
            if (sum > 0f && available > 0f && (sized || sum > available)) {
                for (int i = 0; i < columns; i++) widths[i] *= available / sum;
            }
        }

        boolean again = false;
        // As wide as its columns, not as wide as what holds it: written, as a block's auto width fills its parent
        if (!sized && columns > 0) {
            float width = table.width - inner + sx * (columns + 1);
            for (float column : widths) width += column;
            if (differs(table.width, width)) {
                table.bridge.setWidth(TaffyDimension.length(width));
                taffy.markDirty(table.taffyId);
                again = true;
            }
        }
        for (int r = 0; r < rows.size(); r++) {
            Box row = rows.get(r);
            List<Box> cells = cells(row);
            float top = collapse ? r == 0 || cells.isEmpty() ? 0f : -cells.get(0).border.top : sy;
            float bottom = r == rows.size() - 1 ? sy : 0f;
            if (differs(row.margin.top, top) || differs(row.margin.bottom, bottom)) {
                row.bridge.setMarginTop(LengthPercentageAuto.length(top));
                row.bridge.setMarginBottom(LengthPercentageAuto.length(bottom));
                taffy.markDirty(row.taffyId);
                again = true;
            }
            for (int i = 0; i < cells.size(); i++) {
                Box cell = cells.get(i);
                float left = collapse ? i == 0 ? 0f : -cell.border.left : sx;
                float right = i == cells.size() - 1 ? sx : 0f;
                if (differs(cell.width, widths[i]) || differs(cell.margin.left, left) || differs(cell.margin.right, right)) {
                    cell.bridge.setWidth(TaffyDimension.length(widths[i]));
                    cell.bridge.setMarginLeft(LengthPercentageAuto.length(left));
                    cell.bridge.setMarginRight(LengthPercentageAuto.length(right));
                    taffy.markDirty(cell.taffyId);
                    again = true;
                }
                boolean empty = !collapse && cell.hosted.isEmpty()
                        && cell.node.computedStyle().get(StylePropertyRegistry.EMPTY_CELLS) == EmptyCells.HIDE;
                hide(cell, empty);
            }
        }
        if (!again) order(table);
        return again;
    }

    /** Captions to their side, header groups first and footer groups last, whatever order they were added in. */
    private static void order(Box table) {
        List<Box> in = new ArrayList<>();
        float top = Float.MAX_VALUE;
        boolean moved = false;
        int last = 0;
        for (Box child : table.hosted) {
            if (child.hostOverride != null || roleOf(child) == TableDisplay.COLUMN) continue;
            in.add(child);
            top = Math.min(top, child.y - child.margin.top);
            moved |= rank(child) < last;
            last = rank(child);
        }
        if (!moved) return;
        in.sort((a, b) -> Integer.compare(rank(a), rank(b)));
        float y = top;
        for (Box child : in) {
            float at = y + child.margin.top;
            if (child.y != at) {
                child.y = at;
                child.tree().transformsChanged(child);
            }
            y = at + child.height + child.margin.bottom;
        }
    }

    private static int rank(Box box) {
        return switch (roleOf(box)) {
            case CAPTION -> box.node.computedStyle().get(StylePropertyRegistry.CAPTION_SIDE) == CaptionSide.BOTTOM ? 4 : 0;
            case HEADER_GROUP -> 1;
            case FOOTER_GROUP -> 3;
            default -> 2;
        };
    }

    /** The table's rows as they are shown: its header groups', then the rest, then its footer groups'. */
    private static List<Box> rows(Box table) {
        List<Box> head = new ArrayList<>(), body = new ArrayList<>(), foot = new ArrayList<>();
        for (Box child : table.hosted) {
            switch (roleOf(child)) {
                case ROW -> body.add(child);
                case HEADER_GROUP -> addRows(head, child);
                case ROW_GROUP -> addRows(body, child);
                case FOOTER_GROUP -> addRows(foot, child);
                default -> {
                }
            }
        }
        head.addAll(body);
        head.addAll(foot);
        return head;
    }

    private static void addRows(List<Box> out, Box group) {
        for (Box child : group.hosted) {
            if (roleOf(child) == TableDisplay.ROW) out.add(child);
        }
    }

    private static List<Box> cells(Box row) {
        List<Box> out = new ArrayList<>(row.hosted.size());
        for (Box child : row.hosted) {
            if (roleOf(child) == TableDisplay.CELL) out.add(child);
        }
        return out;
    }

    private static boolean differs(float a, float b) {
        return Math.abs(a - b) > 0.01f;
    }

    private static float px(CssLength length, float font, float zoom) {
        return length.unit() == CssLength.Unit.EM ? length.value() * font : length.value() * zoom;
    }

    /** How much of a table's box its captions take, at the top or the {@code bottom}, in device pixels: its border goes round the rest. */
    static float captions(Box box, boolean bottom) {
        TableStyle table = box.bridge.style.table;
        if (table == null || table.part() != TableStyle.Part.TABLE) return 0f;
        float taken = 0f;
        for (Box each : box.hosted) {
            TableStyle part = each.bridge.style.table;
            if (part == null || part.part() != TableStyle.Part.CAPTION || part.captionBottom() != bottom) continue;
            taken += each.height + each.margin.top + each.margin.bottom;
        }
        return taken;
    }
}
