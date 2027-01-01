package com.crystalgui.widget.collection;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.collection.list.DragReorder;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** A queue's rows dragged with a real pointer: moved, clicked, and brought in from outside. */
public class DragReorderTest extends UiDocumentTestBase {

    private final UIElement panel = new UIElement(), list = new UIElement(), results = new UIElement();
    private final List<String> heard = new ArrayList<>();
    private DragReorder reorder;

    @Before
    public void aListOfFour() {
        viewport(400f, 600f);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        panel.layout(l -> l.width(200).height(500).flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN));
        list.layout(l -> l.width(200).flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN));
        results.layout(l -> l.width(200).flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN));
        reorder = new DragReorder(panel);
        for (String name : new String[] {"a", "b", "c", "d"}) list.append(row(name));
        for (String name : new String[] {"x", "y", "z"}) results.append(result(name));
        panel.append(list);
        panel.append(results);
        document.append(panel);
        settle();
    }

    private UIElement row(String name) {
        UIElement row = new UIElement();
        row.addClass(name);
        row.layout(l -> l.width(200).height(40));
        row.onMouseDown.connect(event -> reorder.press(row, event.getPosition().x(), event.getPosition().y(),
                (from, to) -> heard.add("moved " + from + " " + to)));
        row.onMouseUp.connect(event -> {
            if (!reorder.swallowClick()) heard.add("clicked " + name);
        });
        return row;
    }

    /* A row of the second list, which can also be pulled into the first */
    private UIElement result(String name) {
        UIElement row = new UIElement();
        row.addClass(name);
        row.layout(l -> l.width(200).height(40));
        row.onMouseDown.connect(event -> reorder.press(row, event.getPosition().x(), event.getPosition().y(),
                        (from, to) -> heard.add("result " + from + " " + to))
                .orInto(list, () -> row("e"), (x, y) -> y < results.box().worldY(), at -> heard.add("in " + at)));
        return row;
    }

    private void settle() {
        for (int i = 0; i < 4; i++) frame();
        passTime(0.5f);
        for (int i = 0; i < 4; i++) frame();
    }

    private String order() {
        return order(list);
    }

    private String order(UIElement of) {
        StringBuilder out = new StringBuilder();
        for (UIElement row : of.children()) {
            for (String name : new String[] {"a", "b", "c", "d", "e", "x", "y", "z"}) {
                if (row.hasClass(name)) out.append(name);
            }
        }
        return out.toString();
    }

    private int[] middle(UIElement element) {
        Box box = element.box();
        return new int[] {Math.round(box.worldX() + box.width() / 2f * uiScale()),
                Math.round(box.worldY() + box.height() / 2f * uiScale())};
    }

    private void drag(int[] from, int[] to) {
        move(from[0], from[1]);
        frame();
        press(from[0], from[1]);
        for (int i = 1; i <= 10; i++) {
            move(from[0] + (to[0] - from[0]) * i / 10, from[1] + (to[1] - from[1]) * i / 10);
            frame();
        }
        for (int i = 0; i < 3; i++) frame();
        release(to[0], to[1]);
        settle();
    }

    @Test
    public void aRowDraggedDownTakesItsNewPlace() {
        drag(middle(list.children().get(0)), middle(list.children().get(2)));
        assertEquals("bcad", order());
        assertEquals(List.of("moved 0 2"), heard);
    }

    @Test
    public void aPressThatDoesNotMoveIsAClick() {
        int[] at = middle(list.children().get(1));
        move(at[0], at[1]);
        frame();
        press(at[0], at[1]);
        frame();
        release(at[0], at[1]);
        settle();
        assertEquals("abcd", order());
        assertEquals(List.of("clicked b"), heard);
    }

    @Test
    public void aRowOfTheSecondListReordersThereToo() {
        drag(middle(results.children().get(0)), middle(results.children().get(2)));
        assertEquals("yzx", order(results));
        assertEquals("abcd", order());
        assertEquals(List.of("result 0 2"), heard);
    }

    @Test
    public void oneDraggedIntoTheFirstJoinsWhereItIsLetGo() {
        drag(middle(results.children().get(2)), middle(list.children().get(1)));
        assertEquals("aebcd", order());
        assertEquals("xyz", order(results));
        assertEquals(List.of("in 1"), heard);
    }

    @Test
    public void aDismissedRowFadesBeforeItGoes() {
        UIElement gone = list.children().get(1), below = list.children().get(2);
        reorder.dismiss(gone, gone::removeSelf);
        frame();
        assertEquals("abcd", order());
        passTime(0.5f);
        frame();
        assertEquals("acd", order());
        assertFalse("what was below it jumped", below.getAnimations().isEmpty());
    }

    /** Rows passed over are on their way to their places, not there at once. */
    @Test
    public void theRowsPassedSlide() {
        UIElement passed = list.children().get(1);
        int[] a = middle(list.children().get(0)), b = middle(list.children().get(2));
        move(a[0], a[1]);
        frame();
        press(a[0], a[1]);
        for (int i = 1; i <= 10; i++) {
            move(a[0] + (b[0] - a[0]) * i / 10, a[1] + (b[1] - a[1]) * i / 10);
            frame();
        }
        assertEquals("bcad", order());
        assertFalse("the passed row jumped", passed.getAnimations().isEmpty());
        release(b[0], b[1]);
        settle();
    }
}
