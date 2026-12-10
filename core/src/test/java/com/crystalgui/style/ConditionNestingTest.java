package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @supports} inside a rule, and {@code @media} and {@code @supports} inside {@code @scope}. */
public class ConditionNestingTest extends UiDocumentTestBase {

    private static final int RED = 0xFFFF0000, LIME = 0xFF00FF00, BLUE = 0xFF0000FF;

    private StyleSheet sheet;

    /** The colour of a {@code .item} inside a {@code .card}, under {@code css}, in a 400px wide document. */
    private int colour(String css) {
        document.removeAll();
        if (sheet != null) document.styles().removeStylesheet(sheet);
        sheet = StyleSheet.parse(css);
        document.styles().addStylesheet(sheet);
        UIElement card = new UIElement().addClass("card");
        UIElement item = new UIElement().addClass("item");
        card.append(item);
        document.append(card);
        document.update(400, 300);
        return item.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    @Test
    public void supportsInsideARule() {
        assertEquals(LIME, colour(".item { color: red; @supports (color: lime) { color: lime; } }"));
        assertEquals(RED, colour(".item { color: red; @supports (colour: lime) { color: lime; } }"));
    }

    @Test
    public void mediaInsideAScope() {
        assertEquals(LIME, colour(".item { color: red; } @scope (.card) { @media (min-width: 300px) { .item { color: lime; } } }"));
        assertEquals(RED, colour(".item { color: red; } @scope (.card) { @media (min-width: 900px) { .item { color: lime; } } }"));
        // and what follows the block is still in the scope
        assertEquals(BLUE, colour("@scope (.card) { @media (min-width: 900px) { .item { color: lime; } } .item { color: blue; } }"));
    }

    @Test
    public void supportsInsideAScope() {
        assertEquals(LIME, colour("@scope (.card) { @supports (color: lime) { .item { color: lime; } } }"));
        assertEquals(RED, colour(".item { color: red; } @scope (.card) { @supports (colour: x) { .item { color: lime; } } }"));
    }
}
