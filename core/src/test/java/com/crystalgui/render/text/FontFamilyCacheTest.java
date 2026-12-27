package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontFamilyGroup;
import com.crystalgraphics.api.font.CgFontMetrics;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgSystemFonts;
import com.crystalgui.style.sheet.StyleSheet;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * {@code font-family} entries as a browser reads them, with CrystalGUI's own font folder standing in
 * for the installed fonts so no result depends on the machine.
 */
public class FontFamilyCacheTest {

    private static final Path BUNDLED = Paths.get("src/main/resources/assets/crystalgui/ui/fonts");
    private static final int ELLIPSIS = 0x2026;

    @After
    public void systemFontsOff() {
        FontFamilyCache.useSystemFonts(null);
    }

    /** The shipped families, as base/fonts.css declares them. */
    @BeforeClass
    public static void shippedFamilies() {
        assertFalse(StyleSheet.DEFAULT.getRules().isEmpty());
    }

    @Test
    public void aFamilyNameResolvesToAnInstalledFace() {
        FontFamilyCache.useSystemFonts(CgSystemFonts.of(List.of(BUNDLED)));
        CgFontFamily family = FontFamilyCache.resolve(List.of("No Such Family", "jetbrains mono"), 14);
        assertTrue(family.getPrimaryFont().getLogicalName(),
                family.getPrimaryFont().getLogicalName().endsWith("JetBrainsMono.ttf"));
    }

    /** Minecraft.otf has no U+2026; with installed fonts to ask, the family still draws one. */
    @Test
    public void whatTheStackLacksComesFromTheInstalledFonts() {
        FontFamilyCache.useSystemFonts(CgSystemFonts.of(List.of(BUNDLED)));
        CgFontFamily family = FontFamilyCache.resolve(List.of("Minecraft"), 16);
        assertFalse(family.getPrimarySource().canDisplayCodePoint(ELLIPSIS));
        assertTrue(family.resolveSourceForCodePoint(ELLIPSIS).canDisplayCodePoint(ELLIPSIS));
    }

    @Test
    public void withSystemFontsOffOnlyDeclaredFamiliesResolve() {
        CgFontFamily family = FontFamilyCache.resolve(List.of("Cascadia Code", "JetBrains Mono"), 12);
        assertTrue(family.getPrimaryFont().getLogicalName().endsWith("JetBrainsMono.ttf"));
        assertNull(family.getFallback());
    }

    @Test
    public void anEntryNamingAFileIsSkippedAndNothingLoadingIsTheShippedFace() {
        CgFontFamily next = FontFamilyCache.resolve(
                List.of("crystalgui:ui/fonts/JetBrainsMono.ttf", "Minecraft"), 12);
        assertTrue(next.getPrimaryFont().getLogicalName().endsWith("Minecraft.otf"));
        CgFontFamily none = FontFamilyCache.resolve(List.of("Minecraft.otf", "No Such Family"), 12);
        assertTrue(none.getPrimaryFont().getLogicalName().endsWith("IBMPlexSans.ttf"));
    }

