package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.api.text.CgFontFeature;
import com.crystalgraphics.api.text.CgShapedParagraph;
import com.crystalgraphics.api.text.CgShapedRun;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** The {@code font-*} properties that change what is shaped. */
public class FontPropertiesTest extends UiDocumentTestBase {

    private static final String ROBOTO = "text { font-family: \"crystalgui:ui/fonts/Roboto.ttf\"; font-size: 20px; }";

    /** Where Roboto will not do: it has small capitals and no slashed zero. */
    private static final String INTER = "text { font-family: Inter; font-size: 20px; }";

    private UIText show(String content, String css) {
        return show(ROBOTO, content, css);
    }

    private UIText show(String face, String content, String css) {
        document.styles().addStylesheet(StyleSheet.parse(face + " .on {" + css + "}"));
        UIText text = new UIText(content);
        document.append(text);
        frame();
        return text;
    }

    private void on(UIText text) {
        text.addClass("on");
        frame();
    }

    @Test
    public void kerningAndFeaturesReachTheShaper() {
        UIText text = show("AVAVAV To Wa", "font-kerning: none;");
        float kerned = width(text);
        on(text);
        assertNotEquals(kerned, width(text), 0.5f);
    }

    @Test
    public void aSlashedZeroIsAnotherGlyph() {
        UIText text = show(INTER, "1000", "font-variant-numeric: slashed-zero;");
        int[] plain = glyphs(text);
        on(text);
        assertFalse(Arrays.equals(plain, glyphs(text)));
    }

    @Test
    public void aWrappedRunKeepsItsFeatures() {
        UIText text = show("1000 2000 3000 4000 5000 6000", "width: 90px; font-variant-numeric: slashed-zero;");
        on(text);
        List<CgShapedRun> runs = runs(layout(text, 90f));
        assertTrue(layout(text, 90f).lines().size() > 1);
        for (CgShapedRun run : runs) assertTrue(run.fontFeatures().contains(CgFontFeature.enable("zero")));
    }

    @Test
    public void widthMovesTheVariableAxis() {
        UIText text = show("wolves at the lake", "font-width: condensed;");
        float normal = width(text);
        on(text);
        assertTrue(width(text) < normal - 4f);
    }

    /** A face's font-width range is what it draws: a request beyond it is held to its nearest edge. */
    @Test
    public void aFacesStretchRangeHoldsTheAxis() {
        com.crystalgui.style.sheet.StyleSheet.parse("@font-face { font-family: \"Stretch Held\"; "
                + "src: url(\"crystalgui:ui/fonts/Roboto.ttf\"); font-width: condensed; }", "test:stretch-held");
        float held = measured("font-family: \"Stretch Held\"; font-width: normal;");
        float condensed = measured("font-family: \"Stretch Held\"; font-width: condensed;");
        float free = measured("font-width: normal;");
        float freeCondensed = measured("font-width: condensed;");
        assertTrue("the axis moves on the default family: " + free + " vs " + freeCondensed, freeCondensed < free - 2f);
        assertEquals("normal is held to the face's condensed", condensed, held, 0.5f);
        assertTrue("the held face is narrower than the free one: " + held + " vs " + free, free > held + 2f);
    }

    private int measures;

    /** A text of its own class, so one measurement's rules never reach another's. */
    private float measured(String css) {
        String own = "m" + measures++;
        document.styles().addStylesheet(StyleSheet.parse(ROBOTO + " ." + own + " {" + css + "}"));
        UIText text = new UIText("wolves at the lake");
        text.addClass(own);
        document.append(text);
        frame();
        return width(text);
    }

    /** A face's own feature and variation settings are what it is shaped with, under the text's own. */
    @Test
    public void aFacesDeclaredFeaturesAndVariationsAreItsDefaults() {
        StyleSheet.parse("@font-face { font-family: \"Face Defaults\"; src: url(\"crystalgui:ui/fonts/Roboto.ttf\");"
                + " font-feature-settings: \"zero\"; font-variation-settings: \"wght\" 300; font-variant: small-caps; }", "test:face-defaults");
        String own = "m" + measures++;
        document.styles().addStylesheet(StyleSheet.parse(ROBOTO + " ." + own + " { font-family: \"Face Defaults\"; }"));
        UIText text = new UIText("1000 Wolves");
        text.addClass(own);
        document.append(text);
        frame();
        CgShapedRun run = runs(layout(text, 0f)).get(0);
        assertTrue("the declared feature", run.fontFeatures().contains(CgFontFeature.enable("zero")));
        assertTrue("small-caps, from font-variant", run.fontFeatures().contains(CgFontFeature.enable("smcp")));
        assertEquals("wght", run.resolvedFont().getVariations().get(0).getTag());
        assertEquals(300f, run.resolvedFont().getVariations().get(0).getValue(), 0.01f);
    }

    @Test
    public void variationSettingsWinOverWeight() {
        UIText text = show("wolves at the lake", "font-weight: 700; font-variation-settings: \"wght\" 100;");
        on(text);
        assertEquals("wght", runs(layout(text, 0f)).get(0).resolvedFont().getVariations().get(0).getTag());
        assertEquals(100f, runs(layout(text, 0f)).get(0).resolvedFont().getVariations().get(0).getValue(), 0.01f);
    }

