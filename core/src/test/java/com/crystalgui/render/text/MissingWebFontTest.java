package com.crystalgui.render.text;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.text.UIText;

/** A {@code @font-face} whose file is missing: the rest of the stack draws, at any weight. */
public class MissingWebFontTest {

    @Test
    public void textInAFamilyWhoseFontFailsStillLaysOut() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("@font-face { font-family: Gone; src: url(mymod:none.ttf); }"
                + " text { font-family: Gone; font-weight: bold; }"));
        UIText text = new UIText("still here");
        document.append(text);
        document.update(400, 300);
        assertTrue(text.box().width() > 0f);
    }
}
