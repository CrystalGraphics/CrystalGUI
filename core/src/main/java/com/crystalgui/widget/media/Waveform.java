package com.crystalgui.widget.media;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.media.CgWaveform;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/** The loudness of a sound along its length: a bar for each column, the played ones in another colour. */
final class Waveform extends UIElement {

    /** A bar and the gap after it, in the element's units. */
    private static final float COLUMN = 3f, BAR = 2f;

    @Nullable
    private CgWaveform peaks;
    private float played;

    Waveform() {
        addClass("media-waveform");
    }

    void show(@Nullable CgWaveform next) {
        peaks = next;
        repaint();
    }

    /** How far through it is, from 0 to 1: repainted when that reaches another column. */
    void played(float fraction) {
        Box box = box();
        float width = box == null ? 0f : box.width();
        if ((int) (fraction * width / COLUMN) != (int) (played * width / COLUMN)) repaint();
        played = fraction;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        float width = box.width(), height = box.height();
        if (width <= 0f || height <= 0f) return;
        CgCanvas out = ctx.canvas();
        // The sheet's: `color` for what is to come, and the top border's colour for what has played
        int ahead = computedStyle().get(StylePropertyRegistry.COLOR);
        int behind = computedStyle().argb(StylePropertyRegistry.BORDER_TOP_COLOR);
        int columns = Math.max(1, (int) (width / COLUMN)), buckets = peaks == null ? 0 : peaks.buckets();
        int filled = peaks == null ? 0 : peaks.filled();
        float middle = height / 2f;
        for (int i = 0; i < columns; i++) {
            float low = 0f, high = 0f;
            int from = (int) ((long) i * buckets / columns);
            int to = Math.min(filled, Math.max(from + 1, (int) ((long) (i + 1) * buckets / columns)));
            for (int bucket = from; bucket < to; bucket++) {
                low = Math.min(low, peaks.min(bucket));
                high = Math.max(high, peaks.max(bucket));
            }
            float x = i * COLUMN;
            float top = middle - Math.max(0.5f, high * middle), bottom = middle + Math.max(0.5f, -low * middle);
            out.fill(x, top, BAR, bottom - top, x < played * width ? behind : ahead);
        }
    }
}
