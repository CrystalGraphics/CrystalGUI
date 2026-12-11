package com.crystalgui.harness.scene;

import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgGlyphPlacement;
import com.crystalgraphics.api.text.CgFontPalette;
import com.crystalgraphics.api.text.CgGlyphPicture;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgraphics.api.texture.CgTextures;
import com.crystalgraphics.gpu.resource.CgTextureDesc;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.platform.rhi.format.CgFormat;
import com.crystalgraphics.render.CgFrameClock;
import com.crystalgraphics.render.CgRenderer;
import com.crystalgraphics.render.graph.CgComputePass;
import com.crystalgraphics.render.graph.CgGraphTexture;
import com.crystalgraphics.render.graph.CgRecording;
import com.crystalgraphics.text.atlas.CgGlyphAtlas;
import com.crystalgraphics.text.cache.CgFontRegistry;
import com.crystalgraphics.text.color.CgColorFont;
import com.crystalgraphics.text.color.CgPaintKernel;
import com.crystalgraphics.text.color.CgPaintProgram;
import com.crystalgraphics.text.color.CgPaintedPicture;
import com.crystalgraphics.text.shadow.CgShadowCell;
import com.crystalgraphics.trace.CgGpuTrace;
import com.crystalgui.ui.dom.UIElement;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Colour fonts' painted glyphs on the GPU: the kernel's coverage and compositing against values worked out by hand,
 * then a font's emoji and their shadows through the glyph atlas. Prints {@code [color-glyphs]} lines ending PASS or
 * FAIL, and ends itself.
 *
 * <pre>
 * --mode=cgui-color-glyphs -Dcrystalgui.harness.colorGlyphs.fonts=&lt;a.ttf;b.ttf&gt; [-Dcrystalgui.harness.colorGlyphs.most=40]
 * </pre>
 */
public class CgColorGlyphScene extends UiDocumentScene {

    private static final Logger LOGGER = Logger.getLogger(CgColorGlyphScene.class.getName());
    private static final int PX = 64, GIVE_UP = 600;

    private record Emoji(String name, CgGlyphPicture picture) {
    }

    private final List<Emoji> emoji = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();
    private CgShadowCell shadow;
    private int frames, waiting, checks;
    private boolean started, asked, done;

    @Override
    protected UIElement build(HarnessContext ctx) {
        return new UIElement();
    }

    private void load() {
        int most = Integer.getInteger("crystalgui.harness.colorGlyphs.most", 40);
        for (String path : System.getProperty("crystalgui.harness.colorGlyphs.fonts", "").split(";")) {
            if (path.isBlank()) continue;
            String name = new File(path).getName();
            try {
                CgFont font = CgFont.load(Files.readAllBytes(new File(path).toPath()), name, CgFontStyle.REGULAR, 32);
                CgColorFont colour = CgColorFont.of(font);
                if (colour == null) {
                    failures.add(name + " has no colour pictures");
                    continue;
                }
                CgGlyphPicture[] grin = CgTextLayout.of("😀", CgFontFamily.of(font)).build().baked().emoji();
                List<CgGlyphPicture> found = new ArrayList<>();
                if (grin != null && grin[0] != null) found.add(grin[0]);
                for (int id = 1; id < 0xFFFF; id++) {
                    CgGlyphPicture picture = colour.picture(id, CgFontPalette.NORMAL);
                    if (picture instanceof CgPaintedPicture) found.add(picture);
                }
                int step = Math.max(1, found.size() / most);
                for (int i = 0; i < found.size(); i += step) emoji.add(new Emoji(name + " #" + i, found.get(i)));
            } catch (IOException e) {
                failures.add(name + ": " + e);
            }
        }
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        if (done) return;
        if (!CgPaintKernel.ready()) {
            CgPaintKernel.precache();
            return;
        }
        if (!started) {
            started = true;
            load();
            coverage();
            slant();
            lean();
            composites();
        }
        CgFontRegistry registry = CgFontRegistry.get();
        long now = CgFrameClock.frameIndex();
        int missing = 0;
        for (Emoji e : emoji) {
            CgGlyphPlacement cell = registry.resolveEmoji(e.picture(), PX, now);
            CgGlyphPlacement shade = registry.resolveEmojiShadowCell(e.picture(), PX, shadow(), now);
            if (cell == null || shade == null) missing++;
        }
        if (++frames < GIVE_UP && missing > 0) return;
        if (!asked) {
            asked = true;
            if (missing > 0) failures.add(missing + " emoji never reached the atlas");
            for (Emoji e : emoji) {
                painted(e, registry.resolveEmoji(e.picture(), PX, now), false);
                painted(e, registry.resolveEmojiShadowCell(e.picture(), PX, shadow(), now), true);
            }
            return;
        }
        if (waiting > 0 && frames < GIVE_UP * 2) return;
        done = true;
        for (String failure : failures) LOGGER.warning("[color-glyphs] " + failure);
        LOGGER.info("[color-glyphs] " + checks + " checks over " + emoji.size() + " emoji: "
                + (failures.isEmpty() && waiting == 0 ? "PASS" : "FAIL, " + failures.size() + " failed"));
        finish();
    }

    private CgShadowCell shadow() {
        if (shadow == null) shadow = CgShadowCell.outer(1, 2.0, 0f);
        return shadow;
    }

