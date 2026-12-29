package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code initial}, {@code inherit}, {@code unset}, {@code revert} and {@code all}, as CSS Cascade has them. */
public class CssWideKeywordTest {

    private UIDocument document;
    private UIElement parent, child;

    private void style(String css) {
        document = new UIDocument();
        ColumnBoxes.install(document);
        document.styles().addStylesheet(StyleSheet.parse(css));
        parent = new UIElement().addClass("parent");
        child = new UIElement().addClass("child");
        parent.append(child);
        document.append(parent);
        document.update(400f, 400f);
    }

    @Test
    public void inheritTakesTheParentsEvenForWhatDoesNotInherit() {
        style(".parent { width: 200px; height: 100px; } .child { width: inherit; height: 10px; }");
        assertEquals(200f, child.box().width(), 0.5f);
    }

    @Test
    public void anInheritFollowsTheParentWhenItChanges() {
        style(".parent { width: 200px; height: 100px; } .parent.wide { width: 300px; }"
                + " .child { width: inherit; height: 10px; }");
        parent.addClass("wide");
        document.update(400f, 400f);
        assertEquals(300f, child.box().width(), 0.5f);
    }

    @Test
    public void initialAndUnsetDropWhatAWeakerRuleSet() {
        style(".parent { color: red; } .child { color: blue; } .parent > .child { color: unset; }");
        assertEquals("unset inherits what inherits", 0xFFFF0000, color(child));
        style(".parent { color: red; } .child { color: blue; } .parent > .child { color: initial; }");
        assertEquals(StylePropertyRegistry.COLOR.initialValue(true).intValue(), color(child));
        style(".parent { width: 200px; } .child { width: 50px; height: 10px; } .parent > .child { width: unset; }");
        assertEquals("unset is initial for what does not inherit", 200f, child.box().width(), 0.5f);
    }

    @Test
    public void revertRollsBackToTheBuiltInStyles() {
        style(".parent { width: 200px; } .child { height: 10px; width: 50px; } .parent > .child { width: revert; }");
        assertEquals("nothing built in sets it, so it stretches", 200f, child.box().width(), 0.5f);
    }

    @Test
    public void allSetsEveryPropertyAndAShorthandEachOfItsOwn() {
        style(".parent { width: 200px; } .child { width: 50px; margin-left: 20px; }"
                + " .parent > .child { all: unset; height: 10px; }");
        assertEquals(200f, child.box().width(), 0.5f);
        assertEquals(10f, child.box().height(), 0.5f);
        assertEquals(0f, child.box().x(), 0.5f);
        style(".parent { padding: 8px; width: 200px; } .child { padding: inherit; width: 100px; }");
        assertEquals(8f, child.box().padding().left, 0.5f);
        assertEquals(8f, child.box().padding().top, 0.5f);
    }

    @Test
    public void currentColorOnColorIsTheParents() {
        style(".parent { color: red; } .child { color: blue; } .parent > .child { color: currentColor; }");
        assertEquals(0xFFFF0000, color(child));
    }

    private static int color(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }
}
