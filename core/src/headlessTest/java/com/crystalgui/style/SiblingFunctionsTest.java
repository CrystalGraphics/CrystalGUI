package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code sibling-index()} and {@code sibling-count()}: each element's own, and again when its siblings change. */
public class SiblingFunctionsTest {

    private UIDocument document;
    private UIElement list;
    private final List<UIElement> rows = new ArrayList<>();

    private void build(int count, String css) {
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                ".list { align-items: flex-start; } .row { height: 4px; } " + css));
        list = new UIElement().addClass("list");
        for (int i = 0; i < count; i++) addRow();
        document.append(list);
        document.update(400f, 400f);
    }

    private void addRow() {
        UIElement row = new UIElement().addClass("row");
        rows.add(row);
        list.append(row);
    }

    private float width(int row) {
        return rows.get(row).box().width();
    }

    @Test
    public void eachElementCountsItsOwnPlace() {
        build(3, ".row { width: calc(sibling-index() * 10px); }");
        assertEquals(10f, width(0), 0.01f);
        assertEquals(20f, width(1), 0.01f);
        assertEquals(30f, width(2), 0.01f);
    }

    @Test
    public void theCountIsEveryElementBesideIt() {
        build(3, ".row { width: calc(sibling-count() * 10px + sibling-index() * 1px); }");
        assertEquals(31f, width(0), 0.01f);
        assertEquals(33f, width(2), 0.01f);
    }

    @Test
    public void addingAndRemovingASiblingCountsAgain() {
        build(3, ".row { width: calc(sibling-count() * 10px + sibling-index() * 1px); }");
        addRow();
        document.update(400f, 400f);
        assertEquals("one more beside it", 41f, width(0), 0.01f);
        rows.get(0).removeSelf();
        rows.remove(0);
        document.update(400f, 400f);
        assertEquals("first now, of three", 31f, width(0), 0.01f);
        assertEquals(33f, width(2), 0.01f);
    }

    @Test
    public void aStaggerDelaysEachRowAfterTheOneBefore() {
        build(3, "@keyframes in { from { opacity: 0; } } .row { animation: in 1s; animation-delay: calc(sibling-index() * 100ms); }");
        assertEquals(List.of("100ms"), rows.get(0).getStyle().getComputed(StylePropertyRegistry.ANIMATION_DELAY));
        assertEquals(List.of("300ms"), rows.get(2).getStyle().getComputed(StylePropertyRegistry.ANIMATION_DELAY));
    }

    @Test
    public void randomIsEachElementsOwnAndKeptAcrossRestyles() {
        build(3, ".row { width: random(10px, 90px); }");
        float first = width(0);
        assertNotEquals(first, width(1), 0.01f);
        assertNotEquals(width(1), width(2), 0.01f);
        addRow();
        document.update(400f, 400f);
        assertEquals("its own, wherever it stands", first, width(0), 0.01f);
    }

    @Test
    public void aNamedRandomIsOneForAllThatNameIt() {
        build(3, ".row { width: random(--size, 10px, 90px, 5px); }");
        assertEquals(width(0), width(1), 0.01f);
        assertEquals(width(1), width(2), 0.01f);
        assertEquals("a step from the minimum", 0f, (width(0) - 10f) % 5f, 0.01f);
    }
}
