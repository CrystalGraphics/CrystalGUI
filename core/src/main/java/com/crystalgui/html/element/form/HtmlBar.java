package com.crystalgui.html.element.form;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.ui.box.Box;

import javax.annotation.Nullable;

/** A {@code <progress>} or a {@code <meter>}: how much of something there is. */
public final class HtmlBar extends HtmlElement {

    private static final int DONE = 0xFF0075FF, EMPTY = 0xFFEFEFEF, EDGE = 0x80767676, METER_EDGE = 0xFFCBCBCB;
    private static final int GOOD = 0xFF107C10, FAIR = 0xFFFFB900, POOR = 0xFFD83B01;

    public HtmlBar(HtmlNode node) {
        super(node);
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        super.paintContent(ctx, box);
        if (computedStyle().get(WebCompat.APPEARANCE).equals("none")) return;
        if (html().tag().equals("meter")) {
            float least = number(attribute("min"), 0f), most = Math.max(least, number(attribute("max"), 1f));
            float value = clamp(number(attribute("value"), 0f), least, most);
            track(ctx.canvas(), 0f, (box.height() - 8f) / 2f, box.width(), 0f, most > least ? (value - least) / (most - least) : 0f,
                    colour(value, least, most), METER_EDGE);
            return;
        }
        // With no value there is no knowing how much is done: a piece of it says that something is
        String said = attribute("value");
        float most = number(attribute("max"), 1f), done = said == null ? 0f : clamp(number(attribute("value"), 0f) / (most > 0f ? most : 1f), 0f, 1f);
        track(ctx.canvas(), 0f, (box.height() - 8f) / 2f, box.width(), said == null ? 0.1f : 0f, said == null ? 0.3f : done, DONE, EDGE);
    }

    /** How good a value is: in the same part of the range as the best, beside it, or two away. */
    private int colour(float value, float least, float most) {
        float low = clamp(number(attribute("low"), least), least, most), high = clamp(number(attribute("high"), most), low, most);
        float best = clamp(number(attribute("optimum"), (least + most) / 2f), least, most);
        int at = value < low ? 0 : value > high ? 2 : 1, wanted = best < low ? 0 : best > high ? 2 : 1;
        int away = Math.abs(at - wanted);
        return away == 0 ? GOOD : away == 1 ? FAIR : POOR;
    }

    /** A bar 8 pixels high, filled from one part of its length to another, as Chrome draws every kind of one. */
    static void track(CgCanvas canvas, float x, float y, float width, float from, float to, int colour, int edge) {
        round(canvas, x, y, width, 8f, 4f, EMPTY);
        if (to > from) {
            canvas.save().clip(x + width * from, y, width * (to - from), 8f);
            round(canvas, x, y, width, 8f, 4f, colour);
            canvas.restore();
        }
        canvas.box(x, y, width, 8f).radius(4f).border(1f, edge).draw();
    }

    static void round(CgCanvas canvas, float x, float y, float width, float height, float radius, int colour) {
        canvas.box(x, y, width, height).radius(radius).fill(colour).draw();
    }

    static float number(@Nullable String said, float otherwise) {
        if (said == null) return otherwise;
        try {
            float read = Float.parseFloat(said.trim());
            return Float.isNaN(read) || Float.isInfinite(read) ? otherwise : read;
        } catch (NumberFormatException no) {
            return otherwise;
        }
    }

    static float clamp(float value, float least, float most) {
        return Math.max(least, Math.min(most, value));
    }

    @Override
    public void attributesChanged() {
        repaint();
    }
}
