package com.crystalgui.workbench.editor;

import com.crystalgui.fs.CgPath;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class MarkdownPasteTest {

    @Test
    public void aPictureIsShownAndAnotherFileLinked() {
        assertEquals("![image](image.png)\n[notes (2)](<notes (2).md>)", MarkdownPaste.links(List.of(
                CgPath.of("p", "docs/image.png"), CgPath.of("p", "docs/notes (2).md"))));
    }
}
