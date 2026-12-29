package com.crystalgui.widget.texteditor;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferHtml;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.MenuItem;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class EditorPasteTest {

    private final UIDocument document = new UIDocument();
    private final TextEditor editor = new TextEditor();

    @Before
    public void editorWithARichClipboard() {
        TestPlatformService.install();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.append(editor);
        TransferProvider.of(TransferHtml.class, "Paste formatted", html -> editor.pasteAtCaret("**bold**")).on(editor);
        UiClipboard.process().put(TransferData.of(new TransferHtml("<b>bold</b>"), "bold"));
        frames();
    }

    private void frames() {
        for (int i = 0; i < 3; i++) document.frame(0.016f, 400, 300);
    }

    private <T> T find(Class<T> type, String label) {
        for (UIElement each : document.composedSubtree()) {
            if (type.isInstance(each) && each instanceof Button button && label.equals(button.getText())) return type.cast(each);
        }
        return null;
    }

    @Test
    public void theButtonAfterAPasteChangesIt() {
        editor.paste();
        frames();
        assertEquals("**bold**", editor.getText());

        find(Button.class, "Paste options").onPressed.emit();
        frames();
        find(MenuItem.class, "Paste as plain text").onPressed.emit();
        frames();

        assertEquals("bold", editor.getText());
        assertNull(find(Button.class, "Paste options"));
    }

    @Test
    public void typingPutsTheButtonAway() {
        editor.paste();
        frames();
        editor.insertAtCaret("x");

        assertNull(find(Button.class, "Paste options"));
    }

    @Test
    public void plainSkipsTheProviders() {
        editor.pastePlain();

        assertEquals("bold", editor.getText());
    }
}
