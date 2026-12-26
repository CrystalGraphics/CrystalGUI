package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code overflow-wrap} and {@code word-break}, seen in how tall and wide a narrow text comes out. */
public class WordBreakingTest extends UiDocumentTestBase {

    private static final String LONG = "Antidisestablishmentarianism";

    private StyleSheet sheet;

    /** {@code content} in a 90px column, styled by {@code css}. */
    private UIText narrow(String content, String css) {
        document.removeAll();
        UIElement column = new UIElement().addClass("column");
        UIText text = new UIText(content);
        column.append(text);
        if (sheet != null) document.styles().removeStylesheet(sheet);
        sheet = StyleSheet.parse(
                ".column { width: 90px; align-items: flex-start; } .column text { font-size: 20px; " + css + " }");
        document.styles().addStylesheet(sheet);
        document.append(column);
        document.update(600, 600);
        return text;
    }

    private float height(String content, String css) {
        return narrow(content, css).box().height();
    }

    @Test
    public void aLongWordSplitsByDefaultAndStaysWholeWhenAsked() {
        float line = height("a", "");
        assertTrue(height(LONG, "") > line * 1.5f);
        assertEquals(line, height(LONG, "overflow-wrap: normal;"), 0.5f);
        assertEquals(line, height(LONG, "word-wrap: normal;"), 0.5f);
    }

    /** The word after an overflowing one still goes to its own line. */
    @Test
    public void whatFollowsAWholeWordStillWraps() {
        float line = height("a", "");
        assertEquals(line * 2, height(LONG + " tail", "overflow-wrap: normal;"), 0.5f);
        assertEquals(line * 3, height("head " + LONG + " tail", "overflow-wrap: normal;"), 0.5f);
    }

    /** Filling each line takes fewer lines than moving whole words down. */
    @Test
    public void breakAllFillsEachLine() {
        String words = "aaaaaa bbbbbb cccccc dddddd eeeeee ffffff gggggg hhhhhh";
        float line = height("a", "");
        assertEquals(line * 8, height(words, ""), 0.5f);
        assertTrue(height(words, "word-break: break-all;") < line * 7.5f);
    }

    /** A preserved space hangs past a line's end, until {@code break-spaces} gives it room of its own. */
    @Test
    public void breakSpacesGivesSpacesRoom() {
        float line = height("a", "");
        String spaced = "aaaaaa" + " ".repeat(40) + "b";
        assertEquals(line * 2, height(spaced, "white-space: pre-wrap;"), 0.5f);
        assertTrue(height(spaced, "white-space: break-spaces;") > line * 2.5f);
    }

    @Test
    public void anIdeographicSpaceHangsAsASpaceDoes() {
        float line = height("a", "");
        assertEquals(line, height("aaaaaa\u3000\u3000\u3000\u3000\u3000\u3000", "overflow-wrap: normal;"), 0.5f);
    }

    @Test
    public void keepAllKeepsCjkWordsWhole() {
        String cjk = "漢字漢字漢字漢字漢字漢字";
        float line = height("a", "");
        assertTrue(height(cjk, "") > line * 1.5f);
        assertEquals(line, height(cjk, "word-break: keep-all; overflow-wrap: normal;"), line * 0.5f);
    }
}
