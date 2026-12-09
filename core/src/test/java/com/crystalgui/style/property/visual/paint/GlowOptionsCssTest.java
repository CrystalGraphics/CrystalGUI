package com.crystalgui.style.property.visual.paint;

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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** {@code range()}, {@code jitter()}, {@code precise}, {@code from-center} and {@code knockout} on a shadow. */
public class GlowOptionsCssTest extends UiDocumentTestBase {

    private static ShadowList read(String value) {
        return ShadowList.parse(value, ShadowGrammar.TEXT_LEVEL_4);
    }

    @Test
    public void readsAndWritesBack() {
        for (String value : new String[]{"0 0 6px gold range(25%) jitter(60%) precise",
                "inset 0 0 6px gold from-center", "2px 2px 4px black knockout"}) {
            ShadowList list = read(value);
            assertNotNull(value, list);
            assertEquals(value, list, read(list.toString()));
        }
        assertNull(read("0 0 6px gold from-center"));
        assertNull(read("inset 0 0 6px gold knockout"));
        assertNull(read("0 0 6px gold range(0)"));
        assertNull(ShadowList.parse("0 0 6px gold precise", ShadowGrammar.BOX));
    }

    @Test
    public void reachesTheStep() {
        UIElement icon = new UIElement().addClass("i");
        document.append(icon);
        document.styles().addStylesheet(StyleSheet.parse(
                ".i { width: 32px; height: 32px; picture-shadow: 3px 3px 4px black precise knockout range(50%); }"));
        frame();
        CgEffect.Step step = new CssEffects()
                .pictureEffect(icon.getStyle().getGeneralGroup(), icon.computedStyle(), 0xFFFFFFFF).steps().get(0);
        assertTrue(step.precise() && step.knockout() && step.needsField());
        assertEquals(0.5f, step.range(), 0f);
        assertThrows(IllegalArgumentException.class, () -> CgEffect.innerGlow("g").knockout(true).build());
        assertThrows(IllegalArgumentException.class, () -> CgEffect.outerGlow("g").fromCentre(true).build());
    }
}
