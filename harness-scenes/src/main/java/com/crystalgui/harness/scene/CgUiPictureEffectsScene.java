package com.crystalgui.harness.scene;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.gpu.resource.CgTexture2D;
import com.crystalgraphics.gpu.resource.CgTextureManager;
import com.crystalgraphics.gpu.resource.CgTextureSettings;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.text.cache.CgPictureField;
import com.crystalgraphics.text.cache.CgPictureFields;
import com.crystalgraphics.text.style.CgTextLayer;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.render.image.CgUiPainter;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * A picture's outline, glows and shadows from its silhouette (CrystalGraphics' {@code CgCanvas.pictureEffects}): an
 * anti-aliased star with a transparent background, plain, outlined, glowing, cast as a drop shadow, with an inner
 * shadow, and all of those at once.
 *
 * <p>Captures {@code pictures} once the star's field is built.</p>
 */
public class CgUiPictureEffectsScene extends UiDocumentScene {

    private static final String STAR = "cgui_harness:textures/star.png";

    private static final CgTextStyle PLAIN = CgTextStyle.builder(null).layer(CgTextLayer.fill("picture")).build();
    private static final CgTextStyle OUTLINE = CgTextStyle.builder(null)
            .layer(CgTextLayer.outline("stroke").width(4f).paint(0xFF2A1060).join(CgTextLayer.Join.ROUND)
                    .align(CgTextLayer.Align.OUTSIDE))
            .layer(CgTextLayer.fill("picture")).build();
    private static final CgTextStyle GLOW = CgTextStyle.builder(null)
            .layer(CgTextLayer.shadow("glow").blur(5f).spread(2f).paint(0xFF30C0FF).blend(CgTextLayer.Blend.ADDITIVE))
            .layer(CgTextLayer.fill("picture")).build();
    private static final CgTextStyle DROP = CgTextStyle.builder(null)
            .layer(CgTextLayer.shadow("shadow").offset(6f, 7f).blur(3f).paint(0xA0000000))
            .layer(CgTextLayer.fill("picture")).build();
    private static final CgTextStyle INNER = CgTextStyle.builder(null)
            .layer(CgTextLayer.fill("picture"))
            .layer(CgTextLayer.shadow("inner").inset(true).offset(4f, 4f).blur(2f).paint(0xC0401000)).build();
    private static final CgTextStyle ALL = CgTextStyle.builder(null)
            .layer(CgTextLayer.shadow("glow").blur(6f).spread(1f).paint(0xFFFF60C0).blend(CgTextLayer.Blend.ADDITIVE))
            .layer(CgTextLayer.shadow("shadow").offset(5f, 6f).blur(2f).paint(0x90000000).outlined(true))
            .layer(CgTextLayer.outline("stroke").width(3f).paint(0xFFFFFFFF).join(CgTextLayer.Join.ROUND)
                    .align(CgTextLayer.Align.OUTSIDE))
            .layer(CgTextLayer.fill("picture"))
            .layer(CgTextLayer.shadow("inner").inset(true).offset(-3f, -3f).blur(1.5f).paint(0x90FFFFFF)).build();

    private static final String STYLES = """
            .row { flex-direction: row; gap: 20px; padding: 24px; }
            .cell { gap: 8px; }
            .cell text { color: #E0E0E0; }
            .star { width: 128px; height: 128px; }
            """;

    @Override
    protected void style(StyleEngine styles) {
        String[] names = {"plain", "outline", "glow", "drop", "inner", "all"};
        CgTextStyle[] looks = {PLAIN, OUTLINE, GLOW, DROP, INNER, ALL};
        StringBuilder css = new StringBuilder(STYLES);
        for (int i = 0; i < names.length; i++) {
            CgTextStyle look = looks[i];
            CgUiPainter.register("cgui_harness:star-" + names[i], (canvas, w, h, color) -> star(canvas, w, h, look));
            css.append(".").append(names[i]).append(" { background-image: paint(cgui_harness:star-").append(names[i])
                    .append("); }\n");
        }
        styles.addStylesheet(StyleSheet.parse(css.toString(), "the picture effects scene"));
    }

    /** The star with {@code look}'s layers around it: those under, the picture, those over. */
    private static void star(CgCanvas canvas, float w, float h, CgTextStyle look) {
        CgPictureField field = CgPictureFields.of(STAR);
        if (field == null) canvas.loading();
        else canvas.pictureEffects(field, 0f, 0f, w, h, look, 0xFFFFFFFF, false);
        CgTexture2D texture = CgTextureManager.get().getOrCreate(STAR, CgTextureSettings.PLAIN);
        canvas.box(0f, 0f, w, h).fill(texture).draw();
        if (field != null) canvas.pictureEffects(field, 0f, 0f, w, h, look, 0xFFFFFFFF, true);
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement row = new UIElement().addClass("row");
        String[][] cells = {{"Plain", "plain"}, {"Outlined", "outline"}, {"Glowing", "glow"}, {"Drop shadow", "drop"},
                {"Inner shadow", "inner"}, {"All of them", "all"}};
        for (String[] c : cells) {
            UIElement cell = new UIElement().addClass("cell");
            cell.append(new UIText(c[0]));
            cell.append(new UIElement().addClass("star").addClass(c[1]));
            row.append(cell);
        }
        return row;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber();
        if (n == 90) ctx.getArtifactService().requestCapture("pictures");
        if (n == 100 && Boolean.getBoolean("crystalgui.harness.pictureEffects.exit")) finish();
    }
}
