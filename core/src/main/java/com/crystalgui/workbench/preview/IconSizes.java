package com.crystalgui.workbench.preview;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/** An icon at the sizes a UI draws it, in the corner of its preview: 16, 24 and 36 px, in the theme's text colour. */
final class IconSizes extends UIElement {

    private static final float[] SIZES = {16f, 24f, 36f};
    private static final float PAD = 10f, GAP = 14f, WIDTH = PAD * 2 + 16f + 24f + 36f + GAP * 2, HEIGHT = 36f + PAD * 2;
    /** A drawing wider or taller than this is a picture, not an icon. */
    private static final float ICON_LIMIT = 64f;

    @Nullable
    private CgBrush brush;

    IconSizes() {
        addClass("picture-icon-sizes");
        layout(l -> l.width(WIDTH).height(HEIGHT));
        setDisplayed(false);
    }

    /** Shows {@code drawing} where it is small enough to be an icon; the canvas owns and releases it. */
    void show(@Nullable SvgPicture drawing) {
        boolean icon = drawing != null && drawing.width() <= ICON_LIMIT && drawing.height() <= ICON_LIMIT;
        brush = icon ? CgBrush.svg(drawing) : null;
        setDisplayed(icon);
        repaint();
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        if (brush == null) return;
        CgCanvas out = ctx.canvas();
        long loading = out.incompleteDraws();
        CgBrush drawn = brush.color(computedStyle().get(StylePropertyRegistry.COLOR));
        float x = PAD;
        for (float size : SIZES) {
            out.image(drawn, x, PAD + (SIZES[SIZES.length - 1] - size) * 0.5f, size, size);
            x += size + GAP;
        }
        if (out.incompleteDraws() != loading) repaint();
    }
}
