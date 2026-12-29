package com.crystalgui.render.texture.asset;

import com.crystalgraphics.platform.CgFileIcons;
import com.crystalgraphics.platform.CgPlatform;

import com.crystalgui.render.image.CgUiImage;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Paths;

import static org.junit.Assert.*;

/** Which files take the computer's icon. Drawing one needs a GPU; the lookup itself is the natives' test. */
public class SystemIconsTest {

    @BeforeClass
    public static void aComputerThatAnswers() {
        CgPlatform.provide(CgFileIcons.HOST, new CgFileIcons.Host() {
            @Override
            public CgFileIcons.Picture forExtension(String extension, int size) {
                return null;
            }

            @Override
            public CgFileIcons.Picture forFile(String path, int size) {
                return null;
            }
        });
    }

    @AfterClass
    public static void nothingAnswers() {
        CgPlatform.provide(CgFileIcons.HOST, CgFileIcons.Host.NONE);
    }

    private final FileIconTheme theme = FileIconTheme.getDefault();

    @Test
    public void oursComeFirstThenTheComputers() {
        assertEquals("system:ext/psd", theme.iconFor("Wheel.PSD", false, false));
        assertFalse(SystemIcons.is(theme.iconFor("picture.png", false, false)));
        assertNotNull(CgUiImage.findIcon("system:ext/psd"));
    }

    @Test
    public void aNameNeverCarriesAPath() {
        assertFalse(SystemIcons.is(theme.iconFor("notes", false, false)));
        assertFalse(SystemIcons.is(theme.iconFor("a.\\\\server\\share", false, false)));
        assertFalse(SystemIcons.is(theme.iconFor("psd", true, false)));
    }

    @Test
    public void aProgramHereShowsItsOwn() {
        String own = theme.iconFor("game.exe", () -> Paths.get("game.exe"));
        assertTrue(own, own.startsWith("system:file/"));
        assertEquals(own, theme.iconFor("game.exe", () -> Paths.get("game.exe")));
        assertEquals("system:ext/exe", theme.iconFor("game.exe", () -> null));
        assertEquals("system:ext/psd", theme.iconFor("wheel.psd", () -> Paths.get("wheel.psd")));
    }
}
