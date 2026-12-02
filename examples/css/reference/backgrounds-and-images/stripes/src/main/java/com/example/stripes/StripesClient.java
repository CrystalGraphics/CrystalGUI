package com.example.stripes;

import com.crystalgraphics.lifecycle.CgLifecycleListener;
import com.crystalgui.render.image.CgUiPainter;

/** Registers the stripes that {@code paint(mymod:stripes)} draws. Only on players' games. */
public final class StripesClient implements CgLifecycleListener {

    @Override
    public void onPreInit() {
        CgUiPainter.register("mymod:stripes", (canvas, width, height, colour) -> {
            for (float x = 0; x < width; x += 8) {
                canvas.box(x, 0, Math.min(4, width - x), height).fill(colour).draw();
            }
        });
    }
}