    @Test
    public void smallCapitalsAreMadeWhereTheFontHasNone() {
        UIText text = show(INTER, "Wolves", "font-variant: small-caps;");
        on(text);
        List<CgShapedRun> runs = runs(layout(text, 0f));
        assertEquals(2, runs.size());
        assertEquals(20f, runs.get(0).fontKey().getTargetPx(), 0.01f);
        assertEquals(14f, runs.get(1).fontKey().getTargetPx(), 0.01f);
    }

    @Test
    public void aSuperscriptTheFontLacksForSomeLettersIsMadeForAll() {
        UIText text = show("2nd", "font-variant-position: super;");
        on(text);
        List<CgShapedRun> runs = runs(layout(text, 0f));
        assertEquals(1, runs.size());
        assertEquals(13.2f, runs.get(0).fontKey().getTargetPx(), 0.01f);
        assertTrue(runs.get(0).baselineShift() < 0f);
        assertTrue(runs.get(0).fontFeatures().isEmpty());
    }

    @Test
    public void smallCapitalsAreNotMadeWhenSynthesisIsOff() {
        UIText text = show("Wolves", "font-variant: small-caps; font-synthesis: none;");
        on(text);
        assertEquals(1, runs(layout(text, 0f)).size());
    }

    @Test
    public void aSlantTheFaceLacksIsNotFakedWhenSynthesisIsOff() {
        UIText text = show("wolves", "font-synthesis-style: none;");
        document.styles().addStylesheet(StyleSheet.parse("text { font-style: italic; }"));
        frame();
        assertTrue(runs(layout(text, 0f)).get(0).syntheticSkew() > 0f);
        on(text);
        assertEquals(0f, runs(layout(text, 0f)).get(0).syntheticSkew(), 0f);
    }

    @Test
    public void featureValuesNameAStyleSet() {
        document.styles().addStylesheet(StyleSheet.parse("@font-feature-values \"crystalgui:ui/fonts/Roboto.ttf\""
                + " { @styleset { /* a comment */ plain: 2 5; } @swash { fancy: 3; } }"));
        UIText text = show("agr", "font-variant-alternates: styleset(plain) swash(fancy) historical-forms;");
        on(text);
        List<CgFontFeature> features = runs(layout(text, 0f)).get(0).fontFeatures();
        assertTrue(features.toString(), features.containsAll(List.of(CgFontFeature.enable("ss02"),
                CgFontFeature.enable("ss05"), new CgFontFeature("swsh", 3), CgFontFeature.enable("hist"))));
    }

    @Test
    public void sizeAdjustSizesByTheXHeight() {
        UIText text = show("x", "font-size-adjust: 1;");
        on(text);
        float px = runs(layout(text, 0f)).get(0).fontKey().getTargetPx();
        assertTrue(String.valueOf(px), px > 30 && px < 45);
    }

    @Test
    public void sizesAreOfTheSizeAround() {
        document.styles().addStylesheet(StyleSheet.parse(".out { font-size: 20px; } .em { font-size: 1.5em; }"
                + " .pc { font-size: 50%; } .big { font-size: larger; } .word { font-size: x-large; }"
                + " .small { font-size: 10px; }"));
        UIText out = new UIText("a");
        out.addClass("out");
        document.append(out);
        List<com.crystalgui.ui.dom.UIElement> made = new ArrayList<>();
        for (String name : new String[] {"em", "pc", "big", "word"}) {
            com.crystalgui.ui.dom.UIElement box = new com.crystalgui.ui.dom.UIElement();
            box.addClass("out");
            com.crystalgui.ui.dom.UIElement child = new com.crystalgui.ui.dom.UIElement();
            child.addClass(name);
            box.append(child);
            document.append(box);
            made.add(child);
        }
        frame();
        float[] want = {30f, 10f, 24f, 24f};
        for (int i = 0; i < want.length; i++) {
            assertEquals(want[i], made.get(i).computedStyle().get(StylePropertyRegistry.FONT_SIZE), 0.01f);
        }
        ((com.crystalgui.ui.dom.UIElement) made.get(0).parent()).addClass("small");
        frame();
        assertEquals(15f, made.get(0).computedStyle().get(StylePropertyRegistry.FONT_SIZE), 0.01f);
    }

    private static float width(UIText text) {
        return layout(text, 0f).totalWidth();
    }

    private static int[] glyphs(UIText text) {
        return runs(layout(text, 0f)).stream().flatMapToInt(run -> Arrays.stream(run.glyphIds())).toArray();
    }

    private static List<CgShapedRun> runs(CgTextLayout layout) {
        List<CgShapedRun> out = new ArrayList<>();
        layout.lines().forEach(out::addAll);
        return out;
    }

    private static CgTextLayout layout(UIText text, float width) {
        try {
            Method shaped = UIText.class.getDeclaredMethod("ensureShaped");
            shaped.setAccessible(true);
            return ((CgShapedParagraph) shaped.invoke(text)).layout(width, 0f);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
