package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code ex} and {@code ch} are measured in the element's own font. */
public class FontUnitsTest extends UiDocumentTestBase {

    @Test
    public void theyFollowTheElementsFont() {
        document.styles().addStylesheet(StyleSheet.parse(".box { font-size: 20px; width: 10ch; height: 10ex; }"
                + " .mono { font-family: monospace; }"));
        UIElement box = new UIElement().addClass("box");
        document.append(box);
        frame();
        check(box);
        box.addClass("mono");
        frame();
        check(box);
    }

    @Test
    public void aFontSetByTheSameRuleIsTheOneMeasured() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".box { font-family: monospace; font-size: 20px; width: 10ch; height: 10ex; }"));
        UIElement box = new UIElement().addClass("box");
        document.append(box);
        frame();
        check(box);
    }

    @Test
    public void theyFollowTheSizeTheFontIsAdjustedTo() {
        document.styles().addStylesheet(StyleSheet.parse(".box { font-size: 20px; height: 10ex; font-size-adjust: 0.8; }"));
        UIElement box = new UIElement().addClass("box");
        document.append(box);
        frame();
        assertEquals(160f, box.box().height(), 1f);
    }

    @Test
    public void aDocumentThatWritesNeitherIsNeverResolvedAgainForItsFont() {
        document.styles().addStylesheet(StyleSheet.parse(".box { font-size: 20px; width: 10em; font-family: monospace; }"));
        document.append(new UIElement().addClass("box"));
        frame();
        assertFalse(document.styles().usesFontUnits());
    }

    @Test
    public void twoPagesThatGiveOneNameToDifferentFilesAreEachMeasured() {
        // Both declare before either is laid out: a face arriving would clear what was measured
        UIDocument sans = page("crystalgui:ui/fonts/IBMPlexSans.ttf");
        UIDocument mono = page("crystalgui:ui/fonts/JetBrainsMono.ttf");
        sans.update(800f, 600f);
        mono.update(800f, 600f);
        assertNotEquals(sans.querySelector(".box").box().height(), mono.querySelector(".box").box().height(), 1f);
    }

    private static UIDocument page(String file) {
        UIDocument page = new UIDocument();
        page.styles().addStylesheet(StyleSheet.parse("@font-face { font-family: \"Quest\"; src: url(\"" + file + "\"); }"
                + " .box { font-family: Quest; font-size: 40px; height: 10ex; }"));
        page.append(new UIElement().addClass("box"));
        return page;
    }

    private static void check(UIElement box) {
        CgFontFamily font = FontFamilyCache.resolve(box.getStyle().getGeneralGroup().fontFamily(), 64);
        float zero = CgTextLayout.of("0", font).build().totalWidth() / 64f;
        float x = font.getLayoutMetrics().getXHeight() / 64f;
        assertEquals(200f * zero, box.box().width(), 1f);
        assertEquals(200f * x, box.box().height(), 1f);
    }
}
