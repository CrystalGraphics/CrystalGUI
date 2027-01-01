package com.crystalgui.ui.dom;

import com.crystalgraphics.media.CgMediaHost;

import org.junit.Test;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

public class DocumentSoundsTest {

    /** What is played while a document's code runs is filed under it, whoever asked for the code. */
    @Test
    public void theRunningDocumentOwnsWhatPlays() {
        UIDocument app = new UIDocument(), shell = new UIDocument();
        try (UIDocument.Running ignored = shell.makeCurrent()) {
            assertSame(shell.media(), CgMediaHost.current());
            app.execute(() -> assertSame(app.media(), CgMediaHost.current()));
            assertSame(shell.media(), CgMediaHost.current());
        }
        assertNotSame(app.media(), shell.media());
    }
}
