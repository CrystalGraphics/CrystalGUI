package com.crystalgui.widget.display;

import com.crystalgui.testsupport.UiDocumentTestBase;

import java.io.IOException;
import java.nio.file.Path;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SymbolIconThumbnailTest extends UiDocumentTestBase {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    /** A row is reused, so what showed a picture has to stop when it shows something else. */
    @Test
    public void aPictureShowsItselfAndNothingElseDoes() throws IOException {
        Path picture = folder.newFile("map.png").toPath();
        Path text = folder.newFile("notes.txt").toPath();
        SymbolIcon icon = new SymbolIcon();

        icon.showFile("map.png", null, picture);
        assertTrue(icon.hasState(SymbolIcon.THUMBNAIL_STATE));
        icon.showFile("notes.txt", null, text);
        assertFalse(icon.hasState(SymbolIcon.THUMBNAIL_STATE));
        icon.showFile("map.png", null, picture);
        icon.showNothing();
        assertFalse(icon.hasState(SymbolIcon.THUMBNAIL_STATE));
        // A file on a server has no path here, and keeps its type's icon
        icon.showFile("map.png", null);
        assertFalse(icon.hasState(SymbolIcon.THUMBNAIL_STATE));
    }
}
