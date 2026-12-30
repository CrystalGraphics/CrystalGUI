package com.crystalgui.widget.texteditor.part;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.texteditor.EditorTestBase;
import com.crystalgui.widget.texteditor.GutterMark;
import com.crystalgui.widget.texteditor.TextEditor;

import org.joml.Vector2f;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Buttons beside a row of the text. */
public class GutterMarksTest extends EditorTestBase {

    @Override
    protected boolean fixtureBoxes() {
        return false;
    }

    private final List<Integer> pressed = new ArrayList<>();

    /** One mark on each row that says "main". */
    private List<GutterMark> marksIn(String source) {
        List<GutterMark> marks = new ArrayList<>();
        String[] rows = source.split("\n", -1);
        for (int row = 0; row < rows.length; row++) {
            int at = row;
            if (rows[row].contains("main")) marks.add(new GutterMark(row, "run", "Run", () -> pressed.add(at)));
        }
        return marks;
    }

    private UIElement mark() {
        return editor.querySelector(".editor-gutter-mark:state(run)");
    }

    @Test
    public void aMarkSitsBesideItsRowTakesAPressAndFollowsTheText() {
        TextEditor made = build("one\nmain {\n  two\n}\n");
        made.setGutterVisible(true);
        settle();
        float before = made.textViewportLeft();
        made.setGutterMarks(this::marksIn);
        settle();
        settle();

        assertNotNull("no mark", mark());
        assertTrue("the marks have no room of their own", made.textViewportLeft() > before);
        Box box = mark().box();
        assertEquals("not on its row", 1, (int) (Box.originIn(box, made.box()).y / made.lineHeight()));
        Vector2f middle = Transform2D.apply(box.localToWorld(), box.width() / 2f, box.height() / 2f);
        click(middle.x, middle.y);
        assertEquals(List.of(1), pressed);

        made.setCaret(0);
        key(CgKeyCodes.KEY_RETURN);
        settle();
        assertEquals("main {", made.buffer().document().line(2));
        assertEquals("didn't follow its row", 2, (int) (Box.originIn(mark().box(), made.box()).y / made.lineHeight()));

        made.setGutterMarks(null);
        settle();
        assertEquals("the column stayed", before, made.textViewportLeft(), 0.5f);
    }
}
