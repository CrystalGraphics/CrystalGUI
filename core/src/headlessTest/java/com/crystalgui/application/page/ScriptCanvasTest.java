package com.crystalgui.application.page;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.application.page.script.api.Canvas;

/** A script's drawing: kept as shapes, a draw over the cap refused with the one before it kept. */
public class ScriptCanvasTest {

    // runs a painter as a page's script would, its refusal the script's own error
    private static void draw(ScriptCanvas canvas, int shapes) {
        canvas.redraw(c -> {
            for (int i = 0; i < shapes; i++) c.rect(i, 0, 1, 1, 0xFFFFFFFF);
        }, (painter, c) -> {
            try {
                painter.paint(c);
            } catch (IllegalArgumentException refused) {
                // what a script's handler sees; the canvas keeps its previous drawing
            }
        });
    }

    @Test
    public void aDrawOverTheCapIsRefusedAndThePreviousOneKept() {
        ScriptCanvas canvas = new ScriptCanvas();
        draw(canvas, 10);
        assertEquals(10, canvas.shapeCount());
        draw(canvas, Canvas.MAX_ITEMS + 1);
        assertEquals("the previous drawing stays", 10, canvas.shapeCount());
        draw(canvas, Canvas.MAX_ITEMS);
        assertEquals("at the cap is a drawing", Canvas.MAX_ITEMS, canvas.shapeCount());
    }
}
