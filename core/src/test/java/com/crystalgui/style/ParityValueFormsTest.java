package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Locale;

import org.junit.Test;

import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImage.Gradient;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.image.ImageValue;
import com.crystalgui.style.property.visual.anchor.PositionVisibility;
import com.crystalgui.style.property.visual.text.TextTransform;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** Value forms the web has: relative weights, joined text transforms, a strict {@code font} and the newer anchor words. */
public class ParityValueFormsTest extends UiDocumentTestBase {

    private float weight(UIElement element) {
        return element.getStyle().getGeneralGroup().fontWeight().value();
    }

    @Test
    public void bolderAndLighterFollowTheParentsWeight() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".panel { font-weight: 400; } .panel.heavy { font-weight: 800; }"
                        + " .up { font-weight: bolder; } .down { font-weight: lighter; }"));
        UIElement panel = new UIElement().addClass("panel");
        UIElement up = new UIElement().addClass("up"), down = new UIElement().addClass("down");
        panel.append(up);
        panel.append(down);
        document.append(panel);
        frame();
        assertEquals(700f, weight(up), 0f);
        assertEquals(100f, weight(down), 0f);

        panel.addClass("heavy");
        frame();
        assertEquals(900f, weight(up), 0f);
        assertEquals(700f, weight(down), 0f);
    }

    @Test
    public void aBackgroundOfCurrentcolorFollowsTheColour() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".panel { color: #ff0000; } .panel.blue { color: #0000ff; }"
                        + " .dot { background: currentcolor; }"
                        + " .own { color: #00ff00; background-color: color-mix(in srgb, currentcolor, black); }"));
        UIElement panel = new UIElement().addClass("panel");
        UIElement dot = new UIElement().addClass("dot"), own = new UIElement().addClass("own");
        panel.append(dot);
        panel.append(own);
        document.append(panel);
        frame();
        assertEquals(0xFFFF0000, (int) dot.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals(0xFF008000, (int) own.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        panel.addClass("blue");
        frame();
        assertEquals(0xFF0000FF, (int) dot.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
    }

    @Test
    public void gradientsTakeOneColourAHintAndASpace() {
        assertEquals(2, gradient("linear-gradient(red)").stops().size());
        Gradient hinted = gradient("linear-gradient(90deg, black, 25%, white)");
        // Half mixed a quarter of the way along
        int at = 0;
        while (hinted.positions()[at] < 0.25f - 1e-3f) at++;
        assertEquals(0x80, hinted.colours()[at] & 0xFF, 6);
        assertEquals("linear-gradient(90deg, #000000, 25%, #ffffff)", hinted.css().toLowerCase(Locale.ROOT));
        Gradient oklab = gradient("linear-gradient(to right in oklab, blue, yellow)");
        assertTrue(oklab.stops().size() == 2 && oklab.positions().length > 2);
        assertEquals(oklab, gradient(oklab.css()));
        Gradient round = gradient("conic-gradient(in oklch longer hue, red, blue)");
        assertEquals(round, gradient(round.css()));
        assertNull(gradient("linear-gradient(25%, red, blue)"));
        assertNull(gradient("linear-gradient(in oklab longer hue, red, blue)"));
    }

    private static Gradient gradient(String css) {
        return new ImageValue(css).compute() instanceof CgUiImage.Gradient g ? g : null;
    }

    @Test
    public void aBackgroundsPlaceTakesEm() {
        document.styles().addStylesheet(StyleSheet.parse(".a { font-size: 30px; background-position-x: 0.5em; }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        frame();
        assertEquals("15.0px", StylePropertyRegistry.BACKGROUND_POSITION_X.write(
                a.computedStyle().get(StylePropertyRegistry.BACKGROUND_POSITION_X)));
    }

    @Test
    public void aBackgroundClippedToTextBecomesTheLettersFill() {
        document.styles().addStylesheet(StyleSheet.parse(
                "text { color: transparent; background: linear-gradient(red, blue) text; }"));
        UIText text = new UIText("Wolves");
        document.append(text);
        frame();
        CssEffects.Inputs in = CssEffects.Inputs.text(text.getStyle().getGeneralGroup(), text.computedStyle(), 0, List.of());
        List<CgEffect.Step.Builder> steps = CssEffects.layers(in).steps();
        assertEquals(1, steps.size());
        assertEquals("background1", steps.get(0).build().id());
        assertTrue(DeclarationParser.parseBlock("background-origin: text").get(0).value().compute() == null);
    }

    @Test
    public void theFontShorthandSetsCapsAndWidthAndRefusesWhatCssDoes() {
        StyleSheet ok = StyleSheet.parse(".a { font: small-caps condensed bolder italic 20px serif; }");
        document.styles().addStylesheet(ok);
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        frame();
        assertEquals(75f, a.computedStyle().get(StylePropertyRegistry.FONT_WIDTH), 0f);
        assertEquals(700f, weight(a), 0f);

        for (String refused : new String[] {"italic oblique 20px serif", "normal normal normal normal normal 20px serif",
                "bold 700 20px serif"}) {
            assertTrue(refused, DeclarationParser.parseBlock("font: " + refused).isEmpty());
        }
    }

    @Test
    public void aCaseAndTheWideFormsAreDrawnTogether() {
        TextTransform both = TextTransform.parse("full-width uppercase");
        assertEquals("ＡＢ", both.apply("ab"));
        assertEquals("uppercase full-width", both.css());
        assertNull(TextTransform.parse("uppercase lowercase"));
        document.styles().addStylesheet(StyleSheet.parse("text { text-transform: capitalize full-width; }"));
        UIText text = new UIText("a b");
        document.append(text);
        frame();
        assertEquals(TextTransform.parse("capitalize full-width"),
                text.computedStyle().get(StylePropertyRegistry.TEXT_TRANSFORM));
    }

    @Test
    public void visibilityTakesSeveralReasons() {
        assertEquals(new PositionVisibility(true, true, true),
                PositionVisibility.parse("no-overflow anchor-visible anchor-valid"));
        assertNull(PositionVisibility.parse("always no-overflow"));
    }
}
