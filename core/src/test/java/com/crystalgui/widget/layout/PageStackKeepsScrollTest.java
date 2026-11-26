package com.crystalgui.widget.layout;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.FlexDirection;

/**
 * A page hidden by its {@link PageStack} keeps where it was scrolled, and shows there again: the offset is the element's,
 * not its box's, as Blink keeps an element's scroll offset across {@code display: none}.
 */
public class PageStackKeepsScrollTest extends UiDocumentTestBase {

    @Test
    public void aHiddenPageShowsWhereItWasScrolled() {
        PageStack<String> pages = new PageStack<>();
        pages.layout(l -> l.width(80).height(100));
        pages.setPageFactory(PageStackKeepsScrollTest::page);
        UIElement root = new UIElement().layout(l -> l.width(400).height(300));
        root.append(pages);
        document.append(root);

        UIElement items = pages.show("items");
        frame();
        items.scrollTo(0f, 60f);
        frame();
        assertEquals(60f, items.scrollTop(), 0.5f);

        pages.show("tooltips");
        frame();
        assertNull("a hidden page has no box", items.box());

        pages.show("items");
        frame();
        assertEquals("shown again where it was", 60f, items.scrollTop(), 0.5f);
    }

    // 200 units of rows in a 100-unit scroller
    private static UIElement page(String key) {
        UIElement scroller = new UIElement();
        StyleGroup.defaultPipeline(scroller.getStyle().getGeneralGroup(), g -> g.overflow(Overflow.AUTO));
        scroller.layout(l -> l.width(80).height(100).flexDirection(FlexDirection.COLUMN));
        for (int i = 0; i < 5; i++) scroller.append(new UIElement().layout(l -> l.width(80).height(40)));
        return scroller;
    }
}
