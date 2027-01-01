package com.crystalgui.ui.box;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import dev.vfyjxf.taffy.style.TaffyPosition;

import com.crystalgraphics.api.canvas.CgCanvasLayer;
import com.crystalgraphics.platform.rhi.CgRHI;
import com.crystalgraphics.platform.rhi.nulldrv.CgNullRHI;
import com.crystalgraphics.render.draw.CgDrawChunk;
import com.crystalgraphics.render.draw.CgInstanceKind;
import com.crystalgraphics.render.graph.CgRasterPass;
import com.crystalgraphics.render.graph.CgRecording;
import com.crystalgraphics.render.ui.element.CgUiElements;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.CgUiRenderer;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** A childless box kept as a picture because its drawing opens a layer: the picture holds that drawing. */
public class KeptPictureTest extends UiDocumentTestBase {

    /** Draws through a layer of its own, as an SVG with a group's opacity does. */
    private static final class Layered extends UIElement {
        @Override
        public boolean paintsDynamically() {
            return false;
        }

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            try (CgCanvasLayer layer = ctx.canvas().layer(0f, 0f, 20f, 20f).opacity(0.5f)) {
                ctx.canvas().fill(0f, 0f, 20f, 20f, 0xFFFF0000);
            }
        }
    }

    @Test
    public void thePictureHoldsWhatTheBoxDraws() {
        CgNullRHI device = CgRHI.installed() ? null : new CgNullRHI(256, 256).withoutLog();
        if (device != null) CgRHI.install(device);
        CgUiRenderer.View view = CgUiRenderer.openView();
        try {
            Layered box = new Layered();
            layout(box, l -> l.positionType(TaffyPosition.ABSOLUTE)
                    .left(30).top(40).width(20).height(20));
            document.append(box);
            frame();
            CgUiPaintContext ctx = view.paintContext();
            List<String> kept = new ArrayList<>();
            // Painted once to learn that it opens a layer, and kept from then on
            for (int tries = 0; tries < 20 && kept.isEmpty(); tries++) {
                ctx.recordFrame(256, 256);
                document.paint(ctx);
                ctx.passes(r -> intoPictures(r, kept));
                ctx.seal();
            }
            assertFalse("nothing was drawn into a kept picture", kept.isEmpty());
            assertTrue(kept.toString(), kept.contains("30,40 20x20"));
        } finally {
            view.close();
            if (device != null) {
                device.close();
                CgRHI.install(null);
            }
        }
    }

    /** Each element recorded into a kept picture, as "x,y wxh". */
    private static void intoPictures(CgRecording r, List<String> out) {
        for (int p = 0; p < r.passCount(); p++) {
            if (!(r.pass(p) instanceof CgRasterPass raster) || !String.valueOf(raster.target()).contains("canvas_kept")) {
                continue;
            }
            for (CgDrawChunk chunk : raster.chunks()) {
                for (int d = 0; d < chunk.draws(); d++) {
                    if (chunk.kind(d) != CgInstanceKind.ELEMENT) continue;
                    float[] data = chunk.data(CgInstanceKind.ELEMENT);
                    for (int i = chunk.first(d), end = i + chunk.instances(d); i < end; i++) {
                        int o = i * CgUiElements.FLOATS + CgUiElements.RECT;
                        out.add(Math.round(data[o]) + "," + Math.round(data[o + 1]) + " "
                                + Math.round(data[o + 2] - data[o]) + "x" + Math.round(data[o + 3] - data[o + 1]));
                    }
                }
            }
        }
    }
}
