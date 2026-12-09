package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.text.CssTextStyle;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** CSS Fill and Stroke 3's fills on text: what parses, and the layers each builds. */
public class FillPropertiesTest extends UiDocumentTestBase {

    private CgTextStyle style(String declarations) {
        UIElement root = new UIElement();
        document.append(root);
        UIText text = new UIText("Fill");
        text.addClass("t");
        root.append(text);
        document.styles().addStylesheet(StyleSheet.parse(".t { font-size: 20px; color: #102030; " + declarations + " }"));
        frame();
        GeneralGroup general = text.getStyle().getGeneralGroup();
        CgFontFamily family = FontFamilyCache.resolve(general.fontFamily(), Math.round(general.fontSize()));
        return new CssTextStyle().styleFor(family, general, text.computedStyle(), general.color(), List.of());
    }

    private static Object computed(String declaration) {
        List<StyleRule.Declaration> out = DeclarationParser.parseBlock(declaration);
        return out.isEmpty() ? null : out.get(0).value().compute();
    }

    @Test
    public void fillImageTakesWhatTextCanDraw() {
        assertTrue(computed("fill-image: linear-gradient(to bottom, gold, orange);") instanceof CgUiImage.Gradient);
        assertEquals(new CgUiImage.Material("mymod:fire"), computed("fill-image: material(mymod:fire);"));
        assertTrue(computed("fill-image: material(a:b), linear-gradient(90deg, red, blue);") instanceof CgUiImage.Layers);
        assertNull("a corner depends on a box text doesn't have",
                computed("fill-image: linear-gradient(to top right, gold, orange);"));
        assertTrue(computed("fill-image: radial-gradient(gold, orange);") instanceof CgUiImage.Gradient);
        assertNull("nor a size in pixels", computed("fill-image: radial-gradient(circle 8px, gold, orange);"));
        assertTrue(computed("fill-image: pattern(url(a:b.png), 0.5, 30deg, 4px 2px, fixed);") instanceof CgUiImage.Tiled);
        for (String ours : new String[] {"reflected-gradient(90deg, red, blue)", "diamond-gradient(at 20% 30%, red, blue)",
                "distance-gradient(red, gold 25% 50%, blue)"}) {
            CgUiImage image = (CgUiImage) computed("fill-image: " + ours + ";");
            assertEquals("writes back what parses to the same", image, computed("fill-image: " + image.css() + ";"));
        }
        assertNull("a colour is fill-color's", computed("fill-image: gold;"));
        assertNull("an id names its namespace", computed("fill-image: material(fire);"));
        assertNull(computed("fill-blend-mode: brighten;"));
        for (PaintBlend blend : PaintBlend.values()) {
            for (String property : new String[] {"fill-blend-mode", "stroke-blend-mode", "background-blend-mode"}) {
                assertEquals(property, List.of(blend), ((PaintBlendList) computed(property + ": " + blend.css() + ";")).blends());
            }
            assertEquals(blend, computed("mix-blend-mode: " + blend.css() + ";"));
        }
    }

    @Test
    public void theColourGoesUnderTheImagesAndTheFirstImageOnTop() {
        List<CgEffect.Step> layers = style("fill-image: material(mymod:fire),"
                + " linear-gradient(to bottom, #FFFFFF, #000000); fill-blend-mode: plus-lighter, normal;").effect().steps();
        assertEquals(3, layers.size());
        assertEquals(CgEffectPaint.colour(0xFF102030), layers.get(0).paint());
        CgEffectPaint gradient = layers.get(1).paint();
        assertEquals(CgEffectPaint.Kind.GRADIENT, gradient.kind());
        assertEquals("to bottom, CSS's 180", 180f, gradient.gradient().geometry(0), 0f);
        assertEquals("fill-break's initial spans the whole text", CgEffectPaint.Space.RUN, gradient.space());
        assertEquals(CgBlendMode.ALPHA, layers.get(1).blend());
        assertEquals(CgEffectPaint.material("mymod:fire"), layers.get(2).paint());
        assertEquals("the first blend is the first image's", CgBlendMode.ADDITIVE, layers.get(2).blend());
    }

    @Test
    public void transparentDrawsNoColourLayer() {
        List<CgEffect.Step> layers = style("fill-color: transparent; fill-image: linear-gradient(90deg, red, blue);"
                + " fill-break: glyph; fill-opacity: 0.5;").effect().steps();
        assertEquals(1, layers.size());
        assertEquals(CgEffectPaint.Space.GLYPH, layers.get(0).paint().space());
        assertEquals("90deg, as written", 90f, layers.get(0).paint().gradient().geometry(0), 0f);
        assertEquals(0.5f, layers.get(0).opacity(), 0f);
    }

    @Test
    public void legacyNamesAndTheShorthand() {
        List<StyleRule.Declaration> alias = DeclarationParser.parseBlock("text-fill-color: transparent;");
        assertSame(StylePropertyRegistry.FILL_COLOR, alias.get(0).property());

        List<StyleRule.Declaration> colour = DeclarationParser.parseBlock("fill: gold;");
        assertSame(StylePropertyRegistry.FILL_COLOR, colour.get(0).property());
        assertSame(StylePropertyRegistry.FILL_IMAGE, colour.get(1).property());
        assertEquals(CgUiImage.NONE, colour.get(1).value().compute());

        List<StyleRule.Declaration> both = DeclarationParser.parseBlock("fill: material(a:b), transparent;");
        assertEquals(new CgUiImage.Material("a:b"), both.get(1).value().compute());

        // An empty style would draw CrystalGraphics' default white fill: CSS's nothing is one transparent layer
        assertEquals(List.of(CgEffectPaint.colour(0)), style("fill: none;").effect().steps().stream().map(CgEffect.Step::paint).toList());
    }

    @Test
    public void gradientsSlideAndOtherChangesCrossFade() {
        CgUiImage red = CgUiImage.Gradient.linear(180f, List.of(new CgUiImage.Gradient.Stop(0f, 0xFFFF0000),
                new CgUiImage.Gradient.Stop(1f, 0xFFFF0000)));
        CgUiImage blue = CgUiImage.Gradient.linear(180f, List.of(new CgUiImage.Gradient.Stop(0f, 0xFF0000FF),
                new CgUiImage.Gradient.Stop(1f, 0xFF0000FF)));
        CgUiImage between = StylePropertyRegistry.FILL_IMAGE.getInterpolator().interpolate(red, blue, 0.5f);
        assertTrue(between instanceof CgUiImage.Gradient g && g.colours()[0] != 0xFFFF0000 && g.colours()[0] != 0xFF0000FF);
        assertArrayEquals(new float[]{0f, 1f}, ((CgUiImage.Gradient) between).positions(), 0f);

        CgUiImage fire = new CgUiImage.Material("a:fire");
        CgUiImage fading = StylePropertyRegistry.FILL_IMAGE.getInterpolator().interpolate(red, fire, 0.4f);
        assertTrue(fading instanceof CgUiImage.CrossFade f && f.from() == red && f.to() == fire && f.t() == 0.4f);
    }
}
