package com.crystalgui.desktop.app;

import static org.junit.Assert.assertEquals;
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
}
