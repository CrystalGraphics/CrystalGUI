package com.crystalgui.harness.scene;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgGlyphKey;
import com.crystalgraphics.api.font.CgGlyphPlacement;
import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.tool.AtlasDumper;
import com.crystalgraphics.harness.util.HarnessCanvas;
import com.crystalgraphics.harness.util.HarnessTarget;
import com.crystalgraphics.render.CgRenderer;
import com.crystalgraphics.render.graph.CgGraphTexture;
import com.crystalgraphics.render.graph.CgLoad;
import com.crystalgraphics.render.graph.CgRecording;
import com.crystalgraphics.text.atlas.CgGlyphAtlasPage;
import com.crystalgraphics.text.cache.CgFontRegistry;
import com.crystalgraphics.text.style.CgTextStyle;
import org.joml.Matrix4f;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The wiki's two pictures of {@code text-raster}, which the studio cannot take: a glyph as the engine stores it (a
 * bitmap beside its distance field), and a word seen close up in 3D from each.
 *
 * <pre>
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-text-raster" \
 *     -Dcrystalgui.harness.raster.font=&lt;IBMPlexSans.ttf&gt; -Dcrystalgui.harness.raster.out=docs/images/css/reference/text/raster
 * </pre>
 *
 * <p>World text is always drawn from the distance field, so the close-up's bitmap side is a bitmap word drawn once at
 * its own size into a texture, then seen through the same camera.</p>
 */
public final class CgUiTextRasterScene implements InteractiveSceneLifecycle {

    private static final Logger LOG = Logger.getLogger(CgUiTextRasterScene.class.getName());

    private static final int BITMAP_PX = 22, SHOWN_PX = 22;
    private static final String WORD = "Wo";
    private static final int HALF_W = 880, HALF_H = 760, WORD_W = 56, WORD_H = 30;
    /** Frames for the glyph workers to answer before anything is read. */
    private static final int SETTLE = 60;

    private CgFont font;
    private CgCanvas canvas;
    private HarnessTarget scratch, word, close;
    private boolean running = true;
    private int frame;

    @Override
    public void init(HarnessContext ctx) {
        String path = System.getProperty("crystalgui.harness.raster.font");
        if (path == null) throw new IllegalStateException("-Dcrystalgui.harness.raster.font=<IBMPlexSans.ttf>");
        font = CgFont.load(path, CgFontStyle.REGULAR, BITMAP_PX);
        canvas = new CgCanvas();
        scratch = HarnessTarget.create(256, 128, false);
        word = HarnessTarget.create(WORD_W, WORD_H, false);
        close = HarnessTarget.create(HALF_W, HALF_H, false);
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo info) {
        frame++;
        CgFontRegistry.get().tickFrame(info.getFrameNumber());
        // The bitmap word at its own size, white on clear, and the one glyph both ways for the atlases
        draw(word, CgTextStyle.Raster.BITMAP, WORD, 2f, 2f);
        draw(scratch, CgTextStyle.Raster.BITMAP, "W", 8f, 8f);
        draw(scratch, CgTextStyle.Raster.MSDF, "W", 60f, 8f);
        // Drawn every frame so that the world word's field glyphs are asked for and arrive
        seen(false);
        if (frame < SETTLE) return;
        BufferedImage fieldHalf = capture("close-msdf");
        seen(true);
        BufferedImage bitmapHalf = capture("close-bitmap");
        String out = System.getProperty("crystalgui.harness.raster.out", ctx.getOutputSettings().getOutputDir());
        new File(out).mkdirs();
        save(pair(bitmapHalf, fieldHalf, "text-raster: bitmap;", "text-raster: msdf;"), new File(out, "close-up.png"));
        glyphs(ctx.getOutputSettings().getOutputDir(), new File(out, "glyphs.png"));
        running = false;
    }

    private void draw(HarnessTarget target, CgTextStyle.Raster raster, String text, float x, float y) {
        target.bind();
        target.clear(0f, 0f, 0f, 0f);
        canvas.beginNow(target.getWidth(), target.getHeight());
        canvas.textDraw().style(CgTextStyle.builder(null).raster(raster).size(BITMAP_PX).build()).font(font).text(text)
                .at(x, y).color(0xFFFFFFFF).submit();
        canvas.end();
        target.unbind();
    }

    /** The word on a plane turned away from a camera that is right up to it: from the bitmap, or as world text. */
    private void seen(boolean bitmap) {
        float aspect = (float) HALF_W / HALF_H;
        // In the word's own pixels, y down, centred on the word so the letters fill the picture
        Matrix4f matrix = new Matrix4f().perspective((float) Math.toRadians(34), aspect, 1f, 500f)
                .lookAt(0f, 0f, 52f, 0f, 0f, 0f, 0f, 1f, 0f)
                .rotateY((float) Math.toRadians(34)).rotateX((float) Math.toRadians(-10))
                .scale(1f, -1f, 1f).translate(-19f, -17f, 0f);
        // A render target's texture is stored bottom row first
        if (bitmap) matrix.translate(0f, WORD_H, 0f).scale(1f, -1f, 1f);
        close.bind();
        close.clear(0.278f, 0.333f, 0.412f, 1f);
        CgRecording recording = new CgRecording();
        canvas.begin(recording, CgGraphTexture.current(), CgLoad.load(), HarnessCanvas.world(matrix, HALF_W, HALF_H), 1f);
        if (bitmap) {
            canvas.image(CgBrush.texture(word.getColor()).sampler(CgSampler.NEAREST_CLAMP), 0f, 0f, WORD_W, WORD_H);
        } else {
            canvas.textDraw().style(CgTextStyle.builder(null).raster(CgTextStyle.Raster.MSDF).size(SHOWN_PX).build())
                    .font(font).text(WORD).at(2f, 2f).color(0xFFFFFFFF).submit();
        }
        canvas.end();
        CgRenderer.executeNow(recording);
        close.unbind();
    }

