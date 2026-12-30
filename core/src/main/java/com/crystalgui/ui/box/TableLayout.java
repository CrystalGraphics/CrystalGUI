package com.crystalgui.ui.box;

import dev.vfyjxf.taffy.style.TableStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.WebkitAxisProperties;
import com.crystalgui.style.property.visual.table.BorderCollapse;
import com.crystalgui.style.property.visual.table.BorderSpacing;
import com.crystalgui.style.property.visual.table.CaptionSide;
import com.crystalgui.style.property.visual.table.EmptyCells;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.visual.table.TableSizing;
import com.crystalgui.style.property.visual.text.VerticalAlign;

import java.util.LinkedHashSet;
import java.util.Set;

/** What Taffy's table computer reads of a CSS table's parts, and {@code empty-cells: hide}. */
final class TableLayout {

    /** Cells with {@code empty-cells: hide}, hidden while they hold nothing. */
    private final Set<Box> hiding = new LinkedHashSet<>();

    static TableDisplay roleOf(Box box) {
        return box.node.computedStyle().get(StylePropertyRegistry.TABLE_DISPLAY);
    }

    void styled(Box box, ComputedStyle style) {
        if (style.get(StylePropertyRegistry.TABLE_DISPLAY) == TableDisplay.CELL
                && style.get(StylePropertyRegistry.EMPTY_CELLS) == EmptyCells.HIDE
                && style.get(StylePropertyRegistry.BORDER_COLLAPSE) != BorderCollapse.COLLAPSE) {
            hiding.add(box);
        } else if (hiding.remove(box)) {
            hide(box, false);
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

    boolean isEmpty() {
        return hiding.isEmpty();
    }

    void removed(Box box) {
        hiding.remove(box);
    }

    private static void hide(Box cell, boolean hidden) {
        if (cell.layoutHidden == hidden) return;
        cell.layoutHidden = hidden;
        cell.tree().transformsChanged(cell);
    }

    /** After layout. */
    void apply() {
        for (Box cell : hiding) hide(cell, cell.hosted.isEmpty());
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
