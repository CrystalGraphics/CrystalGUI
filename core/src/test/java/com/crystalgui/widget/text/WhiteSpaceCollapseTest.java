package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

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
}
