package com.crystalgui.harness.scene;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgPicture;
import com.crystalgraphics.api.canvas.CgPictureField;
import com.crystalgraphics.api.canvas.CgPictureFields;
import com.crystalgraphics.render.draw.CgInstanceKind;
import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.gpu.resource.CgTexture2D;
import com.crystalgraphics.gpu.resource.CgTextureDesc;
import com.crystalgraphics.api.texture.CgTextures;
import com.crystalgraphics.platform.rhi.format.CgFormat;
import com.crystalgraphics.util.io.CgTextureIO;
import com.crystalgraphics.gpu.resource.CgTextureManager;
import com.crystalgraphics.gpu.resource.CgTextureSettings;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.api.font.CgDefaultFont;
import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.render.ui.effect.CgPictureFieldKernels;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.render.image.CgUiPainter;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.logging.Logger;

/**
 * A picture's outline, glows and shadows from its silhouette (CrystalGraphics' {@code CgCanvas.pictureEffects}): an
 * anti-aliased star with a transparent background, plain, outlined, glowing, cast as a drop shadow, with an inner
 * shadow, and all of those at once. Under them, effect materials that draw their own edge from the shape's distance
 * (a stencil step, {@code demo/shape_fire.shader}): flames off a glow, a fill burning in, a stroke flickering, each on a
 * word and on the star. And under those, the same from CSS on an element's {@code overlay}: {@code stroke-*} and
 * {@code picture-shadow}, a stroke inherited from a parent. Last, the other pictures that take them: an icon, and a
 * runtime picture ({@code PictureView}, as an item's icon draws), the same star beside the file's for comparison; and
 * {@code CgPictureFieldKernels.check}, a GPU field against the CPU's exact one, logged as
 * {@code [picture-effects] GPU field}.
 *
 * <p>Captures {@code pictures} once the star's field is built.</p>
 */
public class CgUiPictureEffectsScene extends UiDocumentScene {

    private static final Logger LOGGER = Logger.getLogger(CgUiPictureEffectsScene.class.getName());

    private static final String STAR = "cgui_harness:textures/star.png";

    private static final CgEffect PLAIN = CgEffect.of(CgEffect.fill("picture"));
    private static final CgEffect OUTLINE = CgEffect.of(
            CgEffect.stroke("stroke").width(4f).paint(0xFF2A1060).join(CgEffect.Join.ROUND)
                    .align(CgEffect.Align.OUTSIDE),
            CgEffect.fill("picture"));
    private static final CgEffect GLOW = CgEffect.of(
            CgEffect.outerGlow("glow").blur(5f).spread(2f).paint(0xFF30C0FF).blend(CgBlendMode.ADDITIVE),
            CgEffect.fill("picture"));
    private static final CgEffect DROP = CgEffect.of(
            CgEffect.dropShadow("shadow").offset(6f, 7f).blur(3f).paint(0xA0000000),
            CgEffect.fill("picture"));
    private static final CgEffect INNER = CgEffect.of(
            CgEffect.fill("picture"),
            CgEffect.innerShadow("inner").offset(4f, 4f).blur(2f).paint(0xC0401000));
    private static final CgEffect ALL = CgEffect.of(
            CgEffect.outerGlow("glow").blur(6f).spread(1f).paint(0xFFFF60C0).blend(CgBlendMode.ADDITIVE),
            CgEffect.dropShadow("shadow").offset(5f, 6f).blur(2f).paint(0x90000000).outlined(true),
            CgEffect.stroke("stroke").width(3f).paint(0xFFFFFFFF).join(CgEffect.Join.ROUND)
                    .align(CgEffect.Align.OUTSIDE),
            CgEffect.fill("picture"),
            CgEffect.innerShadow("inner").offset(-3f, -3f).blur(1.5f).paint(0x90FFFFFF));

    private static final CgMaterialDefinition FLAMES = fire("flames", 0, 0.12f), BURNING = fire("burning", 1, 0.06f),
            FLICKER = fire("flicker", 2, 0f);
    private static final CgEffect FLAMES_TEXT = CgEffect.of(
            CgEffect.outerGlow("flames").paint(CgEffectPaint.material(FLAMES)).stencil(true).blend(CgBlendMode.ADDITIVE),
            CgEffect.fill("fill").paint(0xFFFFE6B0));
    private static final CgEffect BURNING_TEXT = CgEffect.of(
            CgEffect.fill("fill").paint(CgEffectPaint.material(BURNING)).stencil(true));
    private static final CgEffect FLICKER_TEXT = CgEffect.of(
            CgEffect.stroke("edge").width(3f).paint(CgEffectPaint.material(FLICKER)).stencil(true),
            CgEffect.fill("fill").paint(0xFF101828));
    private static final CgEffect FLAMES_STAR = CgEffect.of(
            CgEffect.outerGlow("flames").paint(CgEffectPaint.material(FLAMES)).stencil(true).blend(CgBlendMode.ADDITIVE),
            CgEffect.fill("picture"));
    private static final CgEffect BURNING_STAR = CgEffect.of(CgEffect.fill("picture"),
            CgEffect.fill("burn").paint(CgEffectPaint.material(BURNING)).stencil(true));
    private static final CgEffect FLICKER_STAR = CgEffect.of(
            CgEffect.stroke("edge").width(4f).paint(CgEffectPaint.material(FLICKER)).stencil(true),
            CgEffect.fill("picture"));
    private static final CgFont WORD_FONT = CgDefaultFont.bold(56);

