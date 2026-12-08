package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.render.text.CssTextStyle;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/** CSS Fill and Stroke 3's strokes on text, beside the web's {@code text-stroke}: what parses, and the layers built. */
public class StrokePropertiesTest extends UiDocumentTestBase {

    private UIText text;

    private CgTextStyle style(String declarations) {
        UIElement root = new UIElement();
        document.append(root);
        text = new UIText("Stroke");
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

    private static List<CgEffect.Step> outlines(CgTextStyle style) {
        return style.effect().steps().stream().filter(l -> l.kind() == CgEffect.Kind.STROKE).toList();
    }

    @Test
    public void theListsParseAndRefuse() {
        assertEquals(3, ((StrokeColorList) computed("stroke-color: red, currentcolor, #00FF0080;")).colors().size());
        assertEquals(LengthPercent.percent(0.05f), ((StrokeWidthList) computed("stroke-width: 0.05em;")).at(0));
        assertNull("no negative width", computed("stroke-width: 2px, -1px;"));
        assertNull("text draws a mitre or a round join", computed("stroke-linejoin: bevel;"));
        assertNull(computed("stroke-color: red, nonsense;"));
    }

    @Test
    public void stackedStrokesGoUnderTheFillTheFirstOnTop() {
        List<CgEffect.Step> layers = style("stroke-width: 4px, 8px; stroke-color: #FFFFFF, #0000FF;"
                + " stroke-linejoin: round;").effect().steps();
        assertEquals(3, layers.size());
        assertEquals("the last listed is lowest", 8f, layers.get(0).width(), 0f);
        assertEquals(CgEffectPaint.colour(0xFF0000FF), layers.get(0).paint());
        assertEquals(4f, layers.get(1).width(), 0f);
        assertEquals(CgEffect.Join.ROUND, layers.get(1).join());
        assertEquals("an outset stroke under an opaque fill", CgEffect.Kind.FILL, layers.get(2).kind());
    }

    @Test
    public void listsLineUpFromTheEndAndRepeat() {
        // Two colours, one image: the image lines up with the last colour; the one width repeats
        List<CgEffect.Step> strokes = outlines(style("stroke-color: #FF0000, #00FF00; stroke-width: 3px;"
                + " stroke-image: material(a:sparks); stroke-opacity: 0.5; stroke-blend-mode: plus-lighter;"));
        assertEquals(3, strokes.size());
        assertEquals(CgEffectPaint.colour(0xFF00FF00), strokes.get(0).paint());
        assertEquals("the image over its own layer's colour", CgEffectPaint.material("a:sparks"), strokes.get(1).paint());
        assertEquals(CgEffectPaint.colour(0xFFFF0000), strokes.get(2).paint());
        for (CgEffect.Step l : strokes) {
            assertEquals(3f, l.width(), 0f);
            assertEquals(0.5f, l.opacity(), 0f);
            assertEquals(CgBlendMode.ADDITIVE, l.blend());
        }
    }

    @Test
    public void theWebsTextStrokeKeepsItsOwnRulesOnTop() {
        List<CgEffect.Step> alone = outlines(style("text-stroke-width: 2px;"));
        assertEquals("a width alone outlines in the text's colour", List.of(CgEffectPaint.colour(0xFF102030)),
                alone.stream().map(CgEffect.Step::paint).toList());
        assertEquals(CgEffect.Join.MITRE, alone.get(0).join());

        List<CgEffect.Step> both = outlines(style("stroke-color: #00FF00; stroke-width: 6px; text-stroke: 2px #FF0000;"));
        assertEquals(2, both.size());
        assertEquals("-webkit-text-stroke over the list", CgEffectPaint.colour(0xFFFF0000), both.get(1).paint());
        assertEquals("not clamped by CSS: CrystalGraphics decides what draws", 6f, both.get(0).width(), 0f);
    }

    @Test
    public void strokeIsTheShorthandAndALineTakesTheFirstLayer() {
        List<StyleRule.Declaration> out = DeclarationParser.parseBlock("stroke: gold;");
        assertSame(StylePropertyRegistry.STROKE_COLOR, out.get(0).property());
        assertSame(StylePropertyRegistry.STROKE_IMAGE, out.get(1).property());
        assertEquals(new StrokeColorList(List.of(StyleColor.of(0xFFFFD700))),
                out.get(0).value().compute());

        style("stroke-color: #FF0000, #0000FF; stroke-width: 3px, 9px;");
        GeneralGroup general = text.getStyle().getGeneralGroup();
        assertEquals(0xFFFF0000, general.stroke());
        assertEquals(LengthPercent.px(3f), general.strokeWidth());
        assertEquals("the widest drawn layer reaches out", 9f, CssEffects.outwardPx(general), 0f);
    }
}
