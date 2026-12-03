package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontFamilyGroup;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgSystemFonts;
import org.junit.After;
import org.junit.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;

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

    @Test
    public void anEntryIsAPathOrAName() {
        assertTrue(FontFamilyCache.isResourcePath("crystalgui:JetBrainsMono-Regular.ttf"));
        assertTrue(FontFamilyCache.isResourcePath("C:/Windows/Fonts/arial.ttf"));
        assertTrue(FontFamilyCache.isResourcePath("Minecraft.otf"));
        assertFalse(FontFamilyCache.isResourcePath("Segoe UI"));
        assertFalse(FontFamilyCache.isResourcePath("monospace"));
    }

    @Test
    public void aFamilyNameResolvesToAnInstalledFace() {
        FontFamilyCache.useSystemFonts(CgSystemFonts.of(List.of(BUNDLED)));
        CgFontFamily family = FontFamilyCache.resolve(List.of("No Such Family", "jetbrains mono"), 14);
        assertTrue(family.getPrimaryFont().getLogicalName(),
                family.getPrimaryFont().getLogicalName().endsWith("JetBrainsMono-Regular.ttf"));
    }

    /** Minecraft.otf has no U+2026; with installed fonts to ask, the family still draws one. */
    @Test
    public void whatTheStackLacksComesFromTheInstalledFonts() {
        FontFamilyCache.useSystemFonts(CgSystemFonts.of(List.of(BUNDLED)));
        CgFontFamily family = FontFamilyCache.resolve(List.of("crystalgraphics:Minecraft.otf"), 16);
        assertFalse(family.getPrimarySource().canDisplayCodePoint(ELLIPSIS));
        assertTrue(family.resolveSourceForCodePoint(ELLIPSIS).canDisplayCodePoint(ELLIPSIS));
    }

    @Test
    public void withSystemFontsOffOnlyPathsResolve() {
        CgFontFamily family = FontFamilyCache.resolve(
                List.of("JetBrains Mono", "crystalgui:IBMPlexSans.ttf"), 12);
        assertTrue(family.getPrimaryFont().getLogicalName().endsWith("IBMPlexSans.ttf"));
        assertNull(family.getFallback());
    }

    /** A namespaced font is read from its namespace's ui/fonts/, as a theme from ui/themes/; a path on disk is itself. */
    @Test
    public void aFontIdNamesAFileUnderUiFonts() {
        assertEquals("crystalgui:ui/fonts/IBMPlexSans.ttf", FontFamilyCache.assetPath("crystalgui:IBMPlexSans.ttf"));
        assertEquals("mymod:ui/fonts/brand/Title.otf", FontFamilyCache.assetPath("mymod:brand/Title.otf"));
        assertEquals("a drive letter is no namespace", "C:/Windows/Fonts/arial.ttf",
                FontFamilyCache.assetPath("C:/Windows/Fonts/arial.ttf"));
        assertEquals("fonts/x.ttf", FontFamilyCache.assetPath("fonts/x.ttf"));
    }

    /** A family with only a static regular face gets no bold family: the layout synthesises bold from regular. */
    @Test
    public void boldIsSynthesisedWhenTheFamilyHasNoBoldFace() {
        FontFamilyCache.useSystemFonts(CgSystemFonts.of(List.of(BUNDLED)));
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("JetBrains Mono"), 12);
        assertSame(group.resolve(CgFontStyle.REGULAR), group.resolve(CgFontStyle.BOLD));
        assertEquals(Set.of(CgFontStyle.REGULAR), group.byStyle().keySet());
        assertTrue(group.resolve(700f, false, 0f).syntheticBold());
    }

    /** The shipped IBM Plex Sans is variable: its bold is the 700 instance of its weight axis, nothing synthesised. */
    @Test
    public void aVariableFamilysBoldIsAnInstance() {
        CgFontFamilyGroup group = FontFamilyCache.resolveGroup(List.of("crystalgui:IBMPlexSans.ttf"), 12);
        CgFontFamilyGroup.Resolved bold = group.resolve(700f, false, 0f);
        assertFalse(bold.syntheticBold());
        assertEquals(700f, bold.family().getPrimaryFont().getVariations().get(0).getValue(), 0f);
    }
}
