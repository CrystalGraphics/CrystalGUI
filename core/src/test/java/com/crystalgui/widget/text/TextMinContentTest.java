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

    /** The element holding the text is as tall as the text wrapped at that width, wherever its column sits. */
    @Test
    public void aMinContentHolderIsAsTallAsItsWrappedText() {
        holderIsAsTallAsItsText(".page { width: 230px; }", false);
        holderIsAsTallAsItsText(".page { width: 230px; align-items: flex-start; }", false);
        holderIsAsTallAsItsText(".stage { width: 400px; height: 400px; align-items: center; justify-content: center; } .page { width: 230px; }", true);
        holderIsAsTallAsItsText(".stage { width: 400px; flex-direction: row; align-items: flex-start; } .page { width: 230px; }", true);
    }

    private void holderIsAsTallAsItsText(String css, boolean staged) {
        document.removeAll();
        StyleSheet sheet = StyleSheet.parse(css + " .holder { width: min-content; padding: 6px 10px; }");
        document.styles().addStylesheet(sheet);
        UIElement page = new UIElement().addClass("page");
        UIElement holder = new UIElement().addClass("holder");
        UIText text = new UIText("Golden apple pie for the whole village");
        holder.append(text);
        page.append(holder);
        if (staged) {
            UIElement stage = new UIElement().addClass("stage");
            stage.append(page);
            document.append(stage);
        } else {
            document.append(page);
        }
        frame();
        String sizes = css + " holder " + holder.box().height() + " page " + page.box().height() + " text " + text.box().height();
        assertTrue(sizes, text.box().height() > 60f);
        assertEquals(sizes, text.box().height() + 12f, holder.box().height(), 1f);
        assertEquals(sizes, holder.box().height(), page.box().height(), 1f);
        document.styles().removeStylesheet(sheet);
    }

    /** The space after a word that just fills its line hangs there: the next line starts with a letter. */
    @Test
    public void noWrappedLineStartsWithTheSpaceItBrokeAt() {
        UIText text = text("Golden apple", "width: min-content; line-height: 2; font-size: 20px;");
        assertEquals(7, text.offsetAt(1f, 60f));
    }
}
