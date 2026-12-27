package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class DisplayContentsTest {
    @Test
    public void childrenAreLaidOutInTheParent() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("#row { flex-direction: row; width: 100px; height: 10px; }"
                + " .item { width: 10px; height: 10px; } #wrap.gone { display: contents; }"));
        UIElement row = new UIElement().setId("row"), wrap = new UIElement().setId("wrap");
        UIElement first = new UIElement(), inner = new UIElement(), last = new UIElement();
        document.append(row);
        for (UIElement item : new UIElement[] {first, inner, last}) item.addClass("item");
        row.append(first);
        row.append(wrap);
        wrap.append(inner);
        row.append(last);
        document.update(200f, 100f);
        assertSame(wrap.box(), inner.box().host());

        wrap.addClass("gone");
        document.update(200f, 100f);
        assertNull(wrap.box());
        assertSame(row.box(), inner.box().host());
        assertEquals(10f, inner.box().x(), 0.01f);
        assertEquals(20f, last.box().x(), 0.01f);

        wrap.removeClass("gone");
        document.update(200f, 100f);
        assertNotNull(wrap.box());
        assertSame(wrap.box(), inner.box().host());
        assertEquals(20f, last.box().x(), 0.01f);
    }
}
