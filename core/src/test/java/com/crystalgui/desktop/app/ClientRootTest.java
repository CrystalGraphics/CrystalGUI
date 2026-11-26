package com.crystalgui.desktop.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

/** A window's client is its application's viewport: what overflows it is clipped, so its surface is the window's size. */
public class ClientRootTest extends UiDocumentTestBase {

    @Test
    public void overflowingContentLeavesTheClientsInkAtTheClient() {
        document.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET));
        ClientRoot client = new ClientRoot();
        // Taller than any surface may be: unclipped, the client would get no surface and show nothing
        UIElement tall = new UIElement().layout(l -> l.width(150).height(20000));
        client.setContent(tall);
        document.append(client);
        client.setClientSize(200f, 100f);
        frame();

        Box box = client.box();
        assertEquals("the content overflows", 20000f, tall.box().height(), 0.01f);
        assertTrue("ink stops at the client: " + box.inkY1(), box.inkY1() <= box.worldY() + 100f + 0.01f);
    }

    @Test
    public void contentLargerThanTheClientScrollsAndContentThatFitsFillsIt() {
        document.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET
                + ".page { width: 100%; height: 100%; min-width: 640px; }"));
        ClientRoot client = new ClientRoot();
        UIElement page = new UIElement();
        page.addClass("page");
        UIElement far = new UIElement().layout(l -> l.width(10).height(10));
        page.append(far);
        client.setContent(page);
        document.append(client);
        client.setClientSize(800f, 300f);
        frame();
        assertEquals("fits: fills the client", 800f, page.box().width(), 0.01f);
        assertEquals(300f, page.box().height(), 0.01f);
        assertEquals("nothing to scroll", 0f, client.viewport().box().maxScrollLeft(), 0.01f);

        client.setClientSize(200f, 300f);
        frame();
        assertEquals("wider than the client: its minimum", 640f, page.box().width(), 0.01f);
        assertEquals("and the viewport scrolls to it", 440f, client.viewport().box().maxScrollLeft(), 0.5f);
    }

    @Test
    public void aRegionSpillingOutOfContentThatFitsIsNamedAndAPageLargerThanTheWindowIsNot() {
        document.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET
                + ".page { width: 100%; height: 100%; flex-direction: row; } .side { width: 100px; height: 100%; }"));
        ClientRoot client = new ClientRoot();
        UIElement page = new UIElement();
        page.addClass("page");
        UIElement side = new UIElement();
        side.addClass("side");
        UIElement tall = new UIElement().layout(l -> l.width(100).height(500));
        side.append(tall);
        page.append(side);
        client.setContent(page);
        document.append(client);
        client.setClientSize(400f, 300f);
        frame();
        frame();
        assertEquals("the window scrolls to the spill", 200f, client.viewport().box().maxScrollTop(), 0.5f);
        assertSame("what reaches past the content", tall, client.overflowing());

        tall.layout(l -> l.height(100));
        frame();
        frame();
        assertNull("nothing spills", client.overflowing());

        UIElement long_ = new UIElement().layout(l -> l.width(400).height(900));
        client.setContent(long_);
        frame();
        frame();
        assertNull("a page longer than the window is what the scroll is for", client.overflowing());
    }

    @Test
    public void aCaptionsContentIsNotInAViewport() {
        ClientRoot caption = new ClientRoot();
        caption.asCaption();
        UIElement bar = new UIElement();
        caption.setContent(bar);
        assertNull(caption.viewport());
        assertSame(caption, bar.parent());
    }
}
