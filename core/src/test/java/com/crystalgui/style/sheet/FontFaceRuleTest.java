package com.crystalgui.style.sheet;

import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontCapabilities;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgraphics.text.font.CodePointCoverage;
import com.crystalgui.render.text.FontFamilyCache;
import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** What an @font-face rule's descriptors declare, and what a rule CrystalGUI cannot use leaves out. */
public class FontFaceRuleTest {

    private static final String SHEET = "test:font-face-rules";

    @After
    public void forgetTheFaces() {
        StyleSheet.parse("", SHEET);
    }

    private static List<FontFaceRule> declare(String css) {
        StyleSheet.parse(css, SHEET);
        return FontFaces.family("Quest Serif");
    }

    @Test
    public void everyDescriptorIsRead() {
        List<FontFaceRule> faces = declare("""
                @font-face {
                    font-family: "Quest Serif";
                    src: url(mymod:Missing.eot) format("embedded-opentype"), url("mymod:QuestSerif.ttf") format("truetype"),
                         local(Georgia);
                    font-weight: 300 700;
                    font-style: oblique 10deg 20deg;
                }
                """);
        assertEquals(1, faces.size());
        FontFaceRule face = faces.get(0);
        assertEquals("a source of a format nothing reads is skipped", List.of(new FontFaceRule.Source(false, "mymod:QuestSerif.ttf"),
                new FontFaceRule.Source(true, "Georgia")), face.sources());
        assertEquals(new CgFontCapabilities(300, 700, 10, 20), face.capabilities());
    }

    @Test
    public void aFamilyNameCanBeUnquotedWordsAndStylesHaveTheirSlants() {
        List<FontFaceRule> faces = declare("""
                @font-face { font-family: Quest   Serif; src: url("a:A.ttf"); }
                @font-face { font-family: Quest Serif; src: url("a:B.ttf"); font-weight: bold; font-style: italic; }
                @font-face { font-family: Quest Serif; src: url("a:C.ttf"); font-style: oblique; }
                """);
        assertEquals(3, faces.size());
        assertEquals(CgFontCapabilities.NORMAL, faces.get(0).capabilities());
        assertEquals(CgFontCapabilities.of(700, 14), faces.get(1).capabilities());
        assertEquals(CgFontCapabilities.of(400, 14), faces.get(2).capabilities());
    }

    @Test
    public void aRuleItCannotUseIsSkippedAndAnUnknownDescriptorIgnored() {
        List<FontFaceRule> faces = declare("""
                @font-face { font-family: "Quest Serif"; }
                @font-face { font-family: "Quest Serif"; src: url("a:A.eot") format("embedded-opentype"); }
                @font-face { font-family: "Quest Serif"; src: url("a:A.ttf"); font-weight: 1200; }
                @font-face { font-family: "Quest Serif"; src: "a:A.ttf"; }
                @font-face { font-family: "Quest Serif"; src: url("a:Kept.ttf"); unicode-range: U+0-7F; }
                .after { color: red; }
                """);
        assertEquals(1, faces.size());
        assertEquals("a:Kept.ttf", faces.get(0).sources().get(0).name());
    }

    @Test
    public void unicodeRangeIsReadAndABadOneCostsOnlyItself() {
        List<FontFaceRule> faces = declare("""
                @font-face { font-family: "Quest Serif"; src: url("a:A.ttf"); unicode-range: U+26, u+0-7F, U+4??; }
                @font-face { font-family: "Quest Serif"; src: url("a:B.ttf"); unicode-range: U+4??-5FF; }
                @font-face { font-family: "Quest Serif"; src: url("a:C.ttf"); }
                """);
        assertEquals(3, faces.size());
        CodePointCoverage read = faces.get(0).range();
        assertEquals(128 + 256, read.size());
        assertTrue(read.contains('&') && read.contains(0x400) && read.contains(0x4FF) && !read.contains(0x500));
        assertNull("wildcards take no end", faces.get(1).range());
        assertNull(faces.get(2).range());
    }

    @Test
    public void aRangedFamilyDrawsEachCharacterFromItsFile() {
        declare("""
                @font-face { font-family: "Quest Serif"; src: url("crystalgui:IBMPlexSans.ttf"); }
                @font-face { font-family: "Quest Serif"; src: url("crystalgui:JetBrainsMono.ttf"); unicode-range: U+30-39; }
                """);
        CgFontFamily family = FontFamilyCache.resolve(List.of("Quest Serif"), 20);
        assertTrue(family.getPrimaryFont().getKey().getFontPath().contains("IBMPlexSans"));
        List<String> drawn = new ArrayList<>();
        for (CgFont font : CgTextLayout.of("a1", family).build().baked().fonts()) {
            drawn.add(font.getKey().getFontPath().replaceAll(".*:|\\..*", ""));
        }
        assertEquals("the later rule wins within its range", List.of("IBMPlexSans", "JetBrainsMono"), drawn);
        CgFontFamily bold = FontFamilyCache.resolveGroup(List.of("Quest Serif"), 20)
                .resolve(700f, false, 0f).family();
        assertEquals(2, CgTextLayout.of("a1", bold).build().baked().fonts().length);
    }

    @Test
    public void aRelativeUrlIsReadFromTheSheetsFolder() {
        String file = "crystalgui:ui/styles/quest.css";
        StyleSheet.parse("""
                @font-face {
                    font-family: "Quest Relative";
                    src: url(../fonts/IBMPlexSans.ttf), url("Title.ttf"), url(/fonts/Root.ttf), url("mymod:Id.ttf"),
                         local("Arial");
                }
                """, file);
        try {
            assertEquals(List.of(
                    new FontFaceRule.Source(false, "assets/crystalgui/ui/fonts/IBMPlexSans.ttf"),
                    new FontFaceRule.Source(false, "assets/crystalgui/ui/styles/Title.ttf"),
                    new FontFaceRule.Source(false, "assets/crystalgui/fonts/Root.ttf"),
                    new FontFaceRule.Source(false, "mymod:Id.ttf"),
                    new FontFaceRule.Source(true, "Arial")), FontFaces.family("Quest Relative").get(0).sources());
            assertEquals("assets/crystalgui/ui/fonts/IBMPlexSans.ttf",
                    FontFamilyCache.resolve(List.of("Quest Relative"), 20).getPrimaryFont().getLogicalName());
        } finally {
            StyleSheet.parse("", file);
        }
    }

    @Test
    public void theRulesAroundItStillApply() {
        StyleSheet sheet = StyleSheet.parse("""
                .before { color: red; }
                @font-face { font-family: "Quest Serif"; src: url("a:A.ttf"); }
                .after { color: blue; }
                """, SHEET);
        assertEquals(2, sheet.getRules().size());
        assertTrue(FontFaces.family("quest serif").size() == 1);
    }
}
