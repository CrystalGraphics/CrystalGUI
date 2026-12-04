package com.crystalgui.app.effectgallery;

import com.crystalgraphics.api.font.CgDefaultFont;
import com.crystalgraphics.text.render.CgTextDraw;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

/**
 * A word drawn from a {@link CgTextStyle} built in Java, no CSS involved: a demo style, a stencil material's step. In
 * its style's own face where it names one, else the default face, bold, at the style's size.
 */
final class JavaWord extends UIElement {

    private final CgTextStyle style;
    private final String text;
    /** Times it has painted: a word with a material paints every frame, one without only when its box changes. */
    volatile int paints;

    JavaWord(CgTextStyle style, String text) {
        this.style = style;
        this.text = text;
        addClass("eg-java-word");
    }

    /** Its picture is its style's, which never changes: kept like any label, and painted again only when it must. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        paints++;
        CgTextDraw draw = ctx.canvas().textDraw().style(style).text(text).at(0f, 0f).contained(false);
        if (style.font() == null) draw.font(CgDefaultFont.bold(Math.max(1, Math.round(style.px()))));
        // A glyph or material still loading: painted again once it has
        if (!draw.submit()) repaint();
    }

    @Override
    public InkOverflow inkOverflow() {
        return InkOverflow.uniform(style.reach());
    }
}
