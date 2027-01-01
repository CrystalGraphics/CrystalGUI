package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code white-space-collapse}: what a text does with its runs of spaces and its line breaks. */
public class WhiteSpaceCollapseTest extends UiDocumentTestBase {

    private String shown(String content, String css) {
        document.styles().addStylesheet(StyleSheet.parse(".t { " + css + " }"));
        UIText text = new UIText(content);
        text.addClass("t");
        document.append(text);
        document.update(400, 300);
        return text.displayedText();
    }

    @Test
    public void textKeepsItsWhiteSpaceUnlessAskedToCollapseIt() {
        assertEquals("a   b\n c ", shown("a   b\n c ", ""));
        assertEquals("a b c", shown("  a   b\n c ", "white-space-collapse: collapse;"));
        assertEquals("a b\nc", shown("  a   b \n  c ", "white-space-collapse: preserve-breaks;"));
        assertEquals("a   b", shown("a   b", "white-space-collapse: break-spaces;"));
    }

    @Test
    public void aSpaceBetweenInlineRunsStaysUnderPreserveBreaks() {
        document.styles().addStylesheet(StyleSheet.parse(".line { display: block; width: 300px; } .words { display: inline-block; }"
                + " text { display: inline; white-space: pre-line; }"));
        float whole = width("Mera Mera Mera");
        assertEquals(whole, width("Mera ", "Mera", " Mera"), 0.5f);
        assertEquals(whole, width("Mera", " ", "Mera Mera"), 0.5f);
    }

    @Test
    public void aLineThatCannotWrapIsNotCutToTheRoomBesideIt() {
        document.styles().addStylesheet(StyleSheet.parse(".line { display: block; width: 300px; height: 100px; }"
                + " .words { display: block; position: absolute; left: 280px; white-space: pre; } text { display: inline; }"));
        float whole = width("Mera Mera Mera");
        document.styles().addStylesheet(StyleSheet.parse(".words { left: 0px; }"));
        assertEquals("one run", width("Mera Mera Mera"), whole, 0.5f);
        assertEquals("runs", whole, width("Mera Mera ", "Mera"), 0.5f);
        System.out.println("free " + width("Mera Mera Mera"));
        document.styles().addStylesheet(StyleSheet.parse(".words { left: 280px; }"));
        System.out.println("near the edge, one " + width("Mera Mera Mera") + ", runs " + width("Mera Mera ", "Mera"));
    }

    @Test
    public void aRunSizedByItsContainerIsMeasuredAgainWhenTheContainerIsResized() {
        document.styles().addStylesheet(StyleSheet.parse(".frame { display: block; container-type: inline-size; width: 200px; }"
                + " .words { display: block; position: absolute; left: 10px; font-size: max(12px, 5cqi); white-space: pre; }"
                + " text { display: inline; font-size: inherit; }"));
        UIElement frame = new UIElement().addClass("frame"), words = new UIElement().addClass("words");
        words.append(new UIText("Mera Mera"));
        frame.append(words);
        document.append(frame);
        document.update(1000, 600);
        float small = words.box().width();
        document.styles().addStylesheet(StyleSheet.parse(".frame { width: 800px; }"));
        for (int i = 0; i < 3; i++) document.update(1000, 600);
        assertTrue("was " + small + ", is " + words.box().width(), words.box().width() > small * 2.5f);
    }

    private float width(String... runs) {
        UIElement line = new UIElement().addClass("line"), words = new UIElement().addClass("words");
        for (String run : runs) words.append(new UIText(run));
        line.append(words);
        document.append(line);
        document.update(400, 300);
        return words.box().width();
    }
}
