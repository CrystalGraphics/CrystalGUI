package com.crystalgui.application.page;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgui.application.page.script.api.Canvas;
import com.crystalgui.application.page.script.api.Painter;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * A {@code canvas} a page's script draws: on an event or a timer ({@code page.draw(id, painter)}), never per frame.
 * What the painter drew is kept as shapes, painted into the box's segment, and the segment replayed by the engine until
 * the next draw, so neither the script nor the shapes run between draws.
 *
 * <pre>{@code
 * { "kind": "canvas", "id": "chart", "style": { "width": "240px", "height": "80px" } }
 * page.draw('chart', function (c) { c.rect(0, 0, c.width(), c.height(), 0xFF1E1E24); });
 * }</pre>
 *
 * <ul>
 *   <li>A draw over {@link Canvas#MAX_ITEMS} shapes is refused, the previous drawing kept.</li>
 *   <li>Shapes are in the canvas's own pixels and clipped to it.</li>
 * </ul>
 */
public final class ScriptCanvas extends UIElement {

    public static final Name NAME = Name.of("canvas");

    /** One kept shape. */
    record Shape(int kind, float a, float b, float c, float d, float e, float f, int argb, @Nullable String text) {
    }

    static final int RECT = 0, ROUND = 1, LINE = 2, CIRCLE = 3, TEXT = 4;

    private List<Shape> shapes = List.of();
    /** Paints that drew the shapes: one a draw or a resize, the box's kept segment replayed between. */
    private long painted;

    public ScriptCanvas() {
        super(NAME);
    }

    /**
     * Runs {@code painter} through {@code run} (the script's budget) into a fresh set of shapes, kept if it finished
     * under the cap; else the previous ones stay.
     */
    void redraw(Painter painter, BiConsumer<Painter, Canvas> run) {
        Box box = box();
        Recorder recorder = new Recorder(box == null ? 0 : box.width(), box == null ? 0 : box.height());
        run.accept(painter, recorder);
        if (recorder.over) return;
        shapes = List.copyOf(recorder.shapes);
        repaint();
    }

    /** How many paints drew the shapes: what a measurement reads against the frames. */
    public long paintedCount() {
        return painted;
    }

    /** What it paints changes only through {@link #redraw}, which repaints: its box's segment is kept between draws. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    /** How many shapes the last draw kept. */
    public int shapeCount() {
        return shapes.size();
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        if (shapes.isEmpty()) return;
        painted++;
        ctx.canvas().save().clip(0, 0, box.width(), box.height());
        replay(ctx.canvas(), shapes, this::font);
        ctx.canvas().restore();
    }

    /** Draws {@code shapes}; {@code fonts} is asked for the text's font once, and only if a text shape is there. */
    static void replay(CgCanvas canvas, List<Shape> shapes, java.util.function.Supplier<CgFontFamily> fonts) {
        CgFontFamily font = null;
        for (Shape s : shapes) {
            switch (s.kind) {
                case RECT -> canvas.fill(s.a, s.b, s.c, s.d, s.argb);
                case ROUND -> canvas.box(s.a, s.b, s.c, s.d).radius(s.e).fill(s.argb).draw();
                case LINE -> canvas.spline().line(s.a, s.b, s.c, s.d).width(s.e).color(s.argb).draw();
                case CIRCLE -> canvas.box(s.a - s.c, s.b - s.c, 2 * s.c, 2 * s.c).radius(s.c).fill(s.argb).draw();
                case TEXT -> {
                    if (font == null) font = fonts.get();
                    if (font != null && s.text != null) {
                        canvas.textDraw().text(s.text).family(font).at(s.a, s.b).color(s.argb).submit();   // no CssTextStyle: a canvas draws its own look, as HTML's does
                    }
                }
                default -> {
                }
            }
        }
    }

    @Nullable
    private CgFontFamily font() {
        GeneralGroup general = getStyle().getGeneralGroup();
        try {
            return FontFamilyCache.resolve(general.fontFamily(), Math.round(general.fontSize()));
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    /** The {@link Canvas} a painter draws on: shapes counted against the cap. */
    static final class Recorder implements Canvas {
        final List<Shape> shapes = new ArrayList<>();
        final float width, height;
        boolean over;
        /** Whether text may be drawn: a canvas has its widget's font, a paint worklet has none. */
        boolean text = true;

        Recorder(float width, float height) {
            this.width = width;
            this.height = height;
        }

        private void add(Shape s) {
            if (shapes.size() >= MAX_ITEMS) {
                over = true;
                throw new IllegalArgumentException("a draw holds at most " + MAX_ITEMS + " shapes");
            }
            shapes.add(s);
        }

        @Override
        public double width() {
            return width;
        }

        @Override
        public double height() {
            return height;
        }

        @Override
        public void rect(double x, double y, double w, double h, int argb) {
            add(new Shape(RECT, (float) x, (float) y, (float) w, (float) h, 0, 0, argb, null));
        }

        @Override
        public void roundRect(double x, double y, double w, double h, double radius, int argb) {
            add(new Shape(ROUND, (float) x, (float) y, (float) w, (float) h, (float) radius, 0, argb, null));
        }

        @Override
        public void line(double x1, double y1, double x2, double y2, double thickness, int argb) {
            add(new Shape(LINE, (float) x1, (float) y1, (float) x2, (float) y2, (float) thickness, 0, argb, null));
        }

        @Override
        public void circle(double cx, double cy, double radius, int argb) {
            add(new Shape(CIRCLE, (float) cx, (float) cy, (float) radius, 0, 0, 0, argb, null));
        }

        @Override
        public void text(double x, double y, String text, int argb) {
            if (!this.text) throw new IllegalArgumentException("a paint worklet draws shapes, not text");
            if (text.length() > 256) throw new IllegalArgumentException("a text shape over 256 chars");
            add(new Shape(TEXT, (float) x, (float) y, 0, 0, 0, 0, argb, text));
        }
    }
}
