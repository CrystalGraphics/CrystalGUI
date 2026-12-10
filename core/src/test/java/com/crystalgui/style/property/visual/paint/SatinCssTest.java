package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.paint.effect.CgContour;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** {@code satin}, from CSS to the effect's satin step. */
public class SatinCssTest extends UiDocumentTestBase {

    @Test
    public void readsAndWritesBack() {
        Satin satin = Satin.parse("120deg 8px 6px white 70% screen contour(ring) invert");
        assertEquals(CgContour.RING, satin.contour());
        assertEquals(satin, Satin.parse(satin.toString()));
        assertEquals(Satin.NONE, Satin.parse("none"));
        assertNull(Satin.parse("8px 6px"));
        assertNull(Satin.parse("19deg 11px 14px wobbly"));
    }

    @Test
    public void becomesAStepOverThePicture() {
        UIElement icon = new UIElement().addClass("i");
        document.append(icon);
        document.styles().addStylesheet(StyleSheet.parse(".i { width: 32px; height: 32px; satin: 90deg 10px 5px; }"));
        frame();
        CgEffect.Step step = new CssEffects()
                .pictureEffect(icon.getStyle().getGeneralGroup(), icon.computedStyle(), 0xFFFFFFFF).steps().get(1);
        assertEquals(CgEffect.Kind.SATIN, step.kind());
        assertEquals("90 degrees parts them up and down", -10f, step.offsetY(), 1e-3f);
        assertEquals(0f, step.offsetX(), 1e-3f);
        assertTrue(step.blur() > 0f);
    }

    @Test
    public void transitionsWithoutAJump() {
        assertTrue(StylePropertyRegistry.SATIN.isAllowTransition());
        Satin to = Satin.parse("90deg 10px 6px");

        assertEquals(0.25f, Satin.interpolate(Satin.NONE, to, 0.5f).opacity(), 1e-3f);
        assertEquals(15f, Satin.interpolate(to, Satin.parse("90deg 20px 6px"), 0.5f).distance(), 0f);
        assertEquals(0f, Satin.interpolate(to, Satin.parse("90deg 10px 6px invert"), 0.5f).opacity(), 0f);
    }
}
