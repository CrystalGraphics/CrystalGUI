package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.TextDecorationLine;
import com.crystalgui.style.property.visual.text.TextTransform;
import com.crystalgui.style.property.visual.text.WhiteSpace;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import java.util.EnumSet;

/** CSS's forms of letter-spacing, text-transform, text-wrap-mode and text-decoration. */
public class TextValueFormsTest extends UiDocumentTestBase {

    private UIElement styled(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".a { " + css + " }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        document.update(400, 300);
        return a;
    }

    @Test
    public void letterSpacingInPercentIsOfTheFontSize() {
        UIElement a = styled("font-size: 30px; letter-spacing: 10%;");
        assertEquals(3f, a.computedStyle().get(StylePropertyRegistry.LETTER_SPACING), 0.001f);
    }

    @Test
    public void textTransformKeepsOneCharacterOne() {
        assertEquals("Ａ１　！", TextTransform.FULL_WIDTH.apply("A1 !"));
        assertEquals("あつカ", TextTransform.FULL_SIZE_KANA.apply("ぁっヵ"));
    }

    @Test
    public void textWrapModeAndTheDecorationLines() {
        UIElement a = styled("text-wrap-mode: nowrap; text-decoration: underline blink red;"
                + " text-decoration: overline blue underline; text-decoration-line: underline underline;");
        assertEquals(WhiteSpace.NOWRAP, a.computedStyle().get(StylePropertyRegistry.WHITE_SPACE));
        assertEquals(EnumSet.of(TextDecorationLine.UNDERLINE),
                a.computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_LINE));
    }
}
