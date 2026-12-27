package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

/** {@code contain: style}: what counters do inside the element stays there. */
public class ContainStyleTest extends UiDocumentTestBase {

    @Test
    public void whatIsCountedInsideAContainedElementStaysThere() {
        document.styles().addStylesheet(StyleSheet.parse(".n { counter-increment: n; } .n::before { content: counter(n); }"
                + " .alone { contain: style; }"));
        UIElement first = new UIElement().addClass("n"), alone = new UIElement().addClass("alone");
        UIElement inside = new UIElement().addClass("n"), last = new UIElement().addClass("n");
        document.append(first).append(alone.append(inside)).append(last);
        document.frame(0f, 200f, 200f);
        assertEquals("1", text(first));
        assertEquals("its own count", "1", text(inside));
        assertEquals("which nothing after it sees", "2", text(last));
    }

    private static String text(UIElement owner) {
        for (UIElement each : owner.composedChildren()) if (each.generatedFor() == owner && each instanceof UIText text) return text.getText();
        return null;
    }
}
