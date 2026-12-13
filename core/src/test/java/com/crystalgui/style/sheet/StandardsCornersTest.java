package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Corners of CSS a browser's answers are particular about. */
public class StandardsCornersTest {

    @Test
    public void anUnknownMediaFeatureStaysUnknownThroughNot() {
        assertFalse(MediaQuery.holds("not ((unknown) or (monochrome))", 800, 600));
        assertFalse(MediaQuery.holds("not (unknown)", 800, 600));
        assertTrue(MediaQuery.holds("not (monochrome)", 800, 600));
        assertTrue(MediaQuery.holds("(unknown) or (color)", 800, 600));
    }

    @Test
    public void alignSelfNormalStretches() {
        UIElement row = new UIElement().addClass("row"), item = new UIElement().addClass("item");
        row.append(item);
        styled(".row { flex-direction: row; align-items: center; width: 100px; height: 80px; }"
                + " .item { flex-grow: 1; align-self: normal; }", row);
        assertEquals(80f, item.box().height(), 0.5f);
    }

    @Test
    public void aStringLeftOpenVoidsItsDeclaration() {
        UIElement box = new UIElement().addClass("b");
        styled(".b { width: 40px; height: 10px; --a: 90px; width: var(--a, url(\"\n }", box);
        assertEquals(40f, box.box().width(), 0.5f);
    }

    private static void styled(String css, UIElement root) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.append(root);
        document.update(400, 300);
    }
}
