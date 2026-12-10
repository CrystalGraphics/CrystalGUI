package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** A text's {@code min-content} width is its longest word's. */
public class TextMinContentTest extends UiDocumentTestBase {

    private UIText text(String content, String css) {
        document.removeAll();
        String id = "t" + content.length() + css.length();
        document.styles().addStylesheet(StyleSheet.parse(".page { width: 400px; align-items: flex-start; } #" + id + " { " + css + " }"));
        UIElement page = new UIElement().addClass("page");
        UIText text = new UIText(content);
        text.setId(id);
        page.append(text);
        document.append(page);
        frame();
        return text;
    }

    @Test
    public void minContentIsTheLongestWord() {
        float word = text("wonderful", "width: max-content;").box().width();
        UIText sentence = text("a wonderful day", "width: min-content;");
        assertEquals(word, sentence.box().width(), 1f);
        float line = text("a", "width: max-content;").box().height();
        UIText again = text("a wonderful day", "width: min-content; ");
        assertTrue("three lines, not one a letter", again.box().height() < line * 3.5f);
    }
}
