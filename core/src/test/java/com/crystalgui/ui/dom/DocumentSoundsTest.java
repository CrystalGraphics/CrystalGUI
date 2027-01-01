package com.crystalgui.ui.dom;

import com.crystalgraphics.media.audio.CgSoundOwner;

import org.junit.Test;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

public class DocumentSoundsTest {

    /** What is played while a document's code runs is filed under it, whoever asked for the code. */
    @Test
    public void theRunningDocumentOwnsWhatPlays() {
        UIDocument app = new UIDocument(), shell = new UIDocument();
        try (UIDocument.Running ignored = shell.makeCurrent()) {
            assertSame(shell.sounds(), CgSoundOwner.current());
            app.execute(() -> assertSame(app.sounds(), CgSoundOwner.current()));
            assertSame(shell.sounds(), CgSoundOwner.current());
        }
        assertNotSame(app.sounds(), shell.sounds());
    }
}