    /** A cell read back from its atlas: an emoji covers much of an em, its shadow somewhat. */
    private void painted(Emoji e, CgGlyphPlacement cell, boolean isShadow) {
        if (cell == null || !cell.hasGeometry()) {
            failures.add(e.name() + (isShadow ? " has no shadow cell" : " has no cell"));
            return;
        }
        int w = cell.atlasRight() - cell.atlasLeft(), h = cell.atlasBottom() - cell.atlasTop();
        CgRecording rec = new CgRecording();
        CgGraphTexture page = CgGraphTexture.imported("page",
                CgTextures.target("page", CgGlyphAtlas.texture(cell.atlasId()), null));
        waiting++;
        rec.readback(page, 0, cell.atlasLeft(), cell.atlasTop(), cell.atlasPageIndex(), w, h, 1, got -> {
            waiting--;
            checks++;
            int channels = got.remaining() / (w * h), solid = 0;
            for (int i = 0; i < w * h; i++) {
                if ((got.get(i * channels + channels - 1) & 255) > (isShadow ? 32 : 200)) solid++;
            }
            if (solid < w * h / 20) failures.add(e.name() + (isShadow ? " shadow" : "") + ": " + solid + " of "
                    + w * h + " texels covered");
        });
        CgRenderer.executeNow(rec);
    }

    /** Half a pixel of column 0, whole pixels 1 and 2, nothing of 3. */
    private void coverage() {
        CgPaintProgram.Builder out = new CgPaintProgram.Builder(4, 4);
        out.moveTo(0.5f, 0f);
        out.lineTo(3f, 0f);
        out.lineTo(3f, 4f);
        out.lineTo(0.5f, 4f);
        out.pushClip(false);
        out.solid(0xFFFFFFFF);
        out.popClip();
        draw(out.build(), got -> {
            expect("coverage of column 0", got, 4, 0, 1, 128);
            expect("coverage of column 1", got, 4, 1, 1, 255);
            expect("coverage of column 3", got, 4, 3, 1, 0);
        });
    }

    /** An edge falling one row across four pixels: each is under it by its middle's height, 7/8 down to 1/8. */
    private void slant() {
        CgPaintProgram.Builder out = new CgPaintProgram.Builder(4, 4);
        out.moveTo(0f, 0f);
        out.lineTo(4f, 0f);
        out.lineTo(0f, 1f);
        out.pushClip(false);
        out.solid(0xFFFFFFFF);
        out.popClip();
        draw(out.build(), got -> {
            expect("slanted coverage of column 0", got, 4, 0, 1, 223);
            expect("slanted coverage of column 3", got, 4, 3, 1, 32);
        });
    }

    /** An edge crossing from a quarter to three quarters of one pixel: half of it is right of the edge. */
    private void lean() {
        CgPaintProgram.Builder out = new CgPaintProgram.Builder(4, 4);
        out.moveTo(0.25f, 0f);
        out.lineTo(4f, 0f);
        out.lineTo(4f, 1f);
        out.lineTo(0.75f, 1f);
        out.pushClip(false);
        out.solid(0xFFFFFFFF);
        out.popClip();
        draw(out.build(), got -> expect("leaning coverage of column 0", got, 4, 0, 1, 128));
    }

    /** Half-clear red under opaque green, by SRC_IN (5); opaque grey-blue multiplied by yellow-grey (23). */
    private void composites() {
        composite("src-in", 5, 0x80FF0000, 0xFF00FF00, new int[] {0, 128, 0, 128});
        composite("multiply", 23, 0xFF80FFFF, 0xFF808000, new int[] {64, 128, 0, 255});
    }

    private void composite(String name, int mode, int backdrop, int source, int[] expected) {
        CgPaintProgram.Builder out = new CgPaintProgram.Builder(2, 2);
        out.solid(backdrop);
        out.pushGroup();
        out.solid(source);
        out.popGroup(mode);
        draw(out.build(), got -> {
            for (int c = 0; c < 4; c++) expect(name + " channel " + c, got, 2, 0, c - 3, expected[c]);
        });
    }

    /** Channel {@code 3 + offset} of picture pixel {@code x} on row 0: the cell has a texel round the picture. */
    private void expect(String what, ByteBuffer got, int width, int x, int offset, int value) {
        checks++;
        int channel = offset == 1 ? 3 : 3 + offset;
        int actual = got.get(((width + 2) + x + 1) * 4 + channel) & 255;
        if (Math.abs(actual - value) > 2) failures.add(what + " is " + actual + ", not " + value);
    }

    private void draw(CgPaintProgram program, Consumer<ByteBuffer> check) {
        int w = program.width() + 2, h = program.height() + 2;
        CgRecording rec = new CgRecording();
        CgGraphTexture target = CgGraphTexture.transientTexture("colorGlyph.check",
                CgTextureDesc.of(w, h, CgFormat.RGBA8_UNORM));
        CgPaintKernel.Upload data = CgPaintKernel.upload(rec, program);
        CgComputePass pass = rec.compute("colorGlyph.check");
        CgPaintKernel.dispatch(pass, data, target, -1, 0, 0);
        pass.end();
        waiting++;
        rec.readback(target, 0, 0, 0, w, h, got -> {
            waiting--;
            check.accept(got);
        });
        CgGpuTrace.begin("colorGlyph.paint");
        CgRenderer.executeNow(rec);
        CgGpuTrace.end();
    }
}
