package com.crystalgui.widget.texteditor;

import com.crystalgui.text.Rope;
import com.crystalgui.text.TextRange;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** A very long line draws only what is near the viewport, each letter where it would be with all of them drawn. */
public class EditorLongLineTest extends EditorTestBase {

    private static final int LETTERS = 300_000;

    private static String minified() {
        StringBuilder out = new StringBuilder("short\n");
        while (out.length() < LETTERS) out.append(".rule").append(out.length()).append("{\tcolor: red}");
        return out.append("\nlast").toString();
    }

    private void open(String text) {
        build(text);
        editor.setTokenizer((Rope document, int from, int to) -> {
            List<SyntaxToken> found = new ArrayList<>();
            String all = document.toString();
            for (int at = all.indexOf("color", from); at >= 0 && at < to; at = all.indexOf("color", at + 1)) found.add(new SyntaxToken(at, at + 5, "keyword"));
            return found;
        });
        showEditor();
    }

    private UIText shown() {
        return (UIText) linesOf().get(1).children().get(0);
    }

    private void check() {
        UIText text = shown();
        assertNotNull(text);
        assertTrue("only a part: " + text.getText().length(), text.getText().length() <= 12_000);
        String display = editor.rowMetrics(1).line().display();
        float[] widths = editor.rowMetrics(1).widths();
        int from = display.indexOf(text.getText());
        assertTrue(from >= 0);
        UIElement line = (UIElement) text.parent();
        assertEquals("where the whole line would have it", widths[from], Box.originIn(text.box(), line.box()).x, 0.5f);
        float left = editor.scrollLeft(), right = left + editor.box().clientWidth();
        assertTrue("it reaches past the left edge", widths[from] <= left + 0.5f);
        assertTrue("and the right", from + text.getText().length() == display.length() || widths[from + text.getText().length()] >= right);
        List<TextRange> coloured = text.highlights().entries().get("keyword");
        assertNotNull(coloured);
        for (TextRange each : coloured) {
            // One at either end of the part may be cut by it
            if (each.start() > 0 && each.end() < text.getText().length()) assertEquals("color", text.getText().substring(each.start(), each.end()));
        }
    }

    @Test
    public void itsPartsAreWhereTheyWouldBe() {
        open(minified());
        check();
        for (float to : new float[] {900f, 40_000f, 400_000f, Float.MAX_VALUE, 12_345f, 0f}) {
            editor.box().setScroll(Math.min(to, editor.box().maxScrollLeft()), 0f);
            showEditor();
            check();
        }
    }

    @Test
    public void aClickAndAnEditFarAlongLandWhereTheyShow() {
        String text = minified();
        open(text);
        int column = text.indexOf("color", 200_000) - text.indexOf('\n') - 1;
        int offset = text.indexOf('\n') + 1 + column;
        editor.box().setScroll(editor.widthOf(1, column) - 50f, 0f);
        showEditor();
        float x = editor.textOriginX() + editor.xOfView(1, column) - editor.scrollLeft();
        assertEquals(offset, editor.offsetAtLocal(x + 0.5f, editor.lineHeight() * 1.5f));

        editor.setCaret(offset);
        editor.insertAtCaret("back");
        showEditor();
        assertTrue(shown().getText().contains("backcolor"));
    }
}
