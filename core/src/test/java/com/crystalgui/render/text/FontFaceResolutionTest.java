package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamilyGroup;
import com.crystalgui.style.sheet.StyleSheet;
import org.junit.After;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** A family declared with @font-face draws each span with the file declared for its weight and slant. */
public class FontFaceResolutionTest {

    private static final String SHEET = "test:font-faces";
    private static final String DUO = """
            @font-face { font-family: Duo; src: url("crystalgui:ui/fonts/IBMPlexSans.ttf"); }
            @font-face { font-family: Duo; src: url("crystalgraphics:ui/fonts/Minecraft.otf"); font-weight: 700; }
            """;

    @After
    public void forgetTheFaces() {
        StyleSheet.parse("", SHEET);
    }

    private static String primary(CgFontFamilyGroup.Resolved resolved) {
        return resolved.family().getPrimaryFont().getLogicalName();
    }

    @Test
    public void eachWeightTakesTheFileDeclaredForIt() {
        StyleSheet.parse(DUO, SHEET);
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("Duo"), 16);

        CgFontFamilyGroup.Resolved bold = group.resolve(700f, false, 0f);
        assertTrue(primary(bold).endsWith("Minecraft.otf"));
        assertFalse("the bold file is bold: nothing synthesised", bold.syntheticBold());
        assertTrue("600 looks heavier first", primary(group.resolve(600f, false, 0f)).endsWith("Minecraft.otf"));
        assertTrue(primary(group.resolve(400f, false, 0f)).endsWith("IBMPlexSans.ttf"));
        assertTrue("no italic face: the upright one leans", group.resolve(400f, true, 0f).syntheticSkew() > 0f);
        assertTrue("a plain family is the regular face",
                FontFamilyCache.resolve(List.of("Duo"), 16).getPrimaryFont().getLogicalName().endsWith("IBMPlexSans.ttf"));
    }

    @Test
    public void theNameIsCaseInsensitiveAndTheRestOfTheStackStaysBehind() {
        StyleSheet.parse(DUO, SHEET);
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("duo", "JetBrains Mono"), 16);
        CgFontFamilyGroup.Resolved regular = group.resolve(400f, false, 0f);
        assertTrue(primary(regular).endsWith("IBMPlexSans.ttf"));
        assertTrue(regular.family().getFallbackSources().stream()
                .anyMatch(source -> source.getFont().getLogicalName().endsWith("JetBrainsMono.ttf")));
    }

    @Test
    public void aLocalFaceThatIsNotInstalledIsPassedOver() {
        StyleSheet.parse("@font-face { font-family: Duo; src: local(\"No Such Family\"); }", SHEET);
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("Duo"), 16);
        CgFontFamilyGroup.Resolved bold = group.resolve(700f, false, 0f);
        assertTrue("bold is still asked of what draws instead",
                bold.syntheticBold() || bold.family().getPrimaryFont() != group.resolve(400f, false, 0f).family().getPrimaryFont());
    }

    @Test
    public void parsingTheSheetAgainReplacesItsFaces() {
        StyleSheet.parse(DUO, SHEET);
        int before = FontFamilyCache.generation();
        assertTrue(primary(FontFamilyCache.resolveGroup(List.of("Duo"), 16).resolve(700f, false, 0f)).endsWith("Minecraft.otf"));

        StyleSheet.parse("@font-face { font-family: Duo; src: url(\"crystalgui:ui/fonts/IBMPlexSans.ttf\"); }", SHEET);
        assertNotEquals("the caches drop the old faces", before, FontFamilyCache.generation());
        CgFontFamilyGroup.Resolved bold = FontFamilyCache.resolveGroup(List.of("Duo"), 16).resolve(700f, false, 0f);
        assertTrue(primary(bold).endsWith("IBMPlexSans.ttf"));
        assertTrue("a face declared normal is synthesised bold, as Blink does, though the file is variable",
                bold.syntheticBold());
    }

    @Test
    public void fontStretchChoosesTheFaceBeforeAnythingElse() {
        StyleSheet.parse("""
                @font-face { font-family: Duo; src: url("crystalgui:ui/fonts/IBMPlexSans.ttf"); font-stretch: condensed; }
                @font-face { font-family: Duo; src: url("crystalgraphics:ui/fonts/Minecraft.otf"); font-stretch: expanded; }
                """, SHEET);
        for (float[] asked : new float[][]{{0.5f, 0}, {1f, 0}, {1.25f, 1}, {2f, 1}}) {
            String file = primary(FontFamilyCache.resolveGroup(List.of("Duo"), 16, asked[0]).resolve(400f, false, 0f));
            assertTrue(asked[0] + " drew " + file, file.endsWith(asked[1] == 0 ? "IBMPlexSans.ttf" : "Minecraft.otf"));
        }
    }

    /** Chrome draws an angle under 14 degrees upright; here it leans, so that a lean can animate from nothing. */
    @Test
    public void aSlightObliqueLeansByItsAngle() {
        StyleSheet.parse(DUO, SHEET);
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("Duo"), 16);
        for (float angle : new float[]{-10f, 2f, 10f, 14f}) {
            assertEquals((float) Math.tan(Math.toRadians(angle)), group.resolve(400f, false, angle).syntheticSkew(), 1e-6f);
        }
    }

    /** The built-in sheet declares the shipped fonts as families, with their italic files. */
    @Test
    public void theShippedFamiliesDrawRealItalicsAndWeights() {
        assertFalse(StyleSheet.DEFAULT.getRules().isEmpty());
        for (String[] family : new String[][]{{"IBM Plex Sans", "IBMPlexSans"}, {"JetBrains Mono", "JetBrainsMono"}}) {
            CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of(family[0]), 16);
            CgFontFamilyGroup.Resolved italic = group.resolve(400f, true, 0f);
            assertTrue(primary(italic).endsWith(family[1] + "-Italic.ttf"));
            assertEquals("the italic file leans by itself", 0f, italic.syntheticSkew(), 0f);
            CgFontFamilyGroup.Resolved bold = group.resolve(700f, false, 0f);
            assertTrue(primary(bold).endsWith(family[1] + ".ttf"));
            assertFalse(bold.syntheticBold());
            assertEquals(700f, bold.family().getPrimaryFont().getVariations().get(0).getValue(), 0f);
            CgFontFamilyGroup.Resolved oblique = group.resolve(400f, false, 30f);
            assertTrue("an oblique leans the upright file, not the italic", primary(oblique).endsWith(family[1] + ".ttf"));
            assertEquals("at exactly its angle", (float) Math.tan(Math.toRadians(30)), oblique.syntheticSkew(), 1e-6f);
        }
    }

    /** Minecraft's bold is its own file, a game pixel wider; its italic is the game's own 0.25 shear. */
    @Test
    public void minecraftsBoldIsTheGamesAndItsItalicIsSynthesised() {
        assertFalse(StyleSheet.DEFAULT.getRules().isEmpty());
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("Minecraft"), 20);
        CgFontFamilyGroup.Resolved bold = group.resolve(700f, false, 0f);
        assertTrue(primary(bold).endsWith("Minecraft-Bold.otf"));
        assertFalse(bold.syntheticBold());
        assertTrue(primary(group.resolve(400f, false, 0f)).endsWith("Minecraft.otf"));
        assertEquals(CgFontFamilyGroup.SYNTHETIC_ITALIC_SKEW, group.resolve(400f, true, 0f).syntheticSkew(), 0f);
    }

    @Test
    public void aDeclaredRangeSetsAVariableFacesWeight() {
        StyleSheet.parse("@font-face { font-family: Duo; src: url(\"crystalgui:ui/fonts/IBMPlexSans.ttf\"); font-weight: 100 700; }",
                SHEET);
        CgFontFamilyGroup.Resolved semibold = FontFamilyCache.resolveGroup(List.of("Duo"), 16).resolve(600f, false, 0f);
        assertFalse(semibold.syntheticBold());
        assertEquals(600f, semibold.family().getPrimaryFont().getVariations().get(0).getValue(), 0f);
    }
}
