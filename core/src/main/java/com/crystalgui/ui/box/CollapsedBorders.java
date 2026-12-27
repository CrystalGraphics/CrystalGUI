package com.crystalgui.ui.box;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.BorderStyle;
import dev.vfyjxf.taffy.geometry.TaffyRect;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.TableStyle;

/**
 * The lines of a {@code border-collapse: collapse} table on the web's layout: one between two cells, on the line of the
 * grid, where each cell's layout holds half. A cell draws the four round it, and the next draws the one they share
 * again in the same place, as its own background came over it. The table draws none of its own.
 *
 * <p>The widest wins, and of two as wide the cell's, then its row's, its row group's and the table's, as CSS has it. A
 * neighbour's that is wider is the neighbour's to draw.</p>
 */
final class CollapsedBorders {

    /** For each thread that paints: a transform read for every cell of every frame. */
    private static final ThreadLocal<float[]> AFFINE = ThreadLocal.withInitial(() -> new float[6]);

    private CollapsedBorders() {
    }

    /** Whether {@code box}'s border is this class's to draw, or to leave out. */
    static boolean of(Box box) {
        TableStyle table = box.bridge.style.table;
        return table != null && (table.part() == TableStyle.Part.CELL && box.bridge.style.collapsedBorder != null
                || table.part() == TableStyle.Part.TABLE && table.collapse());
    }

    static void paint(CgCanvas canvas, Box box) {
        TaffyRect<LengthPercentage> half = box.bridge.style.collapsedBorder;
        if (half == null) return;
        float zoom = box.zoom, width = box.width(), height = box.height();
        float left = half.left.getValue() / zoom, right = half.right.getValue() / zoom;
        float top = half.top.getValue() / zoom, bottom = half.bottom.getValue() / zoom;
        float[] t = canvas.transform(AFFINE.get());
        side(canvas, box, 0, t, -left, -top, width + left + right, 2 * top);
        side(canvas, box, 2, t, -left, height - bottom, width + left + right, 2 * bottom);
        side(canvas, box, 3, t, -left, -top, 2 * left, height + top + bottom);
        side(canvas, box, 1, t, width - right, -top, 2 * right, height + top + bottom);
    }

    private static void side(CgCanvas canvas, Box cell, int side, float[] t, float x, float y, float width, float height) {
        float thick = Math.min(width, height);
        if (thick <= 0f) return;
        Box from = winner(cell, side, thick * cell.zoom);
        if (from == null) return;
        ComputedStyle style = from.node.computedStyle();
        BorderStyle line = style.get(style(side));
        int colour = colour(style, side);
        if (t[1] == 0f && t[2] == 0f && t[0] > 0f && t[3] > 0f) {
            float x0 = Math.round(x * t[0] + t[4]), y0 = Math.round(y * t[3] + t[5]);
            float x1 = Math.max(x0 + 1f, Math.round((x + width) * t[0] + t[4]));
            float y1 = Math.max(y0 + 1f, Math.round((y + height) * t[3] + t[5]));
            x = (x0 - t[4]) / t[0];
            y = (y0 - t[5]) / t[3];
            width = (x1 - x0) / t[0];
            height = (y1 - y0) / t[3];
        }
        if (!BorderLines.stroked(line)) {
            canvas.fill(x, y, width, height, colour);
            return;
        }
        boolean across = side == 0 || side == 2;
        CgVectorPath path = across ? CgVectorPath.builder().moveTo(x, y + height / 2f).lineTo(x + width, y + height / 2f).build()
                : CgVectorPath.builder().moveTo(x + width / 2f, y).lineTo(x + width / 2f, y + height).build();
        canvas.stroke(path, BorderLines.dashes(line, across ? height : width, across ? width : height, false), colour);
    }

    /** Whose side is drawn: null where a neighbour's is wider. */
    private static Box winner(Box cell, int side, float thick) {
        for (Box at = cell; at != null; at = at.host()) {
            TableStyle table = at.bridge.style.table;
            if (table == null) return null;
            if (at.node.computedStyle().get(style(side)).draws() && wide(at, side) >= thick - 0.01f) return at;
            if (table.part() == TableStyle.Part.TABLE) return null;
        }
        return null;
    }

    private static float wide(Box box, int side) {
        TaffyRect<LengthPercentage> border = box.bridge.style.border;
        return (side == 0 ? border.top : side == 1 ? border.right : side == 2 ? border.bottom : border.left).getValue();
    }

    private static StyleProperty<BorderStyle> style(int side) {
        return switch (side) {
            case 0 -> StylePropertyRegistry.BORDER_TOP_STYLE;
            case 1 -> StylePropertyRegistry.BORDER_RIGHT_STYLE;
            case 2 -> StylePropertyRegistry.BORDER_BOTTOM_STYLE;
            default -> StylePropertyRegistry.BORDER_LEFT_STYLE;
        };
    }

    private static int colour(ComputedStyle style, int side) {
        int current = style.get(StylePropertyRegistry.COLOR);
        return switch (side) {
            case 0 -> style.get(StylePropertyRegistry.BORDER_TOP_COLOR).resolve(current);
            case 1 -> style.get(StylePropertyRegistry.BORDER_RIGHT_COLOR).resolve(current);
            case 2 -> style.get(StylePropertyRegistry.BORDER_BOTTOM_COLOR).resolve(current);
            default -> style.get(StylePropertyRegistry.BORDER_LEFT_COLOR).resolve(current);
        };
    }
}
