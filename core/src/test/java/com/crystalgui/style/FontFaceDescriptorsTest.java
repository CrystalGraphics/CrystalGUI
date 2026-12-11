package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.sheet.FontFaceRule;
import com.crystalgui.style.sheet.FontFaces;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** The {@code @font-face} descriptors that describe a file and how it loads: read, checked, and kept on the rule. */
public class FontFaceDescriptorsTest extends UiDocumentTestBase {

    private FontFaceRule face(String family, String descriptors) {
        document.styles().addStylesheet(StyleSheet.parse(
                "@font-face { font-family: " + family + "; src: local(\"Arial\"); " + descriptors + " }"));
        frame();
        List<FontFaceRule> faces = FontFaces.family(family);
        assertEquals(1, faces.size());
        return faces.get(0);
    }

    @Test
    public void theLoadingAndMetricDescriptorsAreKept() {
        FontFaceRule rule = face("QaMetrics", "font-display: swap; size-adjust: 110%; ascent-override: 90%;"
                + " descent-override: normal; line-gap-override: 0%; font-stretch: 75% 125%;"
                + " font-feature-settings: \"liga\" 0; font-variation-settings: \"wght\" 500;");
        var a = rule.adjust();
        assertEquals("swap", a.display());
        assertEquals(1.1f, a.sizeAdjust(), 1e-5f);
        assertEquals(0.9f, a.ascent(), 1e-5f);
        assertTrue(Float.isNaN(a.descent()));
        assertEquals(0f, a.lineGap(), 0f);
        assertEquals(0.75f, a.minWidth(), 1e-5f);
        assertEquals(1.25f, a.maxWidth(), 1e-5f);
        assertEquals("\"liga\" 0", a.features());
        assertEquals("\"wght\" 500", a.variations());
    }

    @Test
    public void aValueOfNoUseLeavesTheDescriptorAtItsDefault() {
        FontFaceRule rule = face("QaBad", "font-display: sometimes; size-adjust: -5%; font-stretch: wide;");
        assertEquals("auto", rule.adjust().display());
        assertEquals(1f, rule.adjust().sizeAdjust(), 0f);
        assertEquals(1f, rule.adjust().minWidth(), 0f);
    }

    @Test
    public void aKeywordStretchIsItsPercentage() {
        FontFaceRule rule = face("QaCondensed", "font-width: condensed;");
        assertEquals(0.75f, rule.adjust().minWidth(), 1e-5f);
        assertEquals(0.75f, rule.adjust().maxWidth(), 1e-5f);
    }
}
