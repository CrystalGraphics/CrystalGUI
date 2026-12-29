package com.crystalgui.workbench.editor;

import com.crystalgui.fs.Resource;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferHtml;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.texteditor.TextEditor;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class MarkdownPasteTest {

    private final UIDocument document = new UIDocument();
    private final TextEditor editor = new TextEditor();

    @Before
    public void markdownEditor() {
        TestPlatformService.install();
        UiClipboard.process().clear();
        document.append(editor);
        MarkdownPaste.attach(editor, null, Resource.of(CgPath.of("p", "docs/a.md")));
    }

    /** Pastes as Ctrl+V does, and waits for a conversion's answer. */
    private String paste(TransferData data, String before, int anchor, int caret) throws InterruptedException {
        UiClipboard.process().put(data);
        editor.setText(before);
        editor.setSelection(anchor, caret);
        UiClipboard.process().paste(editor, editor::pasteAtCaret);
        for (int i = 0; i < 400 && editor.getText().equals(before); i++) {
            JobScheduler.shared().drain();
            Thread.sleep(5);
        }
        return editor.getText();
    }

    @Test
    public void formattedTextArrivesAsMarkdownExceptInAFence() throws InterruptedException {
        TransferData bold = TransferData.of(new TransferHtml("<b>Five</b> fangs"), "Five fangs");
        assertEquals("**Five** fangs", paste(bold, "", 0, 0));
        assertEquals("```\nFive fangs", paste(bold, "```\n", 4, 4));
        assertEquals("x = 1", paste(TransferData.of(new TransferHtml("<pre data-cg-code><b>x = 1</b></pre>"), "x = 1"), "", 0, 0));
    }

    @Test
    public void anAddressPastedOverASelectionLinksIt() throws InterruptedException {
        assertEquals("see [the den](https://x.org)", paste(TransferData.of("https://x.org"), "see the den", 4, 11));
        assertEquals("see [the den](https://x.org)", paste(TransferData.of(
                new TransferHtml("<a href=\"https://x.org\">Wolves</a>"), "https://x.org"), "see the den", 4, 11));
    }

    @Test
    public void aPictureIsShownAndAnotherFileLinked() {
        assertEquals("![image](image.png)\n[notes (2)](<notes (2).md>)", MarkdownPaste.links(List.of(
                CgPath.of("p", "docs/image.png"), CgPath.of("p", "docs/notes (2).md"))));
    }

    @Test
    public void anAddressOverASelectionLinksIt() {
        assertEquals("[the den](https://x.org/a)", MarkdownPaste.linked("the den", "https://x.org/a\n"));
        assertEquals("more words", MarkdownPaste.linked("the den", "more words"));
        assertEquals("https://y.org", MarkdownPaste.linked("https://x.org", "https://y.org"));
    }
    @Test
    public void aDraggedProjectFileIsLinkedFromTheFolderOfThisOne() {
        CgPath folder = CgPath.of("wolves", "docs/guide");
        assertEquals("![wolf](<../../art/big wolf/wolf.png>)\n[notes](notes.md)", MarkdownPaste.links(List.of(
                Resource.of(CgPath.of("wolves", "art/big wolf/wolf.png")),
                Resource.of(CgPath.of("wolves", "docs/guide/notes.md"))), folder));
    }
    @Test
    public void aStyleSheetTakesAProjectFileAsAUrlFromItsFolder() {
        assertEquals("url(\"../art/wolf.png\")", CssPaste.urls(List.of(
                Resource.of(CgPath.of("wolves", "art/wolf.png"))), CgPath.of("wolves", "styles")));
    }
}
