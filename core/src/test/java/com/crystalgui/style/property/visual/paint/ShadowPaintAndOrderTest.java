package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.render.text.CssTextStyle;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.property.visual.shadow.Shadow;
import com.crystalgui.style.property.visual.shadow.ShadowGrammar;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.text.PaintOrder;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/** Text shadows' {@code fill}, {@code plus-lighter} and {@code material()}, and {@code paint-order}'s named layers. */
public class ShadowPaintAndOrderTest extends UiDocumentTestBase {

    private CgTextStyle style(String declarations) {
        UIElement root = new UIElement();
        document.append(root);
        UIText text = new UIText("Order");
        text.addClass("t");
        root.append(text);
        document.styles().addStylesheet(StyleSheet.parse(".t { font-size: 20px; color: #102030; " + declarations + " }"));
        frame();
        GeneralGroup general = text.getStyle().getGeneralGroup();
        CgFontFamily family = FontFamilyCache.resolve(general.fontFamily(), Math.round(general.fontSize()));
        return new CssTextStyle().styleFor(family, general, text.computedStyle(), general.color(), List.of());
    }

    private static List<String> ids(CgTextStyle style) {
        return style.effect().steps().stream().map(CgEffect.Step::id).toList();
    }

    @Test
    public void textShadowsTakeTheirWordsAnywhereAndOnlyOnText() {
        Shadow s = ShadowList.parse("plus-lighter 0 0 8px fill #FF0000", ShadowGrammar.TEXT_LEVEL_4).get(0);
        assertTrue(s.fromFill());
        assertSame(PaintBlend.PLUS_LIGHTER, s.blend());
        assertEquals(0xFFFF0000, s.color().literalArgb());
        Shadow plain = ShadowList.parse("0 0 2px blue", ShadowGrammar.TEXT_LEVEL_4).get(0);
        assertTrue("a transition swaps the words at halfway", Shadow.lerp(s, plain, 0.25f).fromFill());
        assertSame(PaintBlend.NORMAL, Shadow.lerp(s, plain, 0.75f).blend());

        Shadow m = ShadowList.parse("0 0 12px material(a:aura)", ShadowGrammar.TEXT_LEVEL_4).get(0);
        assertEquals(new CgUiImage.Material("a:aura"), m.material());
        assertEquals("written back as read", "material(a:aura) 0px 0px 12px",
                ShadowList.parse("material(a:aura) 0 0 12px", ShadowGrammar.TEXT_LEVEL_4).toString());
        assertEquals("#ff0000 1px 2px 0px fill plus-lighter",
                ShadowList.parse("1px 2px red plus-lighter fill", ShadowGrammar.TEXT_LEVEL_4).toString());

        assertEquals("a shadow takes any blend mode", "#ff0000 1px 2px 0px color-dodge",
                ShadowList.parse("1px 2px red color-dodge", ShadowGrammar.TEXT_LEVEL_4).toString());
        assertNull("and one of them", ShadowList.parse("0 0 red multiply screen", ShadowGrammar.TEXT_LEVEL_4));

        assertNull("box-shadow has no fill", ShadowList.parse("0 0 4px red fill", ShadowGrammar.BOX));
        assertNull(ShadowList.parse("0 0 4px red plus-lighter", ShadowGrammar.BOX));
        assertNull("one fill each", ShadowList.parse("0 0 red fill fill", ShadowGrammar.TEXT_LEVEL_4));
        assertNull("a material is the colour", ShadowList.parse("0 0 red material(a:b)", ShadowGrammar.TEXT_LEVEL_4));
        assertNull("an id names its namespace", ShadowList.parse("0 0 material(aura)", ShadowGrammar.TEXT_LEVEL_4));
    }

