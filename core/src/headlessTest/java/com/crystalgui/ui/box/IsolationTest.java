package com.crystalgui.ui.box;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code isolation: isolate} knows when something inside would blend through it, which is when it gets a layer. */
public class IsolationTest {

    @Test
    public void aBlendBelowIsSeenUpToTheNearestIsolation() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".b { mix-blend-mode: multiply; width: 10px; height: 10px; }"
                + " .i { isolation: isolate; }"));
        UIElement outer = new UIElement().addClass("i");
        UIElement inner = new UIElement().addClass("i");
        UIElement wrap = new UIElement();
        wrap.append(new UIElement().addClass("b"));
        inner.append(wrap);
        outer.append(inner);
        document.append(outer);
        document.update(200f, 200f);
        assertTrue(inner.box().blendsWithin);
        assertFalse("the inner isolation holds it", outer.box().blendsWithin);
    }
}
