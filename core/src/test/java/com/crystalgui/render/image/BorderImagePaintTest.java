package com.crystalgui.render.image;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.platform.rhi.CgRHI;
import com.crystalgraphics.platform.rhi.nulldrv.CgNullRHI;
import com.crystalgraphics.render.draw.CgDrawChunk;
import com.crystalgraphics.render.draw.CgInstanceKind;
import com.crystalgraphics.render.graph.CgRasterPass;
import com.crystalgraphics.render.graph.CgRecording;
import com.crystalgraphics.render.ui.element.CgUiElements;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.CgUiRenderer;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code border-image} through the box painter: what a laid-out element records. */
public class BorderImagePaintTest extends UiDocumentTestBase {

    private static final String RIM = "crystalgui:textures/gallery/rim.png";

    /** Each element recorded for a 100 x 80 box under {@code css}, as "x,y wxh" in its node's units. */
    private List<String> painted(String css) {
        CgNullRHI device = CgRHI.installed() ? null : new CgNullRHI(256, 256).withoutLog();
        if (device != null) CgRHI.install(device);
        CgUiRenderer.View view = CgUiRenderer.openView();
        try {
            document.styles().addStylesheet(StyleSheet.parse("#a { " + css + " }"));
            document.append(at("a", 0, 0, 100, 80));
            frame();
            CgUiPaintContext ctx = view.paintContext();
            List<String> out = new ArrayList<>();
            // The first frames of a process may draw nothing while what they draw with loads
            for (int tries = 0; tries < 200 && out.isEmpty(); tries++) {
                if (tries > 0) Thread.yield();
                ctx.recordFrame(256, 256);
                document.paint(ctx);
                // Read before seal() takes the recording
                ctx.passes(r -> {
                    PASSES[0] = r.passCount();
                    read(r, out);
                });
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

    private static final int[] PASSES = new int[1];

    private static void read(CgRecording r, List<String> out) {
        for (int p = 0; p < r.passCount(); p++) {
            if (!(r.pass(p) instanceof CgRasterPass raster)) continue;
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

    private static final List<String> RING = List.of("0,0 10x10", "90,0 10x10", "0,70 10x10", "90,70 10x10",
            "10,0 80x10", "10,70 80x10", "0,10 10x60", "90,10 10x60");

    @Test
    public void aPictureIsLaidAroundTheBorder() {
        assertEquals(RING, painted("border: 10px solid #FFFFFF; border-image: url(" + RIM + ") 16;"));
    }

    @Test
    public void fillAddsTheMiddle() {
        List<String> drawn = painted("border: 10px solid #FFFFFF; border-image: url(" + RIM + ") 16 fill;");
        assertEquals(9, drawn.size());
        assertEquals("10,10 80x60", drawn.get(8));
    }

    @Test
    public void outsetsGrowWhereItIsLaid() {
        List<String> drawn = painted("border: 10px solid #FFFFFF; border-image: url(" + RIM + ") 16 / 10px / 5px;");
        assertEquals("-5,-5 10x10", drawn.get(0));
        assertEquals("95,75 10x10", drawn.get(3));
    }

    /** The first element of a 100 x 80 box under {@code css}: a nine-slice's top-left corner. */
    private String corner(String css) {
        document.removeAll();
        return painted(css).get(0);
    }

    @Test
    public void anImageSetsResolutionSizesCornersAsItSizesTheRest() {
        String sprite = "sprite(\"" + RIM + "\", \"0 0 48 48\", \"16 16 16 16\")";
        assertEquals("0,0 16x16", corner("background-image: " + sprite + ";"));
        assertEquals("0,0 8x8", corner("background-image: image-set(" + sprite + " 2x);"));
        // ore's button has 2px sides, drawn twice that
        assertEquals("0,0 4x4", corner("background-image: asset(\"crystalgui:ore\", \"button\");"));
        assertEquals("0,0 2x2", corner("background-image: image-set(asset(\"crystalgui:ore\", \"button\") 2x);"));
    }

    @Test
    public void aCrossFadeSlicesEachSideAsItWouldAlone() {
        List<String> drawn = painted("border: 10px solid #FFFFFF; border-image: cross-fade(url(" + RIM
                + ") 50%, linear-gradient(red, blue)) 16;");
        assertTrue(drawn.toString(), drawn.containsAll(RING));
    }

    @Test
    public void aPictureThatNeverLoadsLeavesTheOrdinaryBorder() {
        List<String> ordinary = painted("border: 10px solid #FFFFFF;");
        assertFalse(ordinary.isEmpty());
        document.removeAll();
        assertEquals(ordinary, painted("border: 10px solid #FFFFFF; border-image: url(mymod:none.png) 16;"));
    }
}
