package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.paint.effect.CgContour;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.style.property.visual.shadow.ShadowGrammar;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** {@code contour()}, {@code noise()}, {@code light()} and {@code light-angle}, from CSS to the effect's steps. */
public class ContourAndLightCssTest extends UiDocumentTestBase {

    private static ShadowList read(String value) {
        return ShadowList.parse(value, ShadowGrammar.TEXT_LEVEL_4);
    }

    @Test
    public void theWordsStandAnywhereAndWriteBack() {
        ShadowList list = read("noise(30%) 0 0 6px contour(ring anti-aliased) gold");
        assertNotNull(list);
        assertEquals(CgContour.RING, list.get(0).falloff().contour());
        assertEquals(0.3f, list.get(0).falloff().noise(), 1e-6f);
        assertEquals(list, read(list.toString()));
        ShadowList cast = read("light(6px) 4px 2px black contour(0 0, 50% 100% corner, 100% 0)");
        assertEquals(6f, cast.get(0).falloff().lightDistance(), 0f);
        assertEquals(4f, cast.get(0).blur(), 0f);
        assertEquals(2f, cast.get(0).spread(), 0f);
        assertEquals(cast, read(cast.toString()));
    }

    @Test
    public void whatIsNotOursStaysRefused() {
        assertNull(read("0 0 6px contour(wobble)"));
        assertNull(read("0 0 6px noise(2)"));
        assertNull(read("1px 1px light(3px) red"));
        assertNull("box-shadow takes none of them", ShadowList.parse("0 0 6px contour(ring) red", ShadowGrammar.BOX));
        assertNull(ShadowList.parse("light(3px) red", ShadowGrammar.BOX));
    }

    @Test
    public void theLightTurnsWhatIsCastFromIt() {
        CgEffect.Step cast = step(".p { light-angle: 90deg; }", "picture-shadow: light(10px) 2px black;");
        assertEquals("cast away from a light overhead, inherited", CgEffect.Kind.DROP_SHADOW, cast.kind());
        assertEquals(0f, cast.offsetX(), 1e-3f);
        assertEquals(10f, cast.offsetY(), 1e-3f);
        CgEffect.Step glow = step("", "picture-shadow: 0 0 6px gold contour(cone) noise(0.5);");
        assertEquals(CgEffect.Kind.OUTER_GLOW, glow.kind());
        assertEquals(CgContour.CONE, glow.contour());
        assertEquals(0.5f, glow.noise(), 0f);
    }

    private CgEffect.Step step(String parent, String declarations) {
        UIElement root = new UIElement().addClass("p");
        document.append(root);
        UIElement icon = new UIElement().addClass("i");
        root.append(icon);
        document.styles().addStylesheet(StyleSheet.parse(parent + " .i { width: 32px; height: 32px; " + declarations + " }"));
        frame();
        return new CssEffects().pictureEffect(icon.getStyle().getGeneralGroup(), icon.computedStyle(), 0xFFFFFFFF)
                .steps().get(0);
    }
}
