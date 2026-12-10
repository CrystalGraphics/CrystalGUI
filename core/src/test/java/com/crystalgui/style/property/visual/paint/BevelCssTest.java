package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.paint.effect.CgBevel;
import com.crystalgraphics.api.paint.effect.CgContour;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** {@code bevel} and {@code light-altitude}, from CSS to the effect's two bevel steps. */
public class BevelCssTest extends UiDocumentTestBase {

    @Test
    public void readsAndWritesBack() {
        Bevel bevel = Bevel.parse("emboss 8px 200% chisel down soften(2px) gloss(ring) highlight(#FFF0C0 50% screen)");
        assertEquals(CgBevel.Style.EMBOSS, bevel.style());
        assertEquals(2f, bevel.depth(), 0f);
        assertEquals(CgContour.RING, bevel.gloss());
        assertEquals(0.5f, bevel.highlight().opacity(), 0f);
        assertEquals(Bevel.SHADOW, bevel.shadow());
        assertEquals(bevel, Bevel.parse(bevel.toString()));
        assertEquals(Bevel.NONE, Bevel.parse("none"));
        assertNull(Bevel.parse("inner"));
        assertNull(Bevel.parse("sideways 3px"));
        assertNull(Bevel.parse("inner 0px"));
        assertNull(Bevel.parse("inner 3px wobbly"));
    }

    @Test
    public void becomesTwoStepsOverThePictureLitByTheProperties() {
        UIElement root = new UIElement().addClass("p");
        document.append(root);
        UIElement icon = new UIElement().addClass("i");
        root.append(icon);
        document.styles().addStylesheet(StyleSheet.parse(".p { bevel: inner 4px; light-angle: 90deg; light-altitude: 45deg; }"
                + " .i { width: 32px; height: 32px; }"));
        frame();
        CgEffect effect = new CssEffects().pictureEffect(icon.getStyle().getGeneralGroup(), icon.computedStyle(), 0xFFFFFFFF);
        List<CgEffect.Step> steps = effect.steps();
        assertEquals("the picture, then its light and shade", List.of(CgEffect.Kind.FILL, CgEffect.Kind.BEVEL_HIGHLIGHT,
                CgEffect.Kind.BEVEL_SHADOW), steps.stream().map(CgEffect.Step::kind).toList());
        assertEquals(4f, steps.get(1).bevel().size(), 0f);
        assertEquals(90f, steps.get(1).lightAngle(), 0f);
        assertEquals(45f, steps.get(2).lightAltitude(), 0f);
    }

    @Test
    public void transitionsWithoutAJump() {
        assertTrue(StylePropertyRegistry.BEVEL.isAllowTransition());
        Bevel to = Bevel.parse("inner 8px 200%");

        Bevel rising = Bevel.interpolate(Bevel.NONE, to, 0.5f);
        assertEquals(4f, rising.size(), 0f);
        assertEquals(0.375f, rising.highlight().opacity(), 1e-3f);

        Bevel turning = Bevel.interpolate(to, Bevel.parse("inner 8px 200% down"), 0.5f);
        assertEquals("up turns into down through flat", 0f, turning.depth(), 0f);

        Bevel swapping = Bevel.interpolate(to, Bevel.parse("pillow 8px"), 0.5f);
        assertEquals("a new style comes in from unseen", CgBevel.Style.PILLOW, swapping.style());
        assertEquals(0f, swapping.highlight().opacity(), 0f);
    }
}
