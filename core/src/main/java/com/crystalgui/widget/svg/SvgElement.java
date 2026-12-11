package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.geometry.FloatRect;

/**
 * {@code <svg>}: a picture of shapes, drawn in a coordinate system of its own and scaled into its box. It is an element
 * like any other (give it a size, a margin, a class), and what is inside it is {@link SvgNode}s styled by the cascade.
 *
 * <pre>{@code
 * SvgElement spinner = new SvgElement().viewBox(0, 0, 100, 100).addClass("spinner");
 * spinner.append(SvgShape.circle(50, 50, 40).addClass("track"));
 * parent.append(spinner);
 *
 * .spinner { width: 48px; height: 48px; }
 * .track   { fill-color: transparent; stroke-color: #8cf; stroke-width: 8px; stroke-dasharray: 60 190; }
 * }</pre>
 *
 * <ul>
 *   <li>Without a {@code width} and {@code height} it is as big as its {@code viewBox}, or 300 by 150.</li>
 *   <li>With one side set, the other follows the {@code viewBox}'s shape.</li>
 *   <li>{@code preserveAspectRatio} says where a {@code viewBox} of another shape sits ({@code xMidYMid meet}, the web's
 *       initial) and whether it is fitted inside or covers the box ({@code slice}).</li>
 *   <li>What spills past the box is cut, as the web does for an {@code svg} that is not the root of a page.</li>
 *   <li>With no {@code viewBox}, one unit is one pixel, from the box's top-left.</li>
 * </ul>
 */
public final class SvgElement extends UIElement implements Measurable {

    public static final Name NAME = Name.of("svg");

    private static final float DEFAULT_WIDTH = 300f, DEFAULT_HEIGHT = 150f;

    @Nullable
    private float[] viewBox;
    private String preserveAspectRatio = "xMidYMid meet";

    public SvgElement() {
        super(NAME);
    }

    /** {@code viewBox="x y w h"}: the part of the picture's coordinates shown in the box. Nothing for a zero size. */
    public SvgElement viewBox(float x, float y, float width, float height) {
        viewBox = width > 0f && height > 0f ? new float[] {x, y, width, height} : null;
        repaint();
        return this;
    }

    /** {@code preserveAspectRatio}: {@code none}, or an alignment and {@code meet} or {@code slice}. */
    public SvgElement preserveAspectRatio(String value) {
        preserveAspectRatio = value == null || value.isBlank() ? "xMidYMid meet" : value.trim();
        repaint();
        return this;
    }

    @Nullable
    float[] viewBox() {
        return viewBox;
    }

    String aspect() {
        return preserveAspectRatio;
    }

    @Override
    public Size measure(Constraints constraints) {
        float w = viewBox == null ? DEFAULT_WIDTH : viewBox[2], h = viewBox == null ? DEFAULT_HEIGHT : viewBox[3];
        if (constraints.hasKnownWidth() && !constraints.hasKnownHeight() && viewBox != null) {
            return new Size(constraints.knownWidth(), constraints.knownWidth() * h / w);
        }
        if (constraints.hasKnownHeight() && !constraints.hasKnownWidth() && viewBox != null) {
            return new Size(constraints.knownHeight() * w / h, constraints.knownHeight());
        }
        return new Size(w, h);
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        float width = box.contentBoxWidth(), height = box.contentBoxHeight();
        if (width <= 0f || height <= 0f) return;
        FloatRect border = box.border(), padding = box.padding();
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        try {
            canvas.clip(border.left + padding.left, border.top + padding.top, width, height);
            new SvgPainter(canvas, this).paint(border.left + padding.left, border.top + padding.top, width, height);
        } finally {
            canvas.restore();
        }
    }

    /** What the shapes of an {@code svg} that changes while its box does not tell it: the picture is kept per change. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }
}
