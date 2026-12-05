package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.app.effectgallery.EffectStations;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Every station of CrystalGraphics' text demo, written in CSS ({@link EffectStations}, which the Effect Gallery shows),
 * builds the demo's own steps: what each draws, in its order, everything but a step's id.
 */
public class TextDemoStationsCssTest extends UiDocumentTestBase {

    @Test
    public void everyStationIsTheDemosStyleInCss() {
        List<CgTextStyle> demo = EffectStations.java();
        StringBuilder css = new StringBuilder("text { font-size: 64px; }\n");
        // The demo's named faces, declared from a shipped font: a test has no installed fonts to load them from
        for (String face : List.of("Arial Black", "Segoe UI")) {
            css.append("@font-face { font-family: \"").append(face).append("\"; src: url(\"crystalgui:ui/fonts/IBMPlexSans.ttf\"); }\n");
        }
        UIElement root = new UIElement();
        document.append(root);
        List<UIText> texts = new ArrayList<>();
        for (String[] station : EffectStations.STATIONS) {
            css.append('.').append(station[0]).append(" { ").append(station[1]).append(" }\n");
            UIText text = new UIText("Station");
            text.addClass(station[0]);
            root.append(text);
            texts.add(text);
        }
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        frame();

        List<String> wrong = new ArrayList<>();
        for (int i = 0; i < EffectStations.STATIONS.length; i++) {
            UIText text = texts.get(i);
            GeneralGroup general = text.getStyle().getGeneralGroup();
            CgFontFamily family = FontFamilyCache.resolve(general.fontFamily(), Math.round(general.fontSize()));
            CgTextStyle built = new CssTextStyle().styleFor(family, general, text.computedStyle(), general.color(),
                    List.of());
            String differs = EffectStations.compare(built, demo.get(i));
            String face = EffectStations.faceDifferences(general, demo.get(i));
            if (!face.isEmpty()) differs = differs.isEmpty() ? face : differs + "; " + face;
            if (!differs.isEmpty()) wrong.add(EffectStations.STATIONS[i][0] + ": " + differs);
        }
        assertTrue(String.join("\n", wrong), wrong.isEmpty());
        assertFalse("the comparison tells two stations apart", EffectStations.compare(demo.get(3), demo.get(4)).isEmpty());
        int comic = 8, electric = 6;
        assertTrue("the face comparison tells two slants apart", EffectStations.faceDifferences(
                texts.get(comic).getStyle().getGeneralGroup(), demo.get(electric)).contains("slant"));
    }
}
