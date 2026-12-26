package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A picture's effects from CSS: the stroke list, {@code picture-shadow} and {@code paint-order}, the picture its fill. */
public class PictureEffectsCssTest extends UiDocumentTestBase {

    private UIElement icon;

    /** As CSS has it: a blended element composites as one picture, so it stacks its own. */
    @Test
    public void aBlendModeMakesAStackingContext() {
        effect("", "");
        assertFalse(icon.box().isStackingContext());
        effect("", "mix-blend-mode: multiply;");
        assertTrue(icon.box().isStackingContext());
    }

    private CgEffect effect(String parent, String declarations) {
        UIElement root = new UIElement().addClass("p");
        document.append(root);
        icon = new UIElement().addClass("i");
        root.append(icon);
        document.styles().addStylesheet(StyleSheet.parse(".p { " + parent + " } .i { width: 32px; height: 32px; "
                + declarations + " }"));
        frame();
        GeneralGroup general = icon.getStyle().getGeneralGroup();
        return new CssEffects().pictureEffect(general, icon.computedStyle(), 0xFFFFFFFF);
    }

    private static List<CgEffect.Kind> kinds(CgEffect effect) {
        return effect.steps().stream().map(CgEffect.Step::kind).toList();
    }

    @Test
    public void strokesAndPictureShadowsGoAroundThePicture() {
        CgEffect effect = effect("", "stroke-color: #2A1060; stroke-width: 3px; stroke-align: outset;"
                + " picture-shadow: 0 0 6px 2px #30C0FF plus-lighter, inset 2px 2px 2px #00000080;");
        assertEquals("a glow under, the stroke under the picture, the picture, the inner shadow over it",
                List.of(CgEffect.Kind.OUTER_GLOW, CgEffect.Kind.STROKE, CgEffect.Kind.FILL, CgEffect.Kind.INNER_SHADOW),
                kinds(effect));
        assertEquals(CgBlendMode.ADDITIVE, effect.steps().get(0).blend());
        assertEquals(3f, effect.steps().get(1).width(), 1e-4f);
        assertEquals("the picture's own fill: white, the canvas draws it", 0xFFFFFFFF,
                effect.steps().get(2).paint().colour());
        assertEquals("a glow spread 2 and 3 sigma, cast from the 3px stroke too (no fill keyword)", 2f + 3f + 3f * 3f,
                effect.reach(), 1e-4f);
    }

    @Test
    public void paintOrderPutsTheStrokeOverThePicture() {
        CgEffect effect = effect("", "stroke-color: white; stroke-width: 2px; paint-order: fill stroke;");
        assertEquals(List.of(CgEffect.Kind.FILL, CgEffect.Kind.STROKE), kinds(effect));
    }

    @Test
    public void strokesInheritAndPictureShadowsDoNot() {
        CgEffect effect = effect("stroke-color: gold; stroke-width: 2px; stroke-align: outset; picture-shadow: 0 0 4px red;", "");
        assertEquals("the parent's stroke reaches the picture, its shadow does not",
                List.of(CgEffect.Kind.STROKE, CgEffect.Kind.FILL), kinds(effect));
    }

    @Test
    public void aStrokeImagePaintsAPicturesStrokeAndAFillImageOverlaysIt() {
        CgEffect gradient = effect("", "stroke-image: linear-gradient(red, blue); stroke-width: 2px; stroke-align: outset;");
        assertEquals(CgEffectPaint.Kind.GRADIENT, gradient.steps().get(0).paint().kind());
        CgEffect overlay = effect("", "fill-image: linear-gradient(red, blue);");
        int top = overlay.steps().size() - 1;
        assertEquals("the overlay goes over the picture", "picture", overlay.steps().get(top - 1).id());
        assertEquals(CgEffectPaint.Kind.GRADIENT, overlay.steps().get(top).paint().kind());
        CgEffect material = effect("", "stroke-image: material(mymod:flames); stroke-width: 2px; stroke-align: outset;");
        assertEquals(CgEffectPaint.Kind.MATERIAL, material.steps().get(0).paint().kind());
    }

    @Test
    public void aFadeBetweenTwoMaterialsPaintsBothAtTheirShares() {
        effect("", "stroke-width: 2px;");
        CgUiImage fade = CgUiImage.interpolate(new CgUiImage.Material("mymod:flow"),
                new CgUiImage.Material("mymod:aura"), 0.25f);
        icon.getStyle().getGeneralGroup().strokeImage(fade);
        frame();
        CgEffect effect = new CssEffects().pictureEffect(icon.getStyle().getGeneralGroup(), icon.computedStyle(), 0xFFFFFFFF);
        List<CgEffect.Step> strokes = effect.steps().stream().filter(s -> s.kind() == CgEffect.Kind.STROKE).toList();
        assertEquals("the material going out, then the one coming in over it", 2, strokes.size());
        assertEquals(0.75f, strokes.get(0).opacity(), 1e-4f);
        assertEquals(0.25f, strokes.get(1).opacity(), 1e-4f);
    }

    @Test
    public void aStrokeWidthAloneStrokesNothing() {
        effect("", "stroke-width: 4px;");
        assertFalse(CssEffects.strokes(icon.computedStyle()));
        effect("", "stroke-color: currentcolor;");
        assertTrue(CssEffects.strokes(icon.computedStyle()));
    }
}
