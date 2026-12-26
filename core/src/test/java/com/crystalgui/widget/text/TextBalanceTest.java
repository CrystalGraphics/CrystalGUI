package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code text-wrap: balance}: the same number of lines, shared out evenly, in the same box. */
public class TextBalanceTest extends UiDocumentTestBase {

    private static final String TITLE = "Feed the wolves at the lake now";

    private StyleSheet sheet;

    private UIText title(String content, String css) {
        document.removeAll();
        if (sheet != null) document.styles().removeStylesheet(sheet);
        sheet = StyleSheet.parse(".column { width: 260px; } .column text { font-size: 20px; " + css + " }");
        document.styles().addStylesheet(sheet);
        UIElement column = new UIElement().addClass("column");
        UIText text = new UIText(content);
        column.append(text);
        document.append(column);
        document.update(600, 600);
        return text;
    }

    /** Where the second line starts: the character under a point at its left edge. */
    private static int secondLine(UIText text) {
        return text.offsetAt(1f, text.box().height() * 0.75f);
    }

    @Test
    public void theLinesShareTheWords() {
        UIText plain = title(TITLE, "");
        int lazy = secondLine(plain);
        float height = plain.box().height(), width = plain.box().width();
        UIText even = title(TITLE, "text-wrap: balance;");
        assertEquals(height, even.box().height(), 0.5f);
        assertEquals(width, even.box().width(), 0.5f);
        assertTrue("balanced " + secondLine(even) + " plain " + lazy, secondLine(even) < lazy);
        assertTrue(secondLine(even) > TITLE.length() / 3);
    }

    /** Centred lines are centred in the box, not in the narrower width they wrap at. */
    @Test
    public void centredLinesStayCentred() {
        UIText even = title(TITLE, "text-wrap: balance; text-align: center;");
        float line = even.box().height() * 0.25f, width = even.box().width();
        float left = 0f, right = width;
        while (left < width && even.offsetAt(left, line) < 0) left++;
        while (right > 0f && even.offsetAt(right, line) < 0) right--;
        // As much room on one side as the other, give or take the space the line breaks after
        assertEquals(left, width - right, 7f);
        assertTrue(left > 10f);
    }

    @Test
    public void nowrapAndWrapSetWhiteSpace() {
        float one = title(TITLE, "text-wrap: nowrap;").box().height();
        assertTrue(title(TITLE, "").box().height() > one * 1.5f);
        assertTrue(title(TITLE, "white-space: nowrap; text-wrap: wrap;").box().height() > one * 1.5f);
        assertEquals(one, title(TITLE, "white-space: nowrap; text-wrap: balance;").box().height(), 0.5f);
    }
}
