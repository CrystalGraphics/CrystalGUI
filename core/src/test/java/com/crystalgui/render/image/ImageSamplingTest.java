package com.crystalgui.render.image;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.platform.rhi.CgRHI;
import com.crystalgraphics.platform.rhi.nulldrv.CgNullRHI;
import com.crystalgraphics.render.draw.CgDrawChunk;
import com.crystalgraphics.render.draw.CgInstanceKind;
import com.crystalgraphics.render.draw.CgMaterialBindings;
import com.crystalgraphics.render.graph.CgRasterPass;
import com.crystalgraphics.render.graph.CgRecording;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.CgUiRenderer;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code image-rendering} through the box painter: the filter each picture's draw records. */
public class ImageSamplingTest extends UiDocumentTestBase {

    /** 48 x 48. */
    private static final String RIM = "crystalgui:textures/gallery/rim.png";
    private static final String NEAREST = "NEAREST", LINEAR = "LINEAR", CRISP = "CRISP";

    /** Each picture draw's filter and element count for a {@code size} square box under {@code css}. */
    private List<String> sampled(int size, String css) {
        CgNullRHI device = CgRHI.installed() ? null : new CgNullRHI(256, 256).withoutLog();
        if (device != null) CgRHI.install(device);
        CgUiRenderer.View view = CgUiRenderer.openView();
        try {
            document.removeAll();
            document.styles().addStylesheet(StyleSheet.parse("#a" + size + " { " + css + " }"));
            document.append(at("a" + size, 0, 0, size, size));
            frame();
            CgUiPaintContext ctx = view.paintContext();
            List<String> out = new ArrayList<>();
            for (int tries = 0; tries < 200 && out.isEmpty(); tries++) {
                if (tries > 0) Thread.yield();
                ctx.recordFrame(256, 256);
                document.paint(ctx);
                ctx.passes(r -> read(r, out));
                ctx.seal();
            }
            return out;
        } finally {
            view.close();
            if (device != null) {
                device.close();
                CgRHI.install(null);
            }
        }
    }

    private static void read(CgRecording r, List<String> out) {
        for (int p = 0; p < r.passCount(); p++) {
            if (!(r.pass(p) instanceof CgRasterPass raster)) continue;
            for (CgDrawChunk chunk : raster.chunks()) {
                for (int d = 0; d < chunk.draws(); d++) {
                    if (chunk.kind(d) != CgInstanceKind.ELEMENT) continue;
                    CgMaterialBindings bound = chunk.binding(d);
                    for (int t = 0; bound != null && t < bound.textures(); t++) {
                        CgSampler s = bound.sampler(t);
                        if (s != null) out.add(switch (s.filter()) {
                            case NEAREST -> NEAREST;
                            case CRISP -> CRISP;
                            case BILINEAR, TRILINEAR -> LINEAR;
                        }
                                + (s.u() == CgSampler.Address.WRAP ? " wrap" : "") + " x" + chunk.instances(d));
                    }
                }
            }
        }
    }

    private static String picture(String rendering) {
        return "background-image: url(" + RIM + "); background-size: 100% 100%;" + (rendering.isEmpty() ? "" : " image-rendering: " + rendering + ";");
    }

    /** So a picture scaled past its file's size, by a transition or an animation, never switches filters. */
    @Test
    public void autoIsOneFilterAtEverySize() {
        assertEquals(List.of("CRISP x1"), sampled(48, picture("")));
        assertEquals(List.of("CRISP x1"), sampled(96, picture("")));
        assertEquals(List.of("CRISP x1"), sampled(30, picture("")));
    }

    @Test
    public void theOtherValuesDoNotDependOnTheSize() {
        assertEquals(List.of("LINEAR x1"), sampled(96, picture("smooth")));
        assertEquals(List.of("NEAREST x1"), sampled(30, picture("pixelated")));
        assertEquals(List.of("NEAREST x1"), sampled(30, picture("crisp-edges")));
    }

    /** At its own size, the initial, a 48px picture is drawn again across a 96px box. */
    @Test
    public void aBackgroundPictureTilesAtItsOwnSize() {
        String own = "background-image: url(" + RIM + ");";
        assertEquals(List.of("CRISP x4"), sampled(96, own));
        assertEquals(List.of("CRISP x1"), sampled(96, own + " background-repeat: no-repeat;"));
        assertEquals(List.of("CRISP x2"), sampled(96, own + " background-repeat: repeat-x;"));
    }

    @Test
    public void aPatternIsOneWrappingDraw() {
        assertEquals(List.of("CRISP wrap x1"), sampled(200, "background-image: pattern(url(" + RIM + "));"));
        assertEquals(List.of("CRISP wrap x1"), sampled(201, "background-image: pattern(url(" + RIM + "), 0.5, 30deg);"));
    }

    @Test
    public void aSlicedPicturesPiecesShareItsFilter() {
        String sliced = "background-image: sprite(\"" + RIM + "\", \"0 0 48 48\", \"16 16 16 16\"";
        assertEquals(List.of("CRISP x9"), sampled(40, sliced + ");"));
        // Corners that do not fit are squeezed, and the middle is gone
        assertEquals(List.of("CRISP x4"), sampled(20, sliced + ");"));
    }
}