    private BufferedImage capture(String name) {
        String dir = "harness-output/cgui-text-raster";
        new File(dir).mkdirs();
        close.captureToFile(dir, name + ".png");
        return read(new File(dir, name + ".png"));
    }

    /** The W as each atlas holds it, magnified without smoothing. */
    private void glyphs(String outputDir, File to) {
        int glyph = CgTextLayout.of("W", font).build().baked().glyphIds()[0];
        AtlasDumper.dumpAtlases(outputDir);
        BufferedImage bitmap = crop(outputDir, CgFontRegistry.get().findAllPopulatedBitmapPagesBySize(null),
                "bitmap-atlas-dump", glyph, false);
        BufferedImage field = crop(outputDir, CgFontRegistry.get().findAllPopulatedMSDFPagesBySize(null),
                "msdf-atlas-dump", glyph, true);
        save(pair(enlarge(bitmap), enlarge(field), "The bitmap: " + bitmap.getWidth() + " x " + bitmap.getHeight() + " pixels",
                "The MTSDF: " + field.getWidth() + " x " + field.getHeight() + " pixels"), to);
    }

    private BufferedImage crop(String outputDir, Map<Integer, List<CgGlyphAtlasPage>> buckets, String prefix, int glyph,
                               boolean msdf) {
        for (Map.Entry<Integer, List<CgGlyphAtlasPage>> bucket : buckets.entrySet()) {
            List<CgGlyphAtlasPage> pages = bucket.getValue();
            for (int i = 0; i < pages.size(); i++) {
                for (CgGlyphKey key : pages.get(i).getGlyphKeys()) {
                    if (key.getGlyphId() != glyph || key.isMsdf() != msdf
                            || !key.getFontKey().getFontPath().endsWith("IBMPlexSans.ttf")
                            || !msdf && key.getFontKey().getTargetPx() != BITMAP_PX) {
                        continue;
                    }
                    CgGlyphPlacement p = pages.get(i).get(key, 0L);
                    BufferedImage page = read(new File(outputDir, "atlas/" + prefix + "-" + bucket.getKey() + "px-page-" + i + ".png"));
                    int left = (int) p.atlasLeft(), right = (int) p.atlasRight();
                    int top = (int) Math.min(p.atlasTop(), p.atlasBottom()), bottom = (int) Math.max(p.atlasTop(), p.atlasBottom());
                    LOG.info("[raster] " + prefix + " glyph " + glyph + " at " + left + "," + top + " " + (right - left) + "x" + (bottom - top));
                    BufferedImage out = new BufferedImage(right - left, bottom - top, BufferedImage.TYPE_INT_ARGB);
                    for (int y = 0; y < out.getHeight(); y++) {
                        for (int x = 0; x < out.getWidth(); x++) {
                            int argb = page.getRGB(left + x, top + y);
                            // A bitmap is coverage: white by how much of the pixel is inside. An MTSDF is all four of
                            // its channels, the fourth the plain distance to the letter's outline, shown as opacity:
                            // doubled, since the outline sits at half.
                            out.setRGB(x, y, msdf ? Math.min(255, (argb >>> 24) * 2) << 24 | argb & 0xFFFFFF
                                    : 0xFF000000 | (argb >> 16 & 0xFF) * 0x010101);
                        }
                    }
                    return out;
                }
            }
        }
        throw new IllegalStateException("the " + prefix + " holds no W yet");
    }

    private static BufferedImage enlarge(BufferedImage glyph) {
        int scale = Math.max(1, (HALF_H - 80) / Math.max(glyph.getWidth(), glyph.getHeight()));
        BufferedImage out = new BufferedImage(HALF_W, HALF_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x22262D));
        g.fillRect(0, 0, HALF_W, HALF_H);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int w = glyph.getWidth() * scale, h = glyph.getHeight() * scale;
        g.setColor(Color.BLACK);
        g.fillRect((HALF_W - w) / 2, (HALF_H - h) / 2, w, h);
        g.drawImage(glyph, (HALF_W - w) / 2, (HALF_H - h) / 2, w, h, null);
        g.dispose();
        return out;
    }

    /** Two pictures side by side, each under its label, as the studio lays out its panels. */
    private static BufferedImage pair(BufferedImage left, BufferedImage right, String leftLabel, String rightLabel) {
        int gap = 12, band = 64;
        BufferedImage out = new BufferedImage(HALF_W * 2 + gap, HALF_H + band, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x1C1D21));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 34));
        g.setColor(new Color(0xE8ECF4));
        g.drawString(leftLabel, 12, 44);
        g.drawString(rightLabel, HALF_W + gap + 12, 44);
        g.drawImage(left, 0, band, null);
        g.drawImage(right, HALF_W + gap, band, null);
        g.dispose();
        return out;
    }

    private static BufferedImage read(File file) {
        try {
            return ImageIO.read(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void save(BufferedImage image, File file) {
        try {
            ImageIO.write(image, "png", file);
            LOG.info("[raster] wrote " + file.getAbsolutePath());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void dispose() {
        scratch.delete();
        word.delete();
        close.delete();
        font.dispose();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean uses3DCamera() {
        return false;
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return true;
    }
}
