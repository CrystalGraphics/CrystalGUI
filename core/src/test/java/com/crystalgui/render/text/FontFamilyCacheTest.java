package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontFamilyGroup;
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

    /** The shipped families, as ua/fonts.css declares them. */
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
}
