package com.crystalgui.desktop.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.TestAppContexts;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.application.nav.Route;
import com.crystalgui.application.nav.Routes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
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

    /** Drawn into the application's frame instead, it would be where nothing shows it. */
    @Test
    public void whatAnApplicationShowsIsDrawnIntoItsPictureWhateverIsInIt() {
        ClientRoot client = new ClientRoot();
        assertTrue(client.shownAsPicture());
        assertTrue("over its window's background", client.seeThrough());
        PopupLayer popups = new PopupLayer();
        assertTrue(popups.shownAsPicture());
        assertFalse("over whatever it opened on", popups.seeThrough());
    }

    /** The window draws it behind the picture, so the picture leaves it out and stays one kept surface. */
    @Test
    public void theGlassIsThePagesOnTopWhileItFillsTheWindow() {
        document.styles().addStylesheet(StyleSheetRegistry.of("crystalgui:widgets/navigator"));      // a navigator fills its window
        document.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET
                + ".page { width: 100%; height: 100%; } .glass { backdrop-filter: blur(4px); } .small { width: 50px; }"));
        ApplicationKind kind = ApplicationKind.define("test:glass").content(a -> new UIElement()).build();
        UIElement frosted = page("page", "glass"), plain = page("page");
        Navigator nav = new Navigator(TestAppContexts.of(kind),
                new Routes().page("frosted", a -> frosted).page("plain", a -> plain), Route.named("frosted"), 8);
        ClientRoot client = new ClientRoot();
        client.setContent(nav);
        document.append(client);
        client.setClientSize(400f, 300f);
        frame();
        frame();
        assertEquals(4f, client.glass().blur(), 0.001f);
        assertTrue(frosted.isBackdropBehind());
        assertFalse("no glass left to paint in the picture", client.box().hasBackdrop());

        nav.push(Route.named("plain"));
        frame();
        frame();
        assertSame("the page on top has none", CgBackdropFilter.NONE, client.glass());
        nav.back();
        frame();
        frame();
        assertEquals("and back", 4f, client.glass().blur(), 0.001f);

        frosted.addClass("small");
        frame();
        frame();
        assertSame("a page that does not fill the window keeps its own", CgBackdropFilter.NONE, client.glass());
        assertFalse(frosted.isBackdropBehind());
    }

    /** An edited sheet may change nothing but the glass, which the picture no longer paints. */
    @Test
    public void aChangeToTheGlassAloneTellsTheWindow() {
        document.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET + ".page { width: 100%; height: 100%; }"
                + ".glass { background-color: #161a23c7; backdrop-filter: blur(16px) saturate(1.25); }"
                + ".glass.sharp { backdrop-filter: blur(0px) saturate(1.25); } .glass.none { backdrop-filter: none; }"));
        UIElement page = page("page", "glass");
        ClientRoot client = new ClientRoot();
        client.setContent(page);
        document.append(client);
        client.setClientSize(400f, 300f);
        int[] told = new int[1];
        client.onChanged(() -> told[0]++);
        frame();
        frame();
        client.committed();
        assertEquals(16f, client.glass().blur(), 0.001f);
        assertEquals("the page's colour fills what the picture does not reach", 0xC7161A23, client.gutter());

        int before = told[0];
        page.addClass("sharp");
        frame();
        client.committed();
        assertEquals(0f, client.glass().blur(), 0.001f);
        assertTrue("told of the new blur", told[0] > before);

        before = told[0];
        page.addClass("none");
        page.removeClass("sharp");
        frame();
        client.committed();
        assertSame(CgBackdropFilter.NONE, client.glass());
        assertTrue("told that it is gone", told[0] > before);
        assertEquals("the window's own background is back", 0, client.gutter());
    }

    private static UIElement page(String... classes) {
        UIElement page = new UIElement();
        for (String name : classes) page.addClass(name);
        return page;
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
