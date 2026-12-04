package com.crystalgui.widget.overlay;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.ui.service.AnchoredPlacement.Side;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * A tooltip's arrow, {@code tooltip::part(arrow)}: a point out of the tooltip's edge toward its anchor, in the
 * tooltip's own background and border, the border running unbroken round it.
 *
 * <p>The sheet gives its size: {@code width} along the tooltip's edge, {@code height} out from it, and
 * {@code border-radius} rounding the tip and the two joins. A flat background colour only.</p>
 *
 * <p>Positioning is a port of Floating UI's {@code arrow} middleware (MIT, {@code packages/core/src/middleware/arrow.ts});
 * drawing the border as a stroke under the same path is its {@code FloatingArrow}'s.</p>
 */
final class TooltipArrow extends UIElement {

    private Side side = Side.BOTTOM;

    // What the paths were built from
    private Side builtSide;
    private float builtWidth, builtHeight, builtRadius, builtBorder;
    private CgVectorPath body, rim;
    private CgStroke stroke;

    private int fill, line;
    private float border, reach;

    TooltipArrow() {
        setHitTest(false);
        StyleGroup.defaultPipeline(getStyle().getLayoutGroup(), l -> l.positionType(TaffyPosition.ABSOLUTE));
    }

    /** How far the sheet makes it stick out, in the tooltip's own pixels; zero before its first layout. */
    float protrusion() {
        Box box = box();
        return box == null ? 0f : box.height();
    }

    /**
     * Where the middle of the arrow goes along a floating box's edge: opposite the middle of the anchor, kept
     * {@code padding} off both ends. Floating UI's {@code arrow}.
     *
     * @param anchorStart  the anchor's start along the edge, in the floating box's own coordinates
     * @param arrowLength  the arrow's footprint along the edge
     * @param padding      what to stay off each end by, usually the corner radius; shrunk where the edge is too short
     */
    static float middle(float anchorStart, float anchorLength, float floatingLength, float arrowLength, float padding) {
        float least = Math.min(padding, floatingLength / 2f - arrowLength / 2f - 1f);
        float centred = anchorStart + anchorLength / 2f - arrowLength / 2f;
        float most = floatingLength - arrowLength - least;
        return Math.max(least, Math.min(centred, most)) + arrowLength / 2f;
    }

    /** Puts the arrow on the edge of {@code host} that faces {@code placed}'s anchor. */
    void point(UIElement host, AnchoredPlacement.Placed placed) {
        Box tip = host.box(), own = box();
        if (tip == null || own == null) return;
        side = placed.side();
        float width = own.width(), height = own.height();
        float radius = radius(this, width);
        float footprint = width + 2f * radius;
        float corner = radius(host, tip.width());
        AnchoredPlacement.Rect anchor = placed.anchorInPopup();

        float x, y;
        if (side.isVertical()) {
            x = middle(anchor.x(), anchor.width(), tip.width(), footprint, corner);
            y = side == Side.BOTTOM ? 0f : tip.height();
        } else {
            x = side == Side.RIGHT ? 0f : tip.width();
            y = middle(anchor.y(), anchor.height(), tip.height(), footprint, corner);
        }
        var edges = tip.border();
        // CENTRED ON THE EDGE it comes out of, so the path is the same arithmetic on every side
        float left = x - width / 2f - edges.left, top = y - height / 2f - edges.top;
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(), l -> l.left(left).top(top));

        var style = host.getStyle().computed();
        int newFill = style.get(StylePropertyRegistry.BACKGROUND_COLOR);
        float newBorder = switch (side) {
            case BOTTOM -> edges.top;
            case TOP -> edges.bottom;
            case RIGHT -> edges.left;
            case LEFT -> edges.right;
        };
        int newLine = style.argb(switch (side) {
            case BOTTOM -> StylePropertyRegistry.BORDER_TOP_COLOR;
            case TOP -> StylePropertyRegistry.BORDER_BOTTOM_COLOR;
            case RIGHT -> StylePropertyRegistry.BORDER_LEFT_COLOR;
            case LEFT -> StylePropertyRegistry.BORDER_RIGHT_COLOR;
        });
        float newReach = width / 2f + radius + height;
        if (newFill == fill && newLine == line && newBorder == border && newReach == reach && side == builtSide) return;
        fill = newFill;
        line = newLine;
        border = newBorder;
        reach = newReach;
        repaint();
    }

    private static float radius(UIElement of, float against) {
        return Math.max(0f, of.getStyle().computed().get(BorderRadiusProperties.TOP_LEFT_X).resolve(against));
    }

    @Override
    public InkOverflow inkOverflow() {
        return InkOverflow.uniform(reach);
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        if (box == null || box.width() <= 0f || box.height() <= 0f) return;
        build(box.width(), box.height(), Math.min(radius(this, box.width()), box.width() / 2f), border);
        CgCanvas canvas = ctx.canvas();
        if ((fill >>> 24) != 0) canvas.fill(body, fill);
        if (stroke != null && (line >>> 24) != 0) canvas.stroke(rim, stroke, line);
    }

    private void build(float width, float height, float radius, float thickness) {
        if (side == builtSide && width == builtWidth && height == builtHeight && radius == builtRadius
                && thickness == builtBorder) return;
        builtSide = side;
        builtWidth = width;
        builtHeight = height;
        builtRadius = radius;
        builtBorder = thickness;
        stroke = thickness > 0f ? CgStroke.of(thickness) : null;

        // In (along the edge, out from it): the border's middle runs along -thickness/2, so the stroke joins it exactly
        float base = -thickness / 2f, half = width / 2f, apex = height - thickness / 2f;
        float slant = (float) Math.hypot(half, apex - base);
        float trim = Math.min(radius, slant / 2f);
        float du = half / slant * trim, dv = (apex - base) / slant * trim;

        CgVectorPath.Builder open = CgVectorPath.builder(), closed = CgVectorPath.builder();
        for (CgVectorPath.Builder path : new CgVectorPath.Builder[] {open, closed}) {
            Pen pen = new Pen(path, side, width / 2f, height / 2f);
            pen.move(-half - radius, base);
            pen.quad(-half, base, -half + du, base + dv);
            pen.line(-du, apex - dv);
            pen.quad(0f, apex, du, apex - dv);
            pen.line(half - du, base + dv);
            pen.quad(half, base, half + radius, base);
        }
        // The fill reaches back over the whole of the border under it
        Pen pen = new Pen(closed, side, width / 2f, height / 2f);
        pen.line(half + radius, -thickness - 0.5f);
        pen.line(-half - radius, -thickness - 0.5f);
        closed.close();
        rim = open.build();
        body = closed.build();
    }

    /** Draws in the arrow's own axes onto a path in the box's. */
    private record Pen(CgVectorPath.Builder path, Side side, float cx, float cy) {

        // `out` points at the anchor: up out of a tooltip below it, left out of one to its right
        private float x(float along, float out) {
            return cx + switch (side) {
                case BOTTOM, TOP -> along;
                case RIGHT -> -out;
                case LEFT -> out;
            };
        }

        private float y(float along, float out) {
            return cy + switch (side) {
                case BOTTOM -> -out;
                case TOP -> out;
                case RIGHT, LEFT -> along;
            };
        }

        void move(float along, float out) {
            path.moveTo(x(along, out), y(along, out));
        }

        void line(float along, float out) {
            path.lineTo(x(along, out), y(along, out));
        }

        void quad(float viaAlong, float viaOut, float along, float out) {
            path.quadTo(x(viaAlong, viaOut), y(viaAlong, viaOut), x(along, out), y(along, out));
        }
    }
}
