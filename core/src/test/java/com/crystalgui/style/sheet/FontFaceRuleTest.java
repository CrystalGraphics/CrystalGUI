package com.crystalgui.style.sheet;

import com.crystalgraphics.api.font.CgFontCapabilities;
import org.junit.After;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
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
