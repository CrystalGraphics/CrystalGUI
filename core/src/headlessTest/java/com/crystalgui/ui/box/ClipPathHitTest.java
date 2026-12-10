package com.crystalgui.ui.box;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** What an ancestor's {@code clip-path} cuts away can't be hit, positioned and stacked children included. */
public class ClipPathHitTest {

    @Test
    public void aStackedChildIsCutByAnAncestorsClipPath() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".clipped { width: 100px; height: 100px; clip-path: inset(0 50px 0 0); }"
                + " .child { position: absolute; z-index: 2; left: 0px; top: 0px; width: 100px; height: 100px; }"));
        UIElement clipped = new UIElement().addClass("clipped");
        UIElement child = new UIElement().addClass("child");
        clipped.append(child);
        document.append(clipped);
        document.update(400f, 300f);
        Box root = clipped.box().host();
        assertSame(child.box(), root.hitTest(20f, 20f));
        assertNotSame(child.box(), root.hitTest(80f, 20f));
    }
}