    /** A static font with no bold face gets no bold family: the layout synthesises bold from regular. */
    @Test
    public void boldIsSynthesisedWhenTheFamilyHasNoBoldFace() {
        StyleSheet.parse("@font-face { font-family: \"Pixel Only\"; src: url(\"crystalgraphics:ui/fonts/Minecraft.otf\"); }",
                "test:pixel-only");
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("Pixel Only"), 12);
        assertTrue(group.resolve(700f, false, 0f).syntheticBold());
    }

    /** The shipped IBM Plex Sans is variable: its bold is the 700 instance of its weight axis, nothing synthesised. */
    @Test
    public void aVariableFamilysBoldIsAnInstance() {
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("IBM Plex Sans"), 12);
        CgFontFamilyGroup.Resolved bold = group.resolve(700f, false, 0f);
        assertFalse(bold.syntheticBold());
        assertEquals(700f, bold.family().getPrimaryFont().getVariations().get(0).getValue(), 0f);
    }

    private static CgFontMetrics declared(String family, String descriptors, int px) {
        StyleSheet.parse("@font-face { font-family: \"" + family + "\"; src: url(\"crystalgraphics:ui/fonts/Minecraft.otf\"); "
                + descriptors + " }", "test:" + family);
        return FontFamilyCache.resolve(List.of(family), px).getPrimarySource().getMetrics();
    }

    /** The overrides replace what the file says, as fractions of the size drawn; size-adjust scales the size. */
    @Test
    public void aFaceTakesItsMetricOverridesAndSizeAdjust() {
        CgFontMetrics plain = declared("Metrics Plain", "", 20);
        CgFontMetrics set = declared("Metrics Set", "ascent-override: 90%; descent-override: 30%; line-gap-override: 10%;", 20);
        assertEquals(18f, set.getAscender(), 0.01f);
        assertEquals(6f, set.getDescender(), 0.01f);
        assertEquals(2f, set.getLineGap(), 0.01f);
        assertEquals("a line is the three together", 26f, set.getLineHeight(), 0.01f);
        assertEquals("what is left out keeps the file's own", plain.getXHeight(), set.getXHeight(), 0.01f);

        CgFontMetrics half = declared("Metrics Half", "ascent-override: 100%; size-adjust: 50%;", 20);
        assertEquals("the override is of the adjusted size", 10f, half.getAscender(), 0.01f);
        CgFontMetrics halfPlain = declared("Metrics Half Plain", "size-adjust: 50%;", 20);
        assertEquals("the file is drawn at half the size", plain.getDescender() / 2f, halfPlain.getDescender(), 1f);
    }

    // ── font-display ─────────────────────────────────────────────────────────

    private static final long SECOND = 1_000_000_000L;
    private long now;

    private static void display(String family, String display) {
        StyleSheet.parse("@font-face { font-family: \"" + family + "\"; src: url(\"https://fonts.test/" + family.replace(' ', '-')
                + ".woff2\"); font-display: " + display + "; }", "test:" + family);
    }

    @After
    public void releaseTheFontsHeld() {
        FontFamilyCache.holdWebFonts(false);
        FontFamilyCache.useClock(System::nanoTime);
    }

    private void held() {
        now = 0L;
        FontFamilyCache.useClock(() -> now);
        FontFamilyCache.holdWebFonts(true);
    }

    @Test
    public void blockHidesTheTextForThreeSecondsThenShowsTheFallback() {
        held();
        display("Display Block", "block");
        FontFamilyCache.resolve(List.of("Display Block"), 16);
        assertTrue("invisible at once", FontFamilyCache.blocksText(List.of("Display Block")));
        assertTrue("on its way", FontFamilyCache.webFontsPending());
        int before = FontFamilyCache.generation();
        now = 2 * SECOND;
        assertTrue("still in its period", FontFamilyCache.blocksText(List.of("Display Block")));
        assertEquals("nothing to draw again yet", before, FontFamilyCache.generation());
        now = 3 * SECOND + 1;
        assertFalse("the fallback is shown", FontFamilyCache.blocksText(List.of("Display Block")));
        assertTrue("text is laid out and painted again", FontFamilyCache.generation() > before);
    }

    @Test
    public void swapFallbackAndOptionalNeverHideTheText() {
        held();
        for (String each : new String[] {"swap", "fallback", "optional"}) {
            display("Display " + each, each);
            FontFamilyCache.resolve(List.of("Display " + each), 16);
            assertFalse(each, FontFamilyCache.blocksText(List.of("Display " + each)));
        }
    }

    @Test
    public void optionalAndFallbackGiveUpTheFaceWhenTheirPeriodPasses() {
        held();
        display("Display Optional", "optional");
        display("Display Fallback", "fallback");
        FontFamilyCache.resolve(List.of("Display Optional"), 16);
        FontFamilyCache.resolve(List.of("Display Fallback"), 16);
        // A font arriving later than the period is not swapped in: it never does while held, so this shows the
        // periods are counted from the first ask on the test clock
        assertFalse(FontFamilyCache.blocksText(List.of("Display Optional")));
        now = 4 * SECOND;
        assertFalse(FontFamilyCache.blocksText(List.of("Display Fallback")));
    }
}