    @Test
    public void aGradientInAShadowSlidesOrCrossFades() {
        Shadow red = ShadowList.parse("0 0 12px linear-gradient(red, red)", ShadowGrammar.TEXT_LEVEL_4).get(0);
        Shadow blue = ShadowList.parse("0 0 12px linear-gradient(blue, blue)", ShadowGrammar.TEXT_LEVEL_4).get(0);
        Shadow round = ShadowList.parse("0 0 12px radial-gradient(blue, blue)", ShadowGrammar.TEXT_LEVEL_4).get(0);
        assertEquals("one shape: a gradient between them", CgUiImage.Gradient.class,
                Shadow.lerp(red, blue, 0.25f).material().getClass());
        assertEquals("two shapes: both, faded", CgUiImage.CrossFade.class,
                Shadow.lerp(red, round, 0.25f).material().getClass());
    }

    @Test
    public void theWordsReachTheLayers() {
        List<CgEffect.Step> layers = style("stroke-color: #000; stroke-width: 3px;"
                + " text-shadow: 0 0 6px red plus-lighter fill, 4px 4px material(a:aura);").effect().steps();
        CgEffect.Step top = layers.get(1), bottom = layers.get(0);
        assertEquals(CgBlendMode.ADDITIVE, top.blend());
        assertFalse("fill casts from the glyph, not its stroke", top.outlined());
        assertEquals(CgEffectPaint.material("a:aura"), bottom.paint());
        assertTrue("without fill a shadow includes the stroke", bottom.outlined());
        assertEquals(CgBlendMode.ALPHA, bottom.blend());
    }

    @Test
    public void paintOrderParsesItsFormsAndRefusesTheRest() {
        assertSame(PaintOrder.STROKE, PaintOrder.parse("stroke"));
        assertSame(PaintOrder.STROKE, PaintOrder.parse("stroke markers"));
        assertSame(PaintOrder.NORMAL, PaintOrder.parse("markers"));
        PaintOrder named = PaintOrder.parse("shadow stroke fill(2) inset-shadow fill(1)");
        assertEquals(5, named.items().size());
        assertEquals(new PaintOrder.Item(PaintOrder.Step.FILL, 2), named.items().get(2));
        assertFalse(named.classic());
        assertNull("each step once", PaintOrder.parse("fill fill"));
        assertNull("layers count from 1", PaintOrder.parse("fill(0)"));
        assertNull(PaintOrder.parse("shadow(1)"));
        assertNull(PaintOrder.parse("glow"));
    }

    @Test
    public void namedLayersGoWhereTheyAreWrittenAndTheRestKeepTheirPlace() {
        String paints = "stroke-color: #000; stroke-width: 2px; fill-color: #FFF;"
                + " fill-image: linear-gradient(red, blue), linear-gradient(green, white);"
                + " text-shadow: 0 0 4px red, inset 0 1px blue;";
        // fill(1) is fill-image's first, fill(3) fill-color; what isn't named follows, then the unnamed inset shadow
        assertEquals(List.of("shadow0", "fill1", "stroke1", "fill", "fill2", "inset1"),
                ids(style(paints + " paint-order: shadow fill(1) stroke fill(3);")));
        assertEquals("unnamed outer shadows stay at the bottom; a named inset can go under the fills",
                List.of("shadow0", "inset1", "stroke1", "fill", "fill2", "fill1"),
                ids(style(paints + " paint-order: inset-shadow stroke;")));
    }

    @Test
    public void strokeBeforeFillReadsTheFirstFillOrStrokeWritten() {
        assertTrue(PaintOrder.parse("stroke").strokeBeforeFill());
        assertTrue(PaintOrder.parse("markers stroke fill").strokeBeforeFill());
        assertTrue("a shadow is neither", PaintOrder.parse("shadow stroke fill").strokeBeforeFill());
        assertFalse(PaintOrder.parse("fill stroke").strokeBeforeFill());
        assertFalse(PaintOrder.parse("shadow fill").strokeBeforeFill());
        assertFalse(PaintOrder.parse("normal").strokeBeforeFill());
    }
}
