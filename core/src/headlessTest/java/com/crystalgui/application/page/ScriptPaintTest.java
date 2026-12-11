package com.crystalgui.application.page;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import com.crystalgui.application.page.script.api.PaintWorklet;
import com.crystalgui.render.image.PaintInput;

/** A script's painter runs only when what it was drawn from changed; what it drew is replayed. */
public class ScriptPaintTest {

    private final AtomicInteger asked = new AtomicInteger();

    private ScriptPaint painter(PaintWorklet worklet) {
        // The runner is the script's budget: here it only runs the handler
        return new ScriptPaint("test", worklet, handler -> {
            asked.incrementAndGet();
            handler.run(null);
        });
    }

    private static void paint(ScriptPaint p, float w, float h, String... arguments) {
        // No shape is drawn here, so the canvas is never touched
        p.paint(null, w, h, 0xFFFFFFFF, new PaintInput(List.of(arguments), null));
    }

    @Test
    public void theScriptRunsOnlyWhenTheSizeOrAnArgumentChanged() {
        ScriptPaint p = painter((c, properties, args) -> { });
        paint(p, 10, 10, "4px");
        paint(p, 10, 10, "4px");
        paint(p, 10, 10, "4px");
        assertEquals("three paints of one drawing", 1, p.ran());
        paint(p, 20, 10, "4px");
        assertEquals("a new size", 2, p.ran());
        paint(p, 20, 10, "8px");
        assertEquals("a new argument", 3, p.ran());
        paint(p, 10, 10, "4px");
        assertEquals("an old drawing is still kept", 3, p.ran());
        assertEquals(3, asked.get());
    }

    @Test
    public void aDrawingOverTheCapDrawsNothingAndIsKept() {
        ScriptPaint p = painter((c, properties, args) -> {
            for (int i = 0; i < 5000; i++) c.rect(i, 0, 1, 1, 0xFFFFFFFF);
        });
        // Over the cap: the script's own handler sees the refusal, the painter draws nothing, and the canvas stays unused
        try {
            paint(p, 10, 10);
        } catch (IllegalArgumentException refused) {
            // a runner that lets the script's error out, as the budget's does not: the same drawing is not retried
        }
        assertEquals(1, p.ran());
    }

    @Test
    public void textIsRefused() {
        ScriptPaint p = painter((c, properties, args) -> c.text(0, 0, "no", 0xFFFFFFFF));
        try {
            paint(p, 10, 10);
        } catch (IllegalArgumentException refused) {
            assertEquals("a paint worklet draws shapes, not text", refused.getMessage());
            return;
        }
        throw new AssertionError("text in a paint worklet must be refused");
    }
}
