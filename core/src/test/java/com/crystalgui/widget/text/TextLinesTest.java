package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code line-height} sets each line box, and {@code text-align} places each line of a wrapped paragraph. */
public class TextLinesTest extends UiDocumentTestBase {

    private UIText text(String content, String css) {
        document.styles().addStylesheet(StyleSheet.parse("#t { font-size: 20px; " + css + " }"));
        UIText text = new UIText(content);
        text.setId("t");
        document.append(text);
        frame();
        return text;
    }

    @Test
    public void aBlocksTrimReachesTheLinesAtItsEdges() {
        document.styles().addStylesheet(StyleSheet.parse("#p { display: block; width: 200px; font-size: 20px;"
                + " line-height: 2; text-box: trim-both text; } #p > text { display: block; }"));
        UIElement block = new UIElement().setId("p");
        UIText first = new UIText("ab"), middle = new UIText("cd"), last = new UIText("ef");
        block.append(first);
        block.append(middle);
        block.append(last);
        document.append(block);
        frame();
        assertEquals(40f, middle.box().height(), 0.5f);
        assertTrue("trimmed above", first.box().height() < 37f);
        assertTrue("trimmed below", last.box().height() < 37f);
    }

    @Test
    public void aLineHeightInPixelsIsInheritedAsPixels() {
        document.styles().addStylesheet(StyleSheet.parse("#p { font-size: 20px; line-height: 30px; } #c { font-size: 40px; }"));
        UIElement parent = new UIElement().setId("p");
        UIText child = new UIText("ab");
        child.setId("c");
        parent.append(child);
        document.append(parent);
        frame();
        assertEquals(30f, child.box().height(), 0.5f);
    }

    /** {@code pre} keeps one line per written line; {@code pre-wrap} wraps as well. */
    @Test
    public void preKeepsTheLinesAndPreWrapWraps() {
        String content = "Feed the wolves at the frozen lake before nightfall";
        assertEquals(40f, text(content, "white-space: pre; width: 200px; line-height: 2;").box().height(), 0.5f);
        UIText wrapped = new UIText(content);
        wrapped.setId("w");
        document.styles().addStylesheet(StyleSheet.parse("#w { font-size: 20px; white-space: pre-wrap; width: 200px; line-height: 2; }"));
        document.append(wrapped);
        frame();
        assertTrue("it wrapped: " + wrapped.box().height(), wrapped.box().height() > 70f);
    }

    @Test
    public void noRoomAtAllWrapsAfterEveryWord() {
        assertEquals(120f, text("ab cd ef", "width: 0; line-height: 2;").box().height(), 0.5f);
    }

    @Test
    public void noRoomFromAParentWrapsAfterEveryWord() {
        document.styles().addStylesheet(StyleSheet.parse("#p { display: block; width: 0; font-size: 20px;"
                + " line-height: 2; white-space: pre-wrap; } #p > * { display: block; }"));
        UIElement block = new UIElement().setId("p"), inner = new UIElement();
        UIText words = new UIText("ab cd ef");
        inner.append(words);
        block.append(inner);
        document.append(block);
        frame();
        assertEquals(120f, inner.box().height(), 0.5f);
    }

    @Test
    public void lineHeightIsTimesTheFontSize() {
        assertEquals(80f, text("first\nsecond", "line-height: 2;").box().height(), 0.5f);
    }

    @Test
    public void eachWrappedLineIsAlignedOnItsOwn() {
        UIText text = text("wwwwwwwwwwwwwwww\ni", "text-align: right; line-height: 2; width: 300px;");
        assertEquals("nothing at the left of the short line", -1, text.offsetAt(5f, 60f));
        assertNotEquals("its character is at the right", -1, text.offsetAt(298f, 60f));
    }

    /** The space a line broke at hangs past the edge: right-aligned letters still reach it. */
    @Test
    public void aHangingSpaceDoesNotMoveARightAlignedLine() {
        String content = "Feed the wolves at the frozen lake before nightfall";
        UIText text = text(content, "text-align: right; line-height: 2; width: 300px;");
        for (int line = 0; line < 2; line++) {
            int at = text.offsetAt(299f, 40f * line + 20f);
            assertNotEquals("line " + line + " reaches the edge", -1, at);
            assertNotEquals("with a letter", ' ', content.charAt(at));
        }
    }

    @Test
    public void anOffsetPastANewlineCountsFromTheStartOfTheText() {
        UIText text = text("ab\n\ncd", "line-height: 2;");
        assertEquals(0, text.offsetAt(1f, 20f));
        assertEquals(4, text.offsetAt(1f, 100f));
    }
}
