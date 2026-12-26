package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgui.text.TextRange;
import com.crystalgui.style.property.visual.text.TextTransform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code text-transform} changes what is drawn and measured, never the string. */
public class TextTransformTest extends UiDocumentTestBase {

    @Test
    public void eachFormDrawsItsCase() {
        assertEquals("FEED THE WOLF-PACK", TextTransform.UPPERCASE.apply("Feed the wolf-pack"));
        assertEquals("feed the wolf-pack", TextTransform.LOWERCASE.apply("FEED the Wolf-Pack"));
        assertEquals("Feed The Wolf-Pack (Now)", TextTransform.CAPITALIZE.apply("feed the wolf-pack (now)"));
    }

    @Test
    public void aCaseIsMappedInFull() {
        assertEquals("STRASSE", TextTransform.UPPERCASE.apply("straße"));
        assertEquals("OFFICE", TextTransform.UPPERCASE.apply("o\uFB03ce"));
        assertEquals("Flying Fish", TextTransform.CAPITALIZE.apply("\uFB02ying \uFB01sh"));
        // the sigma ending a word has its own form
        assertEquals("\u03BF\u03B4\u03BF\u03C2", TextTransform.LOWERCASE.apply("\u039F\u0394\u039F\u03A3"));
    }

    @Test
    public void aHighlightStaysOnItsLettersWhenCapitalsAreLonger() {
        document.styles().addStylesheet(StyleSheet.parse("text { text-transform: uppercase; }"
                + " text::highlight(word) { color: red; }"));
        UIText text = new UIText("straße x");
        document.append(text);
        text.highlights().set("word", List.of(TextRange.of(7, 8)));
        frame();
        List<CgStyleSpan> red = text.inlineSpans(0, text.displayedText()).stream()
                .filter(span -> span.argbColor() == 0xFFFF0000).toList();
        assertEquals(1, red.size());
        assertEquals(8, red.get(0).start());
        assertEquals(9, red.get(0).end());
    }

    @Test
    public void aLabelIsShapedTransformedAndItsStringIsNot() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: flex-start; }"
                + " .up { text-transform: uppercase; }"));
        UIElement row = new UIElement().addClass("row");
        UIText text = new UIText("wolves");
        row.append(text);
        document.append(row);
        frame();
        float lower = text.box().width();
        row.addClass("up");
        frame();
        assertTrue("capitals are wider", text.box().width() > lower);
        assertEquals("wolves", text.getText());
        assertEquals("WOLVES", text.displayedText());
        row.removeClass("up");
        frame();
        assertEquals(lower, text.box().width(), 0.5f);
    }
}