    /** {@code demo/shape_fire.shader} as effect {@code effect}, reaching {@code reach} of an em (a picture's height). */
    private static CgMaterialDefinition fire(String name, int effect, float reach) {
        return CgMaterialDefinition.of("cgui_harness:materials/shape_" + name, "crystalgraphics:shaders/demo/shape_fire.shader")
                .value("_Effect", effect).value("_Reach", reach).build();
    }

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .page { color: #FFFFFF; display: flex; flex-direction: column; gap: 8px; }
            .row { display: flex; flex-direction: row; gap: 20px; padding: 24px; }
            .word { width: 200px; height: 128px; }
            .css { width: 128px; height: 128px; overlay: image("cgui_harness:textures/star.png"); }
            .css-stroke { stroke-color: #2A1060; stroke-width: 4px; }
            .css-glow { picture-shadow: 0 0 5px 2px #30C0FF plus-lighter, inset 3px 3px 2px #401000C0; }
            .inherits { stroke-color: #FFD040; stroke-width: 3px; }
            .cell { display: flex; flex-direction: column; gap: 8px; }
            .cell text { color: #E0E0E0; }
            .star { width: 128px; height: 128px; }
            .gpu-icon { width: 96px; height: 96px; overlay: icon("crystalgui:status/warning");
                stroke-color: #101828; stroke-width: 3px; picture-shadow: 0 0 6px 2px #FFB020 plus-lighter; }
            pictureview.gpu-star { width: 128px; height: 128px; stroke-color: #2A1060; stroke-width: 4px;
                picture-shadow: 0 0 5px 2px #30C0FF plus-lighter; }
            """;

    @Override
    protected void style(StyleEngine styles) {
        String[] names = {"plain", "outline", "glow", "drop", "inner", "all"};
        CgEffect[] looks = {PLAIN, OUTLINE, GLOW, DROP, INNER, ALL};
        StringBuilder css = new StringBuilder(STYLES);
        for (int i = 0; i < names.length; i++) {
            CgEffect look = looks[i];
            CgUiPainter.register("cgui_harness:star-" + names[i], (canvas, w, h, color) -> star(canvas, w, h, look));
            css.append(".").append(names[i]).append(" { background-image: paint(cgui_harness:star-").append(names[i])
                    .append("); }\n");
        }
        // The effect materials' pipelines, built before their first draw: both of the Effect primitive's field forms
        CgPipelinePrecache.request(pipelines -> pipelines.addPass("crystalgraphics:shaders/demo/shape_fire.shader",
                CgInstanceKind.QUAD));
        String[] materials = {"flames", "burning", "flicker"};
        CgEffect[] words = {FLAMES_TEXT, BURNING_TEXT, FLICKER_TEXT};
        CgEffect[] stars = {FLAMES_STAR, BURNING_STAR, FLICKER_STAR};
        for (int i = 0; i < materials.length; i++) {
            CgTextStyle word = CgTextStyle.builder(null).effect(words[i]).build();
            CgEffect star = stars[i];
            CgUiPainter.register("cgui_harness:word-" + materials[i], (canvas, w, h, color) -> word(canvas, word));
            CgUiPainter.register("cgui_harness:star-" + materials[i], (canvas, w, h, color) -> star(canvas, w, h, star));
            css.append(".word-").append(materials[i]).append(" { background-image: paint(cgui_harness:word-")
                    .append(materials[i]).append("); }\n");
            css.append(".").append(materials[i]).append(" { background-image: paint(cgui_harness:star-")
                    .append(materials[i]).append("); }\n");
        }
        styles.addStylesheet(StyleSheet.parse(css.toString(), "the picture effects scene"));
    }

    /** A word in {@code style}: an effect material's edge on text. */
    private static void word(CgCanvas canvas, CgTextStyle style) {
        canvas.textDraw().style(style).font(WORD_FONT).text("FIRE").at(16f, 24f).submit();
    }

    /** The star with {@code look}'s steps around it: those under, the picture, those over. */
    private static void star(CgCanvas canvas, float w, float h, CgEffect look) {
        CgPictureField field = CgPictureFields.of(STAR, canvas.deviceSize(w, h), canvas.deviceLength(look.reach()));
        if (field == null) canvas.loading();
        else canvas.pictureEffects(field, 0f, 0f, w, h, look, 0xFFFFFFFF, false);
        CgTexture2D texture = CgTextureManager.get().getOrCreate(STAR, CgTextureSettings.PLAIN);
        canvas.box(0f, 0f, w, h).fill(texture).draw();
        if (field != null) canvas.pictureEffects(field, 0f, 0f, w, h, look, 0xFFFFFFFF, true);
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement page = new UIElement().addClass("page");
        page.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement row = new UIElement().addClass("row");
        page.append(row);
        String[][] cells = {{"Plain", "plain"}, {"Outlined", "outline"}, {"Glowing", "glow"}, {"Drop shadow", "drop"},
                {"Inner shadow", "inner"}, {"All of them", "all"}};
        for (String[] c : cells) {
            UIElement cell = new UIElement().addClass("cell");
            cell.append(new UIText(c[0]));
            cell.append(new UIElement().addClass("star").addClass(c[1]));
            row.append(cell);
        }
        UIElement materials = new UIElement().addClass("row");
        String[][] fire = {{"Flames off a glow", "flames"}, {"A burning fill", "burning"}, {"A flickering stroke", "flicker"}};
        for (String[] c : fire) {
            UIElement cell = new UIElement().addClass("cell");
            cell.append(new UIText(c[0]));
            cell.append(new UIElement().addClass("word").addClass("word-" + c[1]));
            cell.append(new UIElement().addClass("star").addClass(c[1]));
            materials.append(cell);
        }
        page.append(materials);
        UIElement css = new UIElement().addClass("row");
        String[][] fromCss = {{"CSS: stroke-*", "css-stroke"}, {"CSS: picture-shadow", "css-glow"},
                {"CSS: a parent's stroke", null}};
        for (String[] c : fromCss) {
            UIElement cell = new UIElement().addClass("cell");
            cell.append(new UIText(c[0]));
            UIElement star = new UIElement().addClass("css");
            if (c[1] != null) star.addClass(c[1]);
            else cell.addClass("inherits");
            cell.append(star);
            css.append(cell);
        }
        page.append(css);
        UIElement gpu = new UIElement().addClass("row");
        UIElement iconCell = new UIElement().addClass("cell");
        iconCell.append(new UIText("An icon's"));
        iconCell.append(new UIElement().addClass("gpu-icon"));
        gpu.append(iconCell);
        UIElement pictureCell = new UIElement().addClass("cell");
        pictureCell.append(new UIText("A runtime picture's"));
        pictureCell.append(new PictureView(STAR_PICTURE).addClass("gpu-star"));
        gpu.append(pictureCell);
        UIElement fileCell = new UIElement().addClass("cell");
        fileCell.append(new UIText("A file's, to compare"));
        fileCell.append(new UIElement().addClass("css").addClass("css-stroke"));
        gpu.append(fileCell);
        page.append(gpu);
        return page;
    }

    /**
     * The star as a picture another producer keeps: premultiplied, as every picture is, top row first as the file is.
     */
    private static final CgPicture STAR_PICTURE = new CgPicture() {
        private CgPicture.Image image;

        @Override
        public CgPicture.Image image(int deviceWidth, int deviceHeight, float scale) {
            if (image == null) {
                CgTextureIO.CgImageData file = CgTextureIO.load(STAR);
                if (file == null || file.channels() != 4) return CgPicture.Image.MISSING;
                int w = file.width(), h = file.height();
                ByteBuffer px = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder());
                for (int i = 0; i < w * h; i++) {
                    int a = file.pixels().get(i * 4 + 3) & 0xFF;
                    for (int c = 0; c < 3; c++) px.put((byte) ((file.pixels().get(i * 4 + c) & 0xFF) * a / 255));
                    px.put((byte) a);
                }
                px.flip();
                CgTexture2D t = CgTextures.of("cgui_harness.starPicture", CgTextureDesc.of(w, h, CgFormat.RGBA8_UNORM));
                t.uploadRegion(0, 0, 0, w, h, px);
                image = CgPicture.Image.of(t, 0f, 0f, 1f, 1f);
            }
            return image;
        }

        @Override
        public long version() {
            return 1L;
        }
    };

    private boolean checked;

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber();
        if (!checked) {
            if (!CgPictureFieldKernels.ready()) CgPictureFieldKernels.precache();
            else {
                checked = true;
                CgPictureFieldKernels.check(worst -> LOGGER.info("[picture-effects] GPU field "
                        + (worst <= 1f ? "PASS" : "FAIL") + ": within " + worst + " texels of the CPU's"));
            }
        }
        if (n == 90) ctx.getArtifactService().requestCapture("pictures");
        if (n == 100 && Boolean.getBoolean("crystalgui.harness.pictureEffects.exit")) finish();
    }
}
