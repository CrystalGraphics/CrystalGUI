package com.crystalgui.ui.box;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.display.UIImage;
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

    /** The ratio that width and height attributes give is a style, so containing the size keeps it; the picture's own goes. */
    @Test
    public void aContainedPictureKeepsTheRatioItsStyleGives() {
        UIDocument document = new UIDocument();
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement row = new UIElement();
        UIImage shaped = picture(), bare = picture();
        shaped.setId("shaped");
        row.append(shaped).append(bare);
        document.append(row);
        document.styles().addStylesheet(StyleSheet.parse("element { display: flex; align-items: flex-start }"
                + " image { contain: size; width: 100px } #shaped { aspect-ratio: auto 20 / 20 }"));
        document.update(800f, 600f);
        assertEquals(100f, shaped.box().height(), 0.01f);
        assertEquals(0f, bare.box().height(), 0.01f);
    }

    private static UIImage picture() {
        return new UIImage() {
            @Override
            protected Size naturalSize() {
                return new Size(20f, 20f);
            }
        };
    }
}
