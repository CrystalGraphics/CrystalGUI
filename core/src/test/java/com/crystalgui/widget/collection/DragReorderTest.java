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

/** A queue's rows dragged with a real pointer: moved, clicked, and brought in from outside. */
public class DragReorderTest extends UiDocumentTestBase {

    private final UIElement panel = new UIElement(), list = new UIElement(), outside = new UIElement();
    private final List<String> heard = new ArrayList<>();
    private DragReorder reorder;

    @Before
    public void aListOfFour() {
        viewport(400f, 600f);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        panel.layout(l -> l.width(200).height(500).flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN));
        list.layout(l -> l.width(200).flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN));
        reorder = new DragReorder(list, panel);
        for (String name : new String[] {"a", "b", "c", "d"}) list.append(row(name));
        outside.layout(l -> l.width(200).height(40));
        outside.onMouseDown.connect(event -> reorder.lend(outside, event.getPosition().x(), event.getPosition().y(),
                () -> row("e"), (x, y) -> list.containsSurfacePoint(x, y), at -> heard.add("in " + at)));
        panel.append(list);
        panel.append(outside);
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

    private void settle() {
        for (int i = 0; i < 4; i++) frame();
        passTime(0.5f);
        for (int i = 0; i < 4; i++) frame();
    }

    private String order() {
        StringBuilder out = new StringBuilder();
        for (UIElement row : list.children()) {
            for (String name : new String[] {"a", "b", "c", "d", "e"}) {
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
    public void aRowBroughtInJoinsWhereItIsLetGo() {
        drag(middle(outside), middle(list.children().get(1)));
        assertEquals("aebcd", order());
        assertEquals(List.of("in 1"), heard);
    }

    @Test
    public void oneLetGoOutsideTheListIsNotAdded() {
        int[] from = middle(outside);
        drag(from, new int[] {from[0], from[1] + Math.round(200 * uiScale())});
        assertEquals("abcd", order());
        assertEquals(List.of(), heard);
    }
}
