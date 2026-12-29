package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Sizes that come from content: the intrinsic keywords, clamped widths and negative margins. */
public class ContentSizingTest {

    private final UIDocument document = new UIDocument();

    {
        ColumnBoxes.install(document);
    }

    private static final String WORDS = " .words { flex-direction: row; flex-wrap: wrap; } .word { width: 40px; height: 10px; }";

    /** Two 40px blocks that wrap, as two words would. */
    private static UIElement words() {
        UIElement words = new UIElement().addClass("words");
        words.append(new UIElement().addClass("word"));
        words.append(new UIElement().addClass("word"));
        return words;
    }

    /** The box of an element holding two words, under {@code css}, in a 400px column. */
    private Box holder(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".page { width: 400px; } .holder { " + css + " }" + WORDS));
        UIElement page = new UIElement().addClass("page");
        UIElement holder = new UIElement().addClass("holder");
        holder.append(words());
        page.append(holder);
        document.append(page);
        document.update(800f, 600f);
        return holder.box();
    }

    @Test
    public void maxContentIsTheWidthWithNothingWrapped() {
        assertEquals(80f, holder("width: max-content;").width(), 0.5f);
    }

    @Test
    public void minContentIsTheWidthOfTheLongestWord() {
        Box box = holder("width: min-content;");
        assertEquals(40f, box.width(), 0.5f);
        assertEquals(20f, box.height(), 0.5f);
    }

    @Test
    public void fitContentIsMaxContentWhereThereIsRoom() {
        assertEquals(80f, holder("width: fit-content;").width(), 0.5f);
    }

    @Test
    public void aMaxWidthThatOverridesAWidthSetsTheHeightToo() {
        Box box = holder("width: 200px; max-width: 40px;");
        assertEquals(40f, box.width(), 0.5f);
        assertEquals(20f, box.height(), 0.5f);
    }

    @Test
    public void aMinWidthThatOverridesAWidthSetsTheHeightToo() {
        Box box = holder("width: 40px; min-width: 80px;");
        assertEquals(80f, box.width(), 0.5f);
        assertEquals(10f, box.height(), 0.5f);
    }

    /** Three items of 30px, the middle pulled up 20: the stack is 70 tall. */
    @Test
    public void aNegativeMarginShortensItsColumnByThatMuch() {
        document.styles().addStylesheet(StyleSheet.parse(".line { flex-direction: row; align-items: flex-start; }"
                + " .col { align-items: center; } .stack { width: 150px; } .item { padding: 10px; align-items: center; }"
                + " .pulled { margin-top: -20px; }" + WORDS));
        UIElement line = new UIElement().addClass("line");
        UIElement col = new UIElement().addClass("col");
        UIElement stack = new UIElement().addClass("stack");
        for (int i = 0; i < 3; i++) {
            UIElement item = new UIElement().addClass("item");
            if (i == 1) item.addClass("pulled");
            item.append(words());
            stack.append(item);
        }
        col.append(stack);
        line.append(col);
        document.append(line);
        document.update(800f, 600f);
        assertEquals(70f, stack.box().height(), 0.5f);
    }
}
